import {
  PolarAngleAxis,
  PolarGrid,
  Radar,
  RadarChart,
  ResponsiveContainer,
  Tooltip,
} from 'recharts';

export interface RadarVisualDataItem {
  subject: string;
  score: number;
  last: number;
}

export function RadarVisual({
  compact = false,
  data,
}: {
  compact?: boolean;
  data: RadarVisualDataItem[];
}) {
  return (
    <div className={compact ? 'radar compact' : 'radar'}>
      <ResponsiveContainer width="100%" height="100%">
        <RadarChart data={data}>
          <PolarGrid stroke="#d5ddf3" />
          <PolarAngleAxis
            dataKey="subject"
            tick={{ fill: '#54627a', fontSize: compact ? 10 : 12 }}
          />
          <Radar name="当前能力" dataKey="score" stroke="#2f5cff" fill="#2f5cff" fillOpacity={0.28} />
          <Radar name="历史均值" dataKey="last" stroke="#9d7cff" fill="#9d7cff" fillOpacity={0.16} />
          <Tooltip />
        </RadarChart>
      </ResponsiveContainer>
    </div>
  );
}
