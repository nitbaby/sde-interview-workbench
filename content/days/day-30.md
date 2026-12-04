---
{
  "day": 30,
  "week": 4,
  "title": "Final mock day & gap plan",
  "summary": "Simulate the real thing end to end, score yourself, and write the plan for the remaining gaps.",
  "quiz": "dsa",
  "deeper": [
    {"label": "Pramp: free peer mock interviews", "url": "https://www.pramp.com/", "kind": "tool"},
    {"label": "interviewing.io: mock interviews and guides", "url": "https://interviewing.io/", "kind": "tool"},
    {"label": "Tech Interview Handbook: system design", "url": "https://www.techinterviewhandbook.org/system-design/", "kind": "article"},
    {"label": "Google SRE Book: postmortem culture", "url": "https://sre.google/sre-book/postmortem-culture/", "kind": "book"}
  ],
  "tasks": [
    { "title": "Round 1: DSA, 2 problems in 60 min (unseen), narrated", "track": "dsa", "type": "mock", "minutes": 60 },
    { "title": "Round 2: System design, 45 min (pick an unseen prompt) + 10 min self-critique", "track": "system-design", "type": "mock", "minutes": 55 },
    { "title": "Round 3: Tech deep-dive: 20 min each on Java/Spring, then Kubernetes/AWS, then your AI agent project", "track": "career", "type": "mock", "minutes": 60 },
    { "title": "Run the full mixed quiz (20 questions) and write your gap plan", "track": "career", "type": "review", "minutes": 30 }
  ]
}
---
## Simulation rules
- Ideally with a **human partner** (peer, mentor, or a paid mock service). If solo, use an AI as interviewer: ask it to play a strict senior interviewer, give you a prompt, interrupt with follow-ups, and score you against the rubric afterwards. Don't let it hand you answers.
- Same constraints as the real thing: timer, camera on, no notes, no IDE autocomplete for DSA.
- Breaks of 10 minutes between rounds.

## Suggested unseen prompts
**DSA**: Word Ladder · Course Schedule II · LRU/LFU Cache · Serialize N-ary Tree · Trapping Rain Water.
**System design**: Design a ride-matching service · Design a Google Docs-style collaborative editor · Design a flight search aggregator with caching and partner APIs · Design a metrics/monitoring system.
**Deep-dive probes**: *Spring*: "Your endpoint's p99 doubled after a deploy. Walk me through it." *K8s*: "Pods are Pending / CrashLooping / healthy but unreachable." *AWS*: "Design a secure VPC for a three-tier app." *AI*: "How would you evaluate and safely ship an agent that can book on a user's behalf?"

## Score yourself (1-5)
| Area | Score | Evidence | Next action |
|---|---|---|---|
| Problem solving & coding | | | |
| System design | | | |
| Java/Spring depth | | | |
| DevOps/cloud | | | |
| Full stack | | | |
| Agentic AI | | | |
| Communication | | | |
| Behavioral stories | | | |

## The gap plan (write it now)
For every row scoring ≤ 3, write:
1. The **specific sub-topic** (not "system design" but "sharding and rebalancing").
2. One **resource** (day in this plan, a book chapter, a doc).
3. One **practice task** with a date.

## Keep the habit going
- 1 DSA problem/day, 1 system design/week, re-take quizzes weekly.
- Re-do TripDesk with a deliberate twist (add a saga, swap Kafka for SQS, add an LLM concierge).
- Write a blog post or README section teaching one thing you learned; teaching is the best test.

**You've finished the 30 days.** Update `content/` with anything you wish had been there; that's how this plan improves for the next person.
