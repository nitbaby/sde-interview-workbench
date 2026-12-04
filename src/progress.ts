import { useSyncExternalStore } from 'react';

export interface QuizAttempt {
  ts: string;
  scope: string; // track id or 'all'
  total: number;
  correct: number;
  missed: string[]; // question ids
  byTrack: Record<string, { c: number; t: number }>;
}

export interface State {
  startDate?: string; // YYYY-MM-DD (local)
  tasks: Record<string, string>; // task id -> ISO completion time
  attempts: QuizAttempt[];
  theme: 'system' | 'light' | 'dark';
}

const KEY = 'sdeWorkbench.v1';
const empty: State = { tasks: {}, attempts: [], theme: 'system' };

function load(): State {
  try {
    const raw = localStorage.getItem(KEY);
    return raw ? { ...empty, ...JSON.parse(raw) } : empty;
  } catch {
    return empty;
  }
}

let state: State = typeof localStorage === 'undefined' ? empty : load();
const listeners = new Set<() => void>();

function set(next: State) {
  state = next;
  try {
    localStorage.setItem(KEY, JSON.stringify(state));
  } catch {
    /* storage unavailable (private mode) - keep in memory */
  }
  listeners.forEach((l) => l());
}

export const getState = () => state;
export const useProgress = () =>
  useSyncExternalStore(
    (cb) => {
      listeners.add(cb);
      return () => listeners.delete(cb);
    },
    () => state,
  );

export const toggleTask = (id: string) => {
  const tasks = { ...state.tasks };
  if (tasks[id]) delete tasks[id];
  else tasks[id] = new Date().toISOString();
  set({ ...state, tasks });
};
export const setTasks = (ids: string[], done: boolean) => {
  const tasks = { ...state.tasks };
  for (const id of ids) {
    if (done) tasks[id] ??= new Date().toISOString();
    else delete tasks[id];
  }
  set({ ...state, tasks });
};
export const setStartDate = (startDate?: string) => set({ ...state, startDate });
export const setTheme = (theme: State['theme']) => set({ ...state, theme });
export const recordAttempt = (a: QuizAttempt) => set({ ...state, attempts: [...state.attempts, a] });
export const resetAll = () => set({ ...empty });
export const exportJson = () => JSON.stringify(state, null, 2);
export function importJson(text: string) {
  const parsed = JSON.parse(text);
  if (typeof parsed !== 'object' || !parsed.tasks) throw new Error('Not a workbench export');
  set({ ...empty, ...parsed });
}
