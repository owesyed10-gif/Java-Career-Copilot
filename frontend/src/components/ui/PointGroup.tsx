import { Check, Sparkles } from 'lucide-react';

export function PointGroup({
  title,
  items,
  tone,
}: {
  title: string;
  items: string[];
  tone: 'good' | 'warn' | 'bad';
}) {
  const Icon = tone === 'good' ? Check : Sparkles;
  return (
    <div className="point-group">
      <h3>{title}</h3>
      <div>
        {items.map((item) => (
          <span className={`point ${tone}`} key={item}>
            <Icon size={14} />
            {item}
          </span>
        ))}
      </div>
    </div>
  );
}
