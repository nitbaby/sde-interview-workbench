import math

import pytest

from chunking import chunk_file, load_corpus, sections, windows
from rag import IDK, extractive_answer, retrieve
from retrieval import BM25, HashingEmbedder, Retriever, VectorIndex, cosine, rrf, tokenize
from run_eval import evaluate, load_golden


# ---- chunking
def test_sections_ignore_headings_inside_code_fences():
    body = "## A\ntext a\n```bash\n## not a heading\n```\n### Sub\ntext b"
    s = dict(sections(body))
    assert list(s) == ["A", "A > Sub"] and "## not a heading" in s["A"]


def test_windows_overlap_and_cover():
    w = windows(list(range(25)), max_words=10, overlap=3)
    assert w[0][-3:] == w[1][:3] and w[-1][-1] == 24 and all(len(x) <= 10 for x in w)
    assert windows(list(range(5)), 10, 3) == [list(range(5))]
    with pytest.raises(ValueError):
        windows(list(range(50)), 10, 10)


def test_chunk_file_has_overview_and_citations(tmp_path):
    f = tmp_path / "day-99.md"
    f.write_text('---\n{"day": 99, "title": "T", "summary": "S", "tasks": [{"title": "do x"}]}\n---\n## H1\nhello world\n')
    cs = chunk_file(f)
    assert [c.heading for c in cs] == ["Overview", "H1"] and cs[1].citation == "day-99.md § H1"


def test_real_corpus_loads_all_days():
    cs = load_corpus()
    assert {c.file for c in cs} >= {"day-01.md", "day-28.md"} and all(c.text.strip() for c in cs)


def test_smaller_chunks_means_more_chunks():
    assert len(load_corpus(max_words=40, overlap=5)) > len(load_corpus(max_words=300, overlap=5))


# ---- retrieval primitives
def test_bm25_ranks_matching_doc_first_and_idf_matters():
    docs = ["the cat sat", "dogs bark loudly", "kubernetes pods and deployments", "pods"]
    b = BM25(docs)
    assert b.search("kubernetes pods")[0][0] == 2
    assert b.search("zzz") == []


def test_tokenizer_keeps_n_plus_one():
    assert "nplus1" in tokenize("The N+1 problem")


def test_hashing_embedder_is_unit_norm_deterministic_and_similar_texts_closer():
    e = HashingEmbedder()
    a, b, c = e.embed(["cache stampede on hot key", "hot key cache stampede fix", "kubernetes rolling update"])
    assert math.isclose(math.sqrt(sum(x * x for x in a)), 1.0, rel_tol=1e-9)
    assert a == e.embed(["cache stampede on hot key"])[0]
    assert cosine(a, b) > cosine(a, c)


def test_pluggable_embedder_interface():
    class OneHot:
        def embed(self, texts):
            return [[1.0, 0.0] if "a" in t else [0.0, 1.0] for t in texts]
    assert VectorIndex(["a", "zzz"], OneHot()).search("a", 1)[0][0] == 0


def test_rrf_rewards_agreement():
    fused = rrf([[1, 2, 3], [3, 1, 4]])
    assert [d for d, _ in fused][:2] == [1, 3] and fused[0][1] > fused[-1][1]


# ---- end-to-end behaviour
@pytest.fixture(scope="module")
def retriever():
    return Retriever(load_corpus())


def test_n_plus_1_question_cites_day_10(retriever):
    hits = retrieve(retriever, "What are three fixes for the N+1 problem?", 3)
    assert any(h.chunk.file == "day-10.md" for h in hits)  # the lesson's own expectation


def test_answer_has_citation_and_abstains_when_unknown(retriever):
    q = "How do I prevent a cache stampede?"
    ans = extractive_answer(q, retrieve(retriever, q, 3))
    assert "day-17.md" in ans and "[1]" in ans
    q2 = "What is the capital of Australia?"
    assert extractive_answer(q2, retrieve(retriever, q2, 3)) == IDK


# ---- the eval harness: thresholds are set below numbers measured on this corpus (see README)
def test_golden_set_is_big_enough():
    g = load_golden()
    assert sum(1 for x in g if x["expected"]) >= 15 and any(not x["expected"] for x in g)


@pytest.mark.parametrize("mode,min_r3,min_mrr", [("hybrid", 0.90, 0.80), ("bm25", 0.90, 0.80), ("vector", 0.70, 0.60)])
def test_recall_at_3_and_mrr(mode, min_r3, min_mrr):
    m = evaluate(mode=mode)
    assert m["recall@3"] >= min_r3 and m["mrr"] >= min_mrr, m


def test_abstention_on_unanswerable_questions():
    m = evaluate()
    assert m["abstain_rate"] == 1.0 and m["false_abstain_rate"] <= 0.15
