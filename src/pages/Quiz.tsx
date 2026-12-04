import { useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { quizzes, tracks, trackById } from '../content';
import { recordAttempt, useProgress } from '../progress';
import { quizAccuracy } from '../stats';
import type { Question } from '../types';

type Q = Question & { track: string };

const shuffle = <T,>(a: T[]) => {
  const x = [...a];
  for (let i = x.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [x[i], x[j]] = [x[j], x[i]]; }
  return x;
};

export default function Quiz() {
  const [params, setParams] = useSearchParams();
  const s = useProgress();
  const [session, setSession] = useState<Q[] | null>(null);
  const initial = params.get('track') ?? 'all';
  const [scope, setScope] = useState(initial);
  const [count, setCount] = useState(10);

  const pool = useMemo<Q[]>(
    () => Object.entries(quizzes).filter(([t]) => scope === 'all' || t === scope).flatMap(([t, qs]) => qs.map((q) => ({ ...q, track: t }))),
    [scope],
  );
  const acc = quizAccuracy(s);

  if (session) return <Runner questions={session} scope={scope} onExit={() => setSession(null)} onRetry={(q) => setSession(shuffle(q))} />;

  return (
    <>
      <h1>Test your learning</h1>
      <section className="card">
        <label className="field">Topic
          <select value={scope} onChange={(e) => { setScope(e.target.value); setParams(e.target.value === 'all' ? {} : { track: e.target.value }); }}>
            <option value="all">All topics (mixed)</option>
            {tracks.filter((t) => quizzes[t.id]).map((t) => <option key={t.id} value={t.id}>{t.icon} {t.name} ({quizzes[t.id].length})</option>)}
          </select>
        </label>
        <label className="field">Questions
          <select value={count} onChange={(e) => setCount(Number(e.target.value))}>
            {[5, 10, 20].map((n) => <option key={n} value={n}>{n}</option>)}
            <option value={999}>All ({pool.length})</option>
          </select>
        </label>
        <button className="primary" disabled={!pool.length} onClick={() => setSession(shuffle(pool).slice(0, count))}>Start quiz</button>
      </section>

      <section className="card">
        <h2>History</h2>
        {s.attempts.length === 0 && <p className="muted">No attempts yet.</p>}
        {[...s.attempts].reverse().slice(0, 8).map((a) => (
          <div key={a.ts} className="row between hist">
            <span>{new Date(a.ts).toLocaleString()} · {a.scope === 'all' ? 'Mixed' : trackById(a.scope).name}</span>
            <strong>{a.correct}/{a.total}</strong>
          </div>
        ))}
        {Object.keys(acc).length > 0 && (
          <p className="muted">Lifetime accuracy: {Object.entries(acc).map(([t, v]) => `${trackById(t).name} ${Math.round((v.c / v.t) * 100)}%`).join(' · ')}</p>
        )}
      </section>
    </>
  );
}

function Runner({ questions, scope, onExit, onRetry }: { questions: Q[]; scope: string; onExit: () => void; onRetry: (q: Q[]) => void }) {
  const [i, setI] = useState(0);
  const [picked, setPicked] = useState<number | null>(null);
  const [answers, setAnswers] = useState<{ q: Q; ok: boolean }[]>([]);
  const finished = answers.length === questions.length;
  const [saved, setSaved] = useState(false);

  if (finished) {
    const correct = answers.filter((a) => a.ok).length;
    const missed = answers.filter((a) => !a.ok).map((a) => a.q);
    if (!saved) {
      const byTrack: Record<string, { c: number; t: number }> = {};
      for (const a of answers) { byTrack[a.q.track] ??= { c: 0, t: 0 }; byTrack[a.q.track].t++; if (a.ok) byTrack[a.q.track].c++; }
      recordAttempt({ ts: new Date().toISOString(), scope, total: answers.length, correct, missed: missed.map((m) => m.id), byTrack });
      setSaved(true);
    }
    return (
      <>
        <h1>Result: {correct}/{answers.length}</h1>
        <section className="card">
          {missed.length === 0 ? <p>Perfect score. 🎉</p> : <h2>Review these</h2>}
          {missed.map((q) => (
            <div key={q.id} className="review">
              <p><strong>{q.q}</strong></p>
              <p className="ok">✔ {q.options[q.answer]}</p>
              <p className="muted">{q.explanation}</p>
            </div>
          ))}
          <div className="row">
            {missed.length > 0 && <button className="primary" onClick={() => onRetry(missed)}>Retry missed ({missed.length})</button>}
            <button onClick={onExit}>Back</button>
          </div>
        </section>
      </>
    );
  }

  const q = questions[i];
  const answered = picked !== null;
  const choose = (idx: number) => { if (!answered) setPicked(idx); };
  const next = () => { setAnswers([...answers, { q, ok: picked === q.answer }]); setPicked(null); setI(i + 1); };

  return (
    <>
      <p className="crumb">Question {i + 1} of {questions.length} · {trackById(q.track).name}</p>
      <section className="card">
        <h2>{q.q}</h2>
        <div className="options">
          {q.options.map((o, idx) => (
            <button key={idx} onClick={() => choose(idx)} className={`opt ${answered ? (idx === q.answer ? 'right' : idx === picked ? 'wrong' : '') : ''}`}>{o}</button>
          ))}
        </div>
        {answered && (
          <div className="explain">
            <strong>{picked === q.answer ? 'Correct.' : 'Not quite.'}</strong> {q.explanation}
          </div>
        )}
        <div className="row between">
          <button onClick={onExit}>Quit</button>
          <button className="primary" disabled={!answered} onClick={next}>{i + 1 === questions.length ? 'Finish' : 'Next'}</button>
        </div>
      </section>
    </>
  );
}
