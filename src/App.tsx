import { useEffect } from 'react';
import { NavLink, Route, Routes } from 'react-router-dom';
import { meta } from './content';
import { useProgress } from './progress';
import Dashboard from './pages/Dashboard';
import Plan from './pages/Plan';
import Day from './pages/Day';
import Quiz from './pages/Quiz';
import Settings from './pages/Settings';

export default function App() {
  const { theme } = useProgress();
  useEffect(() => {
    const r = document.documentElement;
    if (theme === 'system') r.removeAttribute('data-theme');
    else r.setAttribute('data-theme', theme);
  }, [theme]);

  return (
    <div className="shell">
      <header className="top">
        <NavLink to="/" className="brand">🛫 {meta.title}</NavLink>
        <nav>
          <NavLink to="/" end>Dashboard</NavLink>
          <NavLink to="/plan">Plan</NavLink>
          <NavLink to="/quiz">Quiz</NavLink>
          <NavLink to="/settings">Settings</NavLink>
        </nav>
      </header>
      <main>
        <Routes>
          <Route path="/" element={<Dashboard />} />
          <Route path="/plan" element={<Plan />} />
          <Route path="/day/:n" element={<Day />} />
          <Route path="/quiz" element={<Quiz />} />
          <Route path="/settings" element={<Settings />} />
          <Route path="*" element={<p>Page not found.</p>} />
        </Routes>
      </main>
      <footer>Progress is stored only in this browser. Export it from Settings to back it up.</footer>
    </div>
  );
}
