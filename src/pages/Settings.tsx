import { useRef, useState } from 'react';
import { exportJson, importJson, resetAll, setStartDate, setTheme, useProgress } from '../progress';

export default function Settings() {
  const s = useProgress();
  const file = useRef<HTMLInputElement>(null);
  const [msg, setMsg] = useState('');

  const download = () => {
    const url = URL.createObjectURL(new Blob([exportJson()], { type: 'application/json' }));
    const a = Object.assign(document.createElement('a'), { href: url, download: 'sde-workbench-progress.json' });
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <>
      <h1>Settings</h1>
      <section className="card">
        <label className="field">Plan start date
          <input type="date" value={s.startDate ?? ''} onChange={(e) => setStartDate(e.target.value || undefined)} />
        </label>
        <p className="muted">Used to show "today's" day and dates on each card. Clear it to follow the plan at your own pace.</p>
        <label className="field">Theme
          <select value={s.theme} onChange={(e) => setTheme(e.target.value as typeof s.theme)}>
            <option value="system">System</option><option value="light">Light</option><option value="dark">Dark</option>
          </select>
        </label>
      </section>
      <section className="card">
        <h2>Your data</h2>
        <p className="muted">Everything lives in this browser's localStorage. Nothing is sent anywhere. Export to back up or move to another device.</p>
        <div className="row">
          <button onClick={download}>Export progress</button>
          <button onClick={() => file.current?.click()}>Import progress</button>
          <input ref={file} type="file" accept="application/json" hidden onChange={async (e) => {
            const f = e.target.files?.[0];
            if (!f) return;
            try { importJson(await f.text()); setMsg('Imported.'); } catch (err) { setMsg(`Import failed: ${(err as Error).message}`); }
            e.target.value = '';
          }} />
          <button className="danger" onClick={() => { if (confirm('Erase all progress and quiz history?')) { resetAll(); setMsg('Progress reset.'); } }}>Reset everything</button>
        </div>
        {msg && <p>{msg}</p>}
      </section>
    </>
  );
}
