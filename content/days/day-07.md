---
{
  "day": 7, "week": 1,
  "title": "Week 1 review & first mock",
  "summary": "Consolidate. Re-do your weakest topics, take the quizzes, and run a timed DSA session.",
  "quiz": "dsa",
  "deeper": [
    {"label": "Tech Interview Handbook", "url": "https://www.techinterviewhandbook.org/", "kind": "article"},
    {"label": "NeetCode 150 practice list", "url": "https://neetcode.io/practice", "kind": "practice"},
    {"label": "Anki spaced-repetition flashcards", "url": "https://apps.ankiweb.net/", "kind": "tool"}
  ],
  "tasks": [
    { "title": "Take the Java quiz and the DSA quiz; review every wrong answer", "track": "java", "type": "review", "minutes": 30 },
    { "title": "Redo the two problems you found hardest this week without hints", "track": "dsa", "type": "review", "minutes": 60 },
    { "title": "Timed mock: 2 medium problems in 45 min, narrating aloud (record yourself)", "track": "career", "type": "mock", "minutes": 60 },
    { "title": "Write a one-page 'Java gotchas' sheet in your own words", "track": "java", "type": "review", "minutes": 30 }
  ]
}
---
## Checkpoint
By now you should be able to, without notes:
- [ ] Explain the `equals`/`hashCode` contract and HashMap resize/treeify behaviour.
- [ ] Write an LRU cache from scratch.
- [ ] Choose between `synchronized`, `ReentrantLock`, atomics and explain *why*.
- [ ] Compose three async calls with timeout and fallback.
- [ ] Describe what a virtual thread is and when it won't help.
- [ ] Diagnose a memory leak from GC logs and a heap dump.
- [ ] Recognise: hash map, two pointers, sliding window, monotonic stack, fast/slow pointers, binary search on answer.

## How to run the timed mock
1. Pick two **unseen** mediums (hash/array and linked-list/stack).
2. Timer for 45 minutes. Use a plain editor (no autocomplete) or a whiteboard.
3. Talk the whole time: restate the problem, propose brute force, optimise, state complexity, test with an edge case.
4. Record your screen/voice. Watch it at 1.5x and note: long silences, unclear explanations, skipped edge cases.

## Retrospective (5 minutes)
Write three bullets in a notes file:
- What I now understand that I didn't on day 1.
- The topic I still avoid.
- What I'll change next week.

> Spaced repetition tip: create flashcards (Anki or paper) for every wrong quiz answer. Re-read them on days 14, 21 and 28.

Rest properly tonight. Week 2 is Spring Boot, and you'll start building **TripDesk**. See `docs/CAPSTONE.md` in the repo for the spec.
