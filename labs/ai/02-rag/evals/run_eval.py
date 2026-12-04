"""Retrieval eval: recall@k and MRR over evals/golden.jsonl.

    python evals/run_eval.py                         # defaults (hybrid, 150 words, overlap 30)
    python evals/run_eval.py --mode bm25 --max-words 80 --overlap 10 --verbose

A retrieved chunk is a HIT when file matches AND the expected heading is a case-insensitive
substring of the chunk heading, for any acceptable (file, heading) in the question's `expected`.
Questions with `expected: []` are unanswerable: the system should abstain ("I don't know").
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

LAB = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(LAB))

from chunking import DEFAULT_DAYS_DIR, load_corpus  # noqa: E402
from rag import MIN_COVERAGE, retrieve  # noqa: E402
from retrieval import Retriever  # noqa: E402

GOLDEN = Path(__file__).resolve().parent / "golden.jsonl"


def load_golden(path: Path = GOLDEN) -> list[dict]:
    return [json.loads(l) for l in path.read_text().splitlines() if l.strip()]


def is_hit(chunk, expected: list[dict], file_only: bool = False) -> bool:
    return any(chunk.file == e["file"] and (file_only or e["heading"].lower() in chunk.heading.lower()) for e in expected)


def evaluate(max_words: int = 150, overlap: int = 30, mode: str = "hybrid", k: int = 5,
             min_coverage: float = MIN_COVERAGE, days_dir=DEFAULT_DAYS_DIR, golden=None) -> dict:
    golden = golden or load_golden()
    chunks = load_corpus(days_dir, max_words, overlap)
    r = Retriever(chunks)
    pos = [g for g in golden if g["expected"]]
    neg = [g for g in golden if not g["expected"]]
    ranks, file_ranks, rows = [], [], []
    for g in pos:
        hits = retrieve(r, g["question"], k, mode)
        rank = next((h.rank for h in hits if is_hit(h.chunk, g["expected"])), None)
        frank = next((h.rank for h in hits if is_hit(h.chunk, g["expected"], True)), None)
        ranks.append(rank); file_ranks.append(frank)
        rows.append((g["question"], rank, [h.chunk.citation for h in hits[:3]]))
    n = len(pos)
    m = {"chunks": len(chunks), "n": n, "mode": mode, "max_words": max_words, "overlap": overlap, "rows": rows}
    for kk in (1, 3, 5):
        m[f"recall@{kk}"] = sum(1 for x in ranks if x and x <= kk) / n
        m[f"file_recall@{kk}"] = sum(1 for x in file_ranks if x and x <= kk) / n
    m["mrr"] = sum(1 / x for x in ranks if x) / n
    abst = 0
    for g in neg:
        hits = retrieve(r, g["question"], 3, mode)
        abst += (not hits) or hits[0].coverage < min_coverage
    m["abstain_rate"] = abst / len(neg) if neg else None
    # false abstentions: answerable questions we would refuse to answer
    m["false_abstain_rate"] = sum(1 for g in pos if (lambda h: not h or h[0].coverage < min_coverage)(retrieve(r, g["question"], 3, mode))) / n
    return m


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--mode", default="hybrid", choices=["bm25", "vector", "hybrid"])
    ap.add_argument("--max-words", type=int, default=150)
    ap.add_argument("--overlap", type=int, default=30)
    ap.add_argument("--k", type=int, default=5)
    ap.add_argument("--min-coverage", type=float, default=MIN_COVERAGE)
    ap.add_argument("--verbose", action="store_true")
    a = ap.parse_args(argv)
    m = evaluate(a.max_words, a.overlap, a.mode, a.k, a.min_coverage)
    if a.verbose:
        for q, rank, top in m["rows"]:
            print(f"{'ok  ' if rank else 'MISS'} rank={rank}  {q}\n        top3: {top}")
        print()
    print(f"mode={m['mode']} max_words={m['max_words']} overlap={m['overlap']} chunks={m['chunks']} questions={m['n']}")
    print(f"recall@1={m['recall@1']:.2f} recall@3={m['recall@3']:.2f} recall@5={m['recall@5']:.2f} MRR={m['mrr']:.3f}")
    print(f"file-only recall@1={m['file_recall@1']:.2f} @3={m['file_recall@3']:.2f} @5={m['file_recall@5']:.2f}")
    print(f"abstains on unanswerable={m['abstain_rate']:.2f}  wrongly abstains on answerable={m['false_abstain_rate']:.2f}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
