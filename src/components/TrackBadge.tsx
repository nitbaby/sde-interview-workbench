import { trackById } from '../content';

export default function TrackBadge({ id }: { id: string }) {
  const t = trackById(id);
  return (
    <span className="badge" style={{ ['--c' as string]: t.color }}>
      {t.icon} {t.name}
    </span>
  );
}
