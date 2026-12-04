export interface Track {
  id: string;
  name: string;
  color: string;
  icon: string;
}

export type TaskType = 'learn' | 'hands-on' | 'practice' | 'review' | 'mock';

export interface TaskDef {
  id: string; // derived: d{day}t{index}
  title: string;
  track: string;
  type: TaskType;
  minutes: number;
  links?: { label: string; url: string }[];
}

export type LinkKind = 'docs' | 'book' | 'article' | 'video' | 'course' | 'tool' | 'paper' | 'practice';

export interface DeeperLink {
  label: string;
  url: string;
  kind: LinkKind;
}

/** A runnable lab in this repo, path relative to the repo root (e.g. labs/java/day01-vanishing-key). */
export interface LabRef {
  label: string;
  path: string;
}

export interface DayDef {
  day: number;
  week: number;
  title: string;
  summary: string;
  quiz?: string; // track id whose quiz is suggested as the day's checkpoint
  deeper: DeeperLink[]; // curated further reading
  labs?: LabRef[]; // runnable labs under labs/
  tasks: TaskDef[];
  body: string; // markdown
}

export interface Question {
  id: string;
  q: string;
  options: string[];
  answer: number;
  explanation: string;
}

export interface WeekDef {
  week: number;
  title: string;
  goal: string;
}

export interface Meta {
  title: string;
  tagline: string;
  totalDays: number;
  /** Optional. If set (e.g. https://github.com/you/repo), lab paths in the UI become links. */
  repoUrl?: string;
  repoBranch?: string;
  weeks: WeekDef[];
}
