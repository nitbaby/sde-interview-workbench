import { Link } from 'react-router-dom';
import { days, meta, trackById } from '../content';
import { useProgress } from '../progress';
import { addDays, currentDayNumber, dayProgress } from '../stats';
import Bar from '../components/Bar';

export default function Plan() {
  const s = useProgress();
  const cur = currentDayNumber(s.startDate);
  return (
    <>
      <h1>{meta.totalDays}-day plan</h1>
      {meta.weeks.map((w) => (
        <section key={w.week} className="week">
          <h2>Week {w.week}: {w.title}</h2>
          <p className="muted">{w.goal}</p>
          <div className="grid days">
            {days.filter((d) => d.week === w.week).map((d) => {
              const p = dayProgress(d, s);
              const pct = Math.round((p.done / p.total) * 100);
              const tracksOfDay = [...new Set(d.tasks.map((t) => t.track))];
              return (
                <Link key={d.day} to={`/day/${d.day}`} className={`card daycard ${p.complete ? 'complete' : ''} ${cur === d.day ? 'today' : ''}`}>
                  <div className="row between">
                    <strong>Day {d.day}</strong>
                    <span className="muted">{s.startDate ? addDays(s.startDate, d.day - 1).slice(5) : `${Math.round(p.minutes / 60 * 10) / 10}h`}</span>
                  </div>
                  <div className="daytitle">{d.title}</div>
                  <div className="dots">{tracksOfDay.map((t) => <i key={t} title={trackById(t).name} style={{ background: trackById(t).color }} />)}</div>
                  <Bar pct={pct} />
                </Link>
              );
            })}
          </div>
        </section>
      ))}
    </>
  );
}
