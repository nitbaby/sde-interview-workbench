import { Link, useParams } from 'react-router-dom';
import { dayByNumber, days, meta, quizzes, trackById } from '../content';
import { setTasks, toggleTask, useProgress } from '../progress';
import { addDays, dayProgress } from '../stats';
import Markdown from '../components/Markdown';
import TrackBadge from '../components/TrackBadge';
import Bar from '../components/Bar';
import type { LinkKind } from '../types';

const KIND: Record<LinkKind, string> = {
  docs: '📘 Docs', book: '📚 Book', article: '📰 Article', video: '🎬 Video',
  course: '🎓 Course', tool: '🛠️ Tool', paper: '📄 Paper', practice: '✍️ Practice',
};

const labUrl = (path: string) =>
  meta.repoUrl ? `${meta.repoUrl.replace(/\/$/, '')}/tree/${meta.repoBranch ?? 'main'}/${path}` : undefined;

export default function Day() {
  const { n } = useParams();
  const s = useProgress();
  const day = dayByNumber(Number(n));
  if (!day) return <p>No such day. <Link to="/plan">Back to plan</Link></p>;
  const p = dayProgress(day, s);
  const prev = days.find((d) => d.day === day.day - 1);
  const next = days.find((d) => d.day === day.day + 1);

  return (
    <>
      <p className="crumb"><Link to="/plan">← Plan</Link> · Week {day.week}{s.startDate ? ` · ${addDays(s.startDate, day.day - 1)}` : ''}</p>
      <h1>Day {day.day}: {day.title}</h1>
      <p className="muted">{day.summary}</p>

      <section className="card">
        <div className="row between">
          <h2>Checklist <span className="muted">· {p.done}/{p.total} · {Math.round(p.minutes / 60 * 10) / 10}h planned</span></h2>
          <button onClick={() => setTasks(day.tasks.map((t) => t.id), !p.complete)}>{p.complete ? 'Reset day' : 'Mark all done'}</button>
        </div>
        <Bar pct={Math.round((p.done / p.total) * 100)} />
        <ul className="tasklist">
          {day.tasks.map((t) => (
            <li key={t.id} className={s.tasks[t.id] ? 'done' : ''}>
              <label>
                <input type="checkbox" checked={!!s.tasks[t.id]} onChange={() => toggleTask(t.id)} />
                <span>
                  <TrackBadge id={t.track} /> <span className="type">{t.type}</span> {t.title}
                  <span className="muted"> · {t.minutes} min</span>
                </span>
              </label>
              {t.links && (
                <div className="links">
                  {t.links.map((l) => <a key={l.url} href={l.url} target="_blank" rel="noreferrer noopener">{l.label} ↗</a>)}
                </div>
              )}
            </li>
          ))}
        </ul>
        {day.quiz && quizzes[day.quiz] && (
          <Link className="btn" to={`/quiz?track=${day.quiz}`}>Checkpoint quiz: {trackById(day.quiz).name} →</Link>
        )}
      </section>

      <section className="card"><Markdown>{day.body}</Markdown></section>

      {day.labs && day.labs.length > 0 && (
        <section className="card">
          <h2>Runnable labs</h2>
          <p className="muted">Clone the repo and run these locally. Each folder has a README with tasks, a starter with self-checks, and a reference solution.</p>
          <ul className="reflist">
            {day.labs.map((l) => (
              <li key={l.path}>
                <strong>{l.label}</strong>
                <br />
                {labUrl(l.path) ? <a href={labUrl(l.path)} target="_blank" rel="noreferrer noopener"><code>{l.path}</code> ↗</a> : <code>{l.path}</code>}
              </li>
            ))}
          </ul>
        </section>
      )}

      {day.deeper.length > 0 && (
        <section className="card">
          <h2>Go deeper</h2>
          <p className="muted">Primary sources and well-regarded references for today's topics. Pick one or two; you don't need them all.</p>
          <ul className="reflist">
            {day.deeper.map((l) => (
              <li key={l.url}>
                <span className="kind">{KIND[l.kind]}</span>{' '}
                <a href={l.url} target="_blank" rel="noreferrer noopener">{l.label} ↗</a>
              </li>
            ))}
          </ul>
        </section>
      )}

      <div className="row between">
        {prev ? <Link className="btn" to={`/day/${prev.day}`}>← Day {prev.day}</Link> : <span />}
        {next ? <Link className="btn primary" to={`/day/${next.day}`}>Day {next.day} →</Link> : <span />}
      </div>
    </>
  );
}
