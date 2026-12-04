"""Retrieval building blocks, standard library only.

* ``tokenize``      : lowercase, light stemming, stopword removal.
* ``BM25``          : lexical ranking implemented by hand.
* ``Embedder``      : the pluggable interface; ``HashingEmbedder`` is a toy implementation.
* ``VectorIndex``   : brute-force cosine search over any Embedder.
* ``rrf``           : Reciprocal Rank Fusion for hybrid retrieval.
* ``Retriever``     : modes "bm25" | "vector" | "hybrid".
"""
from __future__ import annotations

import hashlib
import math
import re
from collections import Counter
from typing import Protocol, Sequence

STOP = set("""a an the of to in on for and or is are was were be been it its this that these those with as at by from how what which who
why when where do does did can could should would will you your i we they them there than then so if not no but about into over per
three two one fix fixes""".split())  # numbers-as-words and 'fix' are noise for these notes


def tokenize(text: str, keep_stop: bool = False) -> list[str]:
    text = re.sub(r"n\+1", "nplus1", text.lower())
    out = []
    for t in re.findall(r"[a-z0-9]+", text):
        if not keep_stop and t in STOP:
            continue
        if len(t) > 4 and t.endswith("ies"):
            t = t[:-3] + "y"
        elif len(t) > 3 and t.endswith("s") and not t.endswith("ss"):
            t = t[:-1]
        out.append(t)
    return out


class BM25:
    def __init__(self, docs: Sequence[str], k1: float = 1.5, b: float = 0.75):
        self.k1, self.b = k1, b
        self.tf = [Counter(tokenize(d)) for d in docs]
        self.len = [sum(c.values()) for c in self.tf]
        self.avg = sum(self.len) / max(1, len(docs))
        df: Counter = Counter()
        for c in self.tf:
            df.update(c.keys())
        n = len(docs)
        self.idf = {t: math.log(1 + (n - d + 0.5) / (d + 0.5)) for t, d in df.items()}

    def score(self, query: str) -> list[float]:
        q = tokenize(query)
        scores = []
        for tf, dl in zip(self.tf, self.len):
            s = 0.0
            for t in q:
                f = tf.get(t, 0)
                if f:
                    s += self.idf[t] * f * (self.k1 + 1) / (f + self.k1 * (1 - self.b + self.b * dl / self.avg))
            scores.append(s)
        return scores

    def search(self, query: str, k: int = 5) -> list[tuple[int, float]]:
        sc = self.score(query)
        return sorted(((i, s) for i, s in enumerate(sc) if s > 0), key=lambda x: -x[1])[:k]


class Embedder(Protocol):
    """Swap in a real model (sentence-transformers, Voyage, OpenAI...) by implementing this."""
    def embed(self, texts: Sequence[str]) -> list[list[float]]: ...


class HashingEmbedder:
    """Toy embedding: signed hashing of unigrams + bigrams into ``dim`` buckets, L2-normalised.

    It is NOT semantic (no synonyms); it only demonstrates the vector-search mechanics.
    """
    def __init__(self, dim: int = 512):
        self.dim = dim

    def _h(self, s: str) -> tuple[int, float]:
        d = hashlib.md5(s.encode()).digest()
        return int.from_bytes(d[:4], "big") % self.dim, 1.0 if d[4] & 1 else -1.0

    def embed(self, texts: Sequence[str]) -> list[list[float]]:
        out = []
        for text in texts:
            toks = tokenize(text)
            feats = toks + [f"{a}_{b}" for a, b in zip(toks, toks[1:])]
            v = [0.0] * self.dim
            for f in feats:
                i, sgn = self._h(f)
                v[i] += sgn
            n = math.sqrt(sum(x * x for x in v)) or 1.0
            out.append([x / n for x in v])
        return out


def cosine(a: Sequence[float], b: Sequence[float]) -> float:
    return sum(x * y for x, y in zip(a, b)) / ((math.sqrt(sum(x * x for x in a)) * math.sqrt(sum(y * y for y in b))) or 1.0)


class VectorIndex:
    def __init__(self, docs: Sequence[str], embedder: Embedder):
        self.embedder = embedder
        self.vecs = embedder.embed(list(docs))

    def search(self, query: str, k: int = 5) -> list[tuple[int, float]]:
        q = self.embedder.embed([query])[0]
        sc = [(i, cosine(q, v)) for i, v in enumerate(self.vecs)]
        return sorted((x for x in sc if x[1] > 0), key=lambda x: -x[1])[:k]


def rrf(rankings: Sequence[Sequence[int]], k: int = 60) -> list[tuple[int, float]]:
    """Reciprocal Rank Fusion: score(d) = sum over rankers of 1 / (k + rank)."""
    s: dict[int, float] = {}
    for r in rankings:
        for rank, d in enumerate(r, start=1):
            s[d] = s.get(d, 0.0) + 1.0 / (k + rank)
    return sorted(s.items(), key=lambda x: -x[1])


class Retriever:
    def __init__(self, chunks, embedder: Embedder | None = None):
        self.chunks = list(chunks)
        docs = [c.index_text for c in self.chunks]
        self.bm25 = BM25(docs)
        self.vec = VectorIndex(docs, embedder or HashingEmbedder())

    def search(self, query: str, k: int = 5, mode: str = "hybrid", pool: int = 20) -> list[tuple[int, float]]:
        if mode == "bm25":
            return self.bm25.search(query, k)
        if mode == "vector":
            return self.vec.search(query, k)
        if mode == "hybrid":
            a = [i for i, _ in self.bm25.search(query, pool)]
            b = [i for i, _ in self.vec.search(query, pool)]
            return rrf([a, b])[:k]
        raise ValueError(f"unknown mode {mode!r}")

    def coverage(self, query: str, idx: int) -> float:
        """Fraction of distinct query terms present in chunk idx (used for 'I don't know')."""
        q = set(tokenize(query))
        return len(q & set(self.bm25.tf[idx])) / len(q) if q else 0.0
