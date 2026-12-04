import { useEffect, useState } from 'react';

/** Returns `value`, but only after it has stopped changing for `ms` milliseconds. */
export function useDebounced<T>(value: T, ms = 300): T {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const t = setTimeout(() => setDebounced(value), ms);
    return () => clearTimeout(t);   // cleanup: a newer keystroke cancels the previous timer
  }, [value, ms]);
  return debounced;
}
