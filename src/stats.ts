import { days, tracks } from './content';
import type { DayDef } from './types';
import type { State } from './progress';

export const localDate = (d = new Date()) =>
  `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;

const dayMs = 86_400_000;
const toUtcDay = (iso: string) => {
  const [y, m, d] = iso.split('-').map(Number);
  return Date.UTC(y, m - 1, d);
};

/** 1-based plan day for today. <1 = not started yet, >total = finished the calendar. */
export function currentDayNumber(start: string | undefined, today = localDate()): number | null {
  if (!start) return null;
  return Math.floor((toUtcDay(today) - toUtcDay(start)) / dayMs) + 1;
}

export const addDays = (iso: string, n: number) => localDate(new Date(toUtcDay(iso) + n * dayMs + 12 * 3_600_000));

export function dayProgress(day: DayDef, s: State) {
  const done = day.tasks.filter((t) => s.tasks[t.id]).length;
  const minutes = day.tasks.reduce((a, t) => a + t.minutes, 0);
  const doneMinutes = day.tasks.filter((t) => s.tasks[t.id]).reduce((a, t) => a + t.minutes, 0);
  return { done, total: day.tasks.length, minutes, doneMinutes, complete: done === day.tasks.length && day.tasks.length > 0 };
}

export function overall(s: State) {
  let done = 0, total = 0, minutes = 0, doneMinutes = 0, daysComplete = 0;
  for (const d of days) {
    const p = dayProgress(d, s);
    done += p.done; total += p.total; minutes += p.minutes; doneMinutes += p.doneMinutes;
    if (p.complete) daysComplete++;
  }
  return { done, total, minutes, doneMinutes, daysComplete, pct: total ? Math.round((done / total) * 100) : 0 };
}

export function trackProgress(s: State) {
  return tracks.map((tr) => {
    let done = 0, total = 0, minutes = 0;
    for (const d of days) for (const t of d.tasks) {
      if (t.track !== tr.id) continue;
      total++; minutes += t.minutes;
      if (s.tasks[t.id]) done++;
    }
    return { track: tr, done, total, minutes, pct: total ? Math.round((done / total) * 100) : 0 };
  }).filter((t) => t.total > 0);
}

/** consecutive days (ending today or yesterday) with at least one completed task */
export function streak(s: State, today = localDate()) {
  const active = new Set(Object.values(s.tasks).map((iso) => localDate(new Date(iso))));
  let cursor = active.has(today) ? today : addDays(today, -1);
  let n = 0;
  while (active.has(cursor)) { n++; cursor = addDays(cursor, -1); }
  return n;
}

export function quizAccuracy(s: State) {
  const acc: Record<string, { c: number; t: number }> = {};
  for (const a of s.attempts) for (const [tr, v] of Object.entries(a.byTrack)) {
    acc[tr] ??= { c: 0, t: 0 };
    acc[tr].c += v.c; acc[tr].t += v.t;
  }
  return acc;
}
