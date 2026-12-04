import type { DayDef, Meta, Question, TaskDef, Track } from './types';
import tracksJson from '../content/tracks.json';
import metaJson from '../content/meta.json';

export const tracks = tracksJson as Track[];
export const meta = metaJson as Meta;

/** Parse a day file: JSON front-matter between `---` fences, then a markdown body. */
export function parseDay(raw: string): DayDef {
  const m = raw.replace(/\r\n/g, '\n').match(/^---\n([\s\S]*?)\n---\n?([\s\S]*)$/);
  if (!m) throw new Error('Day file is missing its --- front-matter block');
  const fm = JSON.parse(m[1]);
  const tasks: TaskDef[] = (fm.tasks ?? []).map((t: Omit<TaskDef, 'id'>, i: number) => ({
    ...t,
    id: `d${fm.day}t${i + 1}`,
  }));
  return { deeper: [], ...fm, tasks, body: m[2].trim() };
}

const dayFiles = import.meta.glob('../content/days/*.md', {
  query: '?raw',
  import: 'default',
  eager: true,
}) as Record<string, string>;

const quizFiles = import.meta.glob('../content/quizzes/*.json', {
  import: 'default',
  eager: true,
}) as Record<string, Question[]>;

export const days: DayDef[] = Object.values(dayFiles)
  .map(parseDay)
  .sort((a, b) => a.day - b.day);

/** quizzes keyed by track id (file name without extension) */
export const quizzes: Record<string, Question[]> = Object.fromEntries(
  Object.entries(quizFiles).map(([path, qs]) => [path.split('/').pop()!.replace('.json', ''), qs]),
);

export const trackById = (id: string): Track =>
  tracks.find((t) => t.id === id) ?? { id, name: id, color: '#888', icon: '•' };

export const dayByNumber = (n: number) => days.find((d) => d.day === n);
