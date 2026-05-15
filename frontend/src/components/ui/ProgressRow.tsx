export function ProgressRow({ label, value }: { label: string; value: number }) {
  return (
    <div className="progress-row">
      <div>
        <span>{label}</span>
        <strong>{value}/100</strong>
      </div>
      <meter min={0} max={100} value={value} />
    </div>
  );
}
