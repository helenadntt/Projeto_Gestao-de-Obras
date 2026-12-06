export function ProgressBar({
  value,
  danger = false,
  label,
  className = "",
}: {
  value: number;
  danger?: boolean;
  /** Rótulo acessível (lido por leitores de tela). */
  label?: string;
  className?: string;
}) {
  const clamped = Math.max(0, Math.min(100, Number.isFinite(value) ? value : 0));
  const cor = danger ? "bg-rose-500" : clamped >= 100 ? "bg-emerald-500" : "bg-brand-600";
  return (
    <div
      role="progressbar"
      aria-valuenow={Math.round(clamped)}
      aria-valuemin={0}
      aria-valuemax={100}
      aria-label={label}
      className={`h-2 w-full overflow-hidden rounded-full bg-slate-100 ${className}`}
    >
      <div className={`h-full rounded-full transition-[width] duration-500 ${cor}`} style={{ width: `${clamped}%` }} />
    </div>
  );
}
