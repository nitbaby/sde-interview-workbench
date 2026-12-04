# Lab 02: mini-RAG over this repo's notes (day 27)

```bash
python rag.py "What are three fixes for the N+1 problem?"
python rag.py --mode bm25 --k 5 "how do I prevent a cache stampede"
python rag.py "What is the capital of Australia?"      # -> "I don't know ..." (coverage threshold)
python rag.py --live "..."                              # LLM generation over retrieved chunks (unverified)
python evals/run_eval.py --verbose
pytest -q
```

| File | Role |
|---|---|
| `chunking.py` | split `content/days/*.md` on `##`/`###` headings (ignoring code fences), word windows with overlap, citation = `file § heading` |
| `retrieval.py` | tokenizer, hand-written **BM25**, `Embedder` interface + toy `HashingEmbedder`, cosine `VectorIndex`, **RRF** fusion, `Retriever` (bm25/vector/hybrid) |
| `rag.py` | CLI: top chunks, extractive template answer, abstain when fewer than 50% of query terms appear in the best chunk |
| `evals/golden.jsonl` | 24 answerable questions (expected file + heading substring; several allow multiple acceptable chunks) + 4 unanswerable |
| `evals/run_eval.py` | recall@1/3/5, MRR, abstention rates |

The hashing embedder is **not semantic** (no synonyms); it exists to show vector-search mechanics. Plug a real model in by implementing `Embedder.embed`.

## Measured results (this corpus: 163-480 chunks, 24 answerable questions)
Default `--max-words 150 --overlap 30` (183 chunks):

| mode | recall@1 | recall@3 | recall@5 | MRR |
|---|---|---|---|---|
| bm25 | 0.83 | 1.00 | 1.00 | 0.917 |
| vector (hashing) | 0.67 | 0.83 | 0.92 | 0.741 |
| hybrid (RRF) | 0.79 | 1.00 | 1.00 | 0.896 |

Hybrid abstains on 4/4 unanswerable questions and wrongly abstains on 8% (2/24) of answerable ones.

Chunking sweep (hybrid):

| max_words / overlap | chunks | recall@1 | recall@3 | MRR |
|---|---|---|---|---|
| 40 / 0 | 416 | 0.75 | 0.96 | 0.858 |
| 40 / 10 | 480 | 0.79 | 1.00 | 0.882 |
| 80 / 15 | 267 | 0.75 | 1.00 | 0.868 |
| 150 / 30 | 183 | 0.79 | 1.00 | 0.896 |
| 300 / 50 | 163 | 0.75 | 1.00 | 0.875 |

Honest caveats: I wrote the questions after reading the corpus headings, the set is small, and BM25 benefits from questions that reuse the notes' vocabulary, so treat these as optimistic. Tests assert thresholds below the measured values (hybrid/bm25 recall@3 >= 0.90, MRR >= 0.80; vector recall@3 >= 0.70) so they catch regressions without being flaky.

## Tasks
1. Sweep `--max-words` and `--overlap` (try 20/0 and 600/100). Which metric moves first? Why does recall@1 move more than recall@3?
2. Add 10 harder, paraphrased questions to `golden.jsonl` that avoid the notes' vocabulary. Does BM25 fall behind? Does hybrid help?
3. Implement `Embedder` with a real model (e.g. sentence-transformers) and re-run the table above.
4. Tune `--min-coverage`: find the value that maximises correct abstentions without refusing answerable questions.
5. Add a reranker step (e.g. rerank the top 10 by phrase overlap) and measure MRR.
