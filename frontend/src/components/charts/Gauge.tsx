/**
 * Medidor semicircular (SVG puro, sem dependências) — usado para execução do orçamento.
 * Cores via classes Tailwind (stroke-*), que resolvem as variáveis do tema.
 */
export function Gauge({ valor, rotulo }: { valor: number; rotulo: string }) {
  const pct = Math.max(0, Math.min(100, Number.isFinite(valor) ? valor : 0));
  const raio = 70;
  const comprimento = Math.PI * raio;
  const cor = valor > 100 ? "stroke-rose-500" : valor >= 80 ? "stroke-amber-500" : "stroke-brand-600";
  return (
    <svg viewBox="0 0 180 100" className="h-auto w-full max-w-[220px]" role="img" aria-label={`${rotulo}: ${valor.toFixed(1)}%`}>
      <path d="M 20 90 A 70 70 0 0 1 160 90" fill="none" strokeWidth={14} strokeLinecap="round" className="stroke-slate-100" />
      <path
        d="M 20 90 A 70 70 0 0 1 160 90"
        fill="none"
        strokeWidth={14}
        strokeLinecap="round"
        className={`${cor} transition-[stroke-dashoffset] duration-700`}
        strokeDasharray={comprimento}
        strokeDashoffset={comprimento * (1 - pct / 100)}
      />
    </svg>
  );
}
