export function PageTitle({ no, title }: { no: string; title: string }) {
  return (
    <div className="page-title">
      <span>{no}</span>
      <h1>{title}</h1>
    </div>
  );
}
