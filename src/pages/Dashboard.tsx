import { Link } from 'react-router-dom';
import { dayByNumber, days, meta, quizzes, trackById } from '../content';
import { setStartDate, useProgress } from '../progress';
import { addDays, currentDayNumber, dayProgress, localDate, overall, quizAccuracy, streak, trackProgress } from '../stats';
import Ring from '../components/Ring';
import Bar from '../components/Bar';
import TrackBadge from '../components/TrackBadge';

export default function Dashboard() {
  const s = useProgress();
  const o = overall(s);
  const cur = currentDayNumber(s.startDate);
  const today = cur && cur >= 1 && cur <= meta.totalDays ? dayByNumber(cur) : undefined;
  // "Next up" = today's day if scheduled, else the first incomplete day.
  const next = today ?? days.find((d) => !dayProgress(d, s).complete);
  const upcoming = next ? days.filter((d) => d.day > next.day).slice(0, 3) : [];
  const acc = quizAccuracy(s);
  const weak = Object.entries(acc)
    .filter(([, v]) => v.t >= 3)
    .map(([id, v]) => ({ id, pct: Math.round((v.c / v.t) * 100) }))
    .sort((a, b) => a.pct - b.pct)
    .slice(0, 3);
  const behind = cur && cur > 1 ? days.filter((d) => d.day < Math.min(cur, meta.totalDays + 1) && !dayProgress(d, s).complete).length : 0;

  return (
    <>
      <h1>{meta.tagline}</h1>

      {!s.startDate && (
        <div className="card callout">
          <div>
            <h3>Ready to begin?</h3>
            <p>Pick a start date and the plan becomes a calendar: each day shows what's due. You can also ignore dates and just work through the days in order.</p>
          </div>
          <button className="primary" onClick={() => setStartDate(localDate())}>Start today</button>
        </div>
      )}
      {cur !== null && cur < 1 && <div className="card">Your plan starts {addDays(s.startDate!, 0)} (in {1 - cur} days).</div>}
      {cur !== null && cur > meta.totalDays && <div className="card">The {meta.totalDays}-day calendar has ended. Use the Plan page to finish anything left, or reset the start date in Settings.</div>}

      <div className="grid stats">
        <div className="card center"><Ring pct={o.pct} /><p className="muted">Overall</p></div>
        <div className="card"><div className="big">{o.daysComplete}<small>/{days.length}</small></div><p className="muted">days completed</p></div>
        <div className="card"><div className="big">{Math.round(o.doneMinutes / 60)}<small>h / {Math.round(o.minutes / 60)}h</small></div><p className="muted">study time done</p></div>
        <div className="card"><div className="big">{streak(s)}🔥</div><p className="muted">day streak</p></div>
      </div>

      {next && (
        <section className="card">
          <div className="row between">
            <h2>{today ? `Today · Day ${next.day}` : `Next up · Day ${next.day}`}</h2>
            <Link className="btn primary" to={`/day/${next.day}`}>Open</Link>
          </div>
          <h3>{next.title}</h3>
          <p className="muted">{next.summary}</p>
          <Bar pct={Math.round((dayProgress(next, s).done / next.tasks.length) * 100)} />
          <ul className="tasklist compact">
            {next.tasks.map((t) => (
              <li key={t.id} className={s.tasks[t.id] ? 'done' : ''}>
                <TrackBadge id={t.track} /> {t.title} <span className="muted">· {t.minutes}m</span>
              </li>
            ))}
          </ul>
          {behind > 0 && <p className="warn">You have {behind} earlier day{behind > 1 ? 's' : ''} unfinished. Catch up on the <Link to="/plan">Plan</Link> page, or shift your start date in Settings.</p>}
        </section>
      )}

      <div className="grid two">
        <section className="card">
          <h2>Progress by track</h2>
          {trackProgress(s).map(({ track, pct, done, total }) => (
            <div key={track.id} className="trackrow">
              <div className="row between"><span>{track.icon} {track.name}</span><span className="muted">{done}/{total}</span></div>
              <Bar pct={pct} color={track.color} />
            </div>
          ))}
        </section>

        <section className="card">
          <h2>Coming up</h2>
          {upcoming.map((d) => (
            <Link key={d.day} to={`/day/${d.day}`} className="upcoming">
              <strong>Day {d.day}</strong> {d.title}
              <span className="muted">{s.startDate ? ` · ${addDays(s.startDate, d.day - 1)}` : ''}</span>
            </Link>
          ))}
          {upcoming.length === 0 && <p className="muted">Nothing after this. Nice.</p>}

          <h2 style={{ marginTop: 24 }}>Quiz focus</h2>
          {weak.length ? (
            <>
              <p className="muted">Lowest scoring areas (3+ answers):</p>
              {weak.map((w) => (
                <Link key={w.id} to={`/quiz?track=${w.id}`} className="upcoming">
                  {trackById(w.id).icon} {trackById(w.id).name} <strong>{w.pct}%</strong>
                </Link>
              ))}
            </>
          ) : (
            <p className="muted">Take a quiz ({Object.values(quizzes).reduce((a, q) => a + q.length, 0)} questions available) and weak spots show up here.</p>
          )}
        </section>
      </div>
    </>
  );
}
