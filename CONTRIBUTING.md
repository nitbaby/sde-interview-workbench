# Contributing

The plan is **data, not code**. Most contributions only touch `content/`.

## Add or fix a day
`content/days/day-NN.md` = a JSON front-matter block + a Markdown body.

```markdown
---
{
  "day": 3, "week": 1,
  "title": "Short, specific title",
  "summary": "One sentence shown on cards.",
  "quiz": "java",
  "tasks": [
    { "title": "What to do", "track": "java", "type": "hands-on", "minutes": 45,
      "links": [{ "label": "Docs", "url": "https://..." }] }
  ]
}
---
## Markdown body: concepts, a runnable lab, interview questions
```

- `deeper` (3+ links, https, each with `label`, `url`, `kind` = docs|book|article|video|course|tool|paper|practice): prefer primary sources. Run `npm run check:links` after adding.
- `labs` (optional): `{ "label", "path" }` where `path` is an existing folder under `labs/`.
- `track` must exist in `content/tracks.json`.
- `type` is one of `learn | hands-on | practice | review | mock`.
- Aim for 2-4 hours/day. Every day should contain at least one **runnable** hands-on task, with code the learner can paste.
- Task ids are derived from position (`d3t2`). **Reordering tasks resets learners' ticks for that task**, so append where possible.

## Add quiz questions
Edit `content/quizzes/<track>.json`:
```json
{ "id": "java-09", "q": "...", "options": ["a", "b", "c", "d"], "answer": 1, "explanation": "Why, in 1-2 sentences." }
```
`answer` is the zero-based index. Ids must be unique and never reused. Prefer questions that test *reasoning* over trivia, and always explain.

## Validate
```bash
npm test        # content validation + unit tests
npm run build   # typecheck + production build
```
CI runs both on every PR.

## Add or change a lab
- Put it under `labs/<area>/`, with a README (goal, run command, tasks, expected output), a starter with self-checks that fail until the TODOs are done, and a `solution/`.
- Run it for real before opening a PR, and say in the lab README what you did *not* verify.
- Never commit build output (`target/`, `node_modules/`, `dist/`, `__pycache__/`), credentials, or company-internal URLs.

## Style
- Plain, direct language; no hype.
- Verify technical claims, and link primary sources (official docs) rather than blogs.
- Avoid pinning exact library versions in prose unless it matters.
- Code samples should compile/run as shown or be clearly marked as fragments.
