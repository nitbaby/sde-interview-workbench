import { existsSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { days, meta, quizzes, tracks, parseDay } from './content';
import { currentDayNumber, addDays, streak } from './stats';

const trackIds = new Set(tracks.map((t) => t.id));

describe('plan content', () => {
  it('has the expected number of consecutive days', () => {
    expect(days.map((d) => d.day)).toEqual(Array.from({ length: meta.totalDays }, (_, i) => i + 1));
  });

  it('assigns every day to a defined week', () => {
    const weeks = new Set(meta.weeks.map((w) => w.week));
    for (const d of days) expect(weeks.has(d.week), `day ${d.day}`).toBe(true);
  });

  it('has valid tasks (known track, positive minutes, unique ids)', () => {
    const ids = new Set<string>();
    for (const d of days) {
      expect(d.tasks.length, `day ${d.day} has tasks`).toBeGreaterThan(0);
      expect(d.body.length, `day ${d.day} has a body`).toBeGreaterThan(200);
      for (const t of d.tasks) {
        expect(trackIds.has(t.track), `${t.id} track ${t.track}`).toBe(true);
        expect(t.minutes).toBeGreaterThan(0);
        expect(ids.has(t.id)).toBe(false);
        ids.add(t.id);
      }
    }
  });

  it('only references quizzes that exist', () => {
    for (const d of days) if (d.quiz) expect(quizzes[d.quiz], `day ${d.day} quiz ${d.quiz}`).toBeDefined();
  });

  it('has well-formed quiz questions with unique ids', () => {
    const ids = new Set<string>();
    for (const [track, qs] of Object.entries(quizzes)) {
      expect(trackIds.has(track), `quiz file ${track}`).toBe(true);
      for (const q of qs) {
        expect(ids.has(q.id), `dup ${q.id}`).toBe(false);
        ids.add(q.id);
        expect(q.options.length).toBeGreaterThanOrEqual(2);
        expect(q.answer).toBeGreaterThanOrEqual(0);
        expect(q.answer).toBeLessThan(q.options.length);
        expect(q.explanation.length).toBeGreaterThan(10);
      }
    }
  });

  it('gives every day curated "Go deeper" links (3+, https, unique)', () => {
    for (const d of days) {
      expect(d.deeper.length, `day ${d.day} deeper`).toBeGreaterThanOrEqual(3);
      const urls = d.deeper.map((l) => l.url);
      expect(new Set(urls).size, `day ${d.day} duplicate urls`).toBe(urls.length);
      for (const l of d.deeper) {
        expect(l.url.startsWith('https://'), `${l.url}`).toBe(true);
        expect(['docs', 'book', 'article', 'video', 'course', 'tool', 'paper', 'practice']).toContain(l.kind);
        expect(l.label.length).toBeGreaterThan(3);
      }
    }
  });

  it('only links to labs that exist and have a README at their lab root', () => {
    for (const d of days) {
      for (const l of d.labs ?? []) {
        expect(existsSync(l.path), `day ${d.day}: ${l.path}`).toBe(true);
        const root = l.path.split('/').slice(0, 2).join('/');
        const hasReadme = existsSync(`${l.path}/README.md`) || existsSync(`${root}/README.md`);
        expect(hasReadme, `day ${d.day}: README for ${l.path}`).toBe(true);
      }
    }
  });

  it('keeps daily study time realistic (1.5h - 5h)', () => {
    for (const d of days) {
      const m = d.tasks.reduce((a, t) => a + t.minutes, 0);
      expect(m, `day ${d.day}`).toBeGreaterThanOrEqual(90);
      expect(m, `day ${d.day}`).toBeLessThanOrEqual(300);
    }
  });
});

describe('parseDay', () => {
  it('rejects files without front-matter', () => {
    expect(() => parseDay('# nope')).toThrow();
  });
});

describe('stats', () => {
  it('computes the current plan day', () => {
    expect(currentDayNumber('2026-01-01', '2026-01-01')).toBe(1);
    expect(currentDayNumber('2026-01-01', '2026-01-10')).toBe(10);
    expect(currentDayNumber('2026-01-05', '2026-01-01')).toBe(-3);
    expect(currentDayNumber(undefined)).toBeNull();
  });
  it('adds days across month boundaries', () => {
    expect(addDays('2026-01-30', 3)).toBe('2026-02-02');
  });
  it('counts a streak ending today or yesterday', () => {
    const at = (iso: string) => new Date(`${iso}T12:00:00`).toISOString();
    const s = { tasks: { a: at('2026-03-09'), b: at('2026-03-10'), c: at('2026-03-11') }, attempts: [], theme: 'system' as const };
    expect(streak(s, '2026-03-11')).toBe(3);
    expect(streak(s, '2026-03-12')).toBe(3);
    expect(streak(s, '2026-03-14')).toBe(0);
  });
});
