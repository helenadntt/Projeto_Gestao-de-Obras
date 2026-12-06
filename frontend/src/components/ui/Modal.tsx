"use client";

import { X } from "lucide-react";
import { useEffect, useId, useRef, type ReactNode } from "react";

const FOCAVEIS =
  'a[href], button:not([disabled]), textarea:not([disabled]), input:not([disabled]):not([type="hidden"]), select:not([disabled]), [tabindex]:not([tabindex="-1"])';

/** Diálogo acessível: Esc fecha, foco preso no conteúdo, rolagem do fundo bloqueada e foco restaurado. */
export function Modal({
  open,
  title,
  description,
  onClose,
  children,
  maxWidth = "max-w-2xl",
}: {
  open: boolean;
  title: string;
  description?: string;
  onClose: () => void;
  children: ReactNode;
  maxWidth?: string;
}) {
  const painelRef = useRef<HTMLDivElement>(null);
  const tituloId = useId();
  const onCloseRef = useRef(onClose);
  onCloseRef.current = onClose;

  useEffect(() => {
    if (!open) return;
    const anterior = document.activeElement as HTMLElement | null;
    const overflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    const painel = painelRef.current;
    (painel?.querySelector<HTMLElement>("[data-autofocus]") ?? painel?.querySelector<HTMLElement>(FOCAVEIS))?.focus();

    function onKey(e: KeyboardEvent) {
      if (e.key === "Escape") {
        e.stopPropagation();
        onCloseRef.current();
      } else if (e.key === "Tab" && painel) {
        const itens = Array.from(painel.querySelectorAll<HTMLElement>(FOCAVEIS)).filter((el) => el.offsetParent !== null);
        if (itens.length === 0) return;
        const [primeiro, ultimo] = [itens[0], itens[itens.length - 1]];
        if (e.shiftKey && document.activeElement === primeiro) {
          e.preventDefault();
          ultimo.focus();
        } else if (!e.shiftKey && document.activeElement === ultimo) {
          e.preventDefault();
          primeiro.focus();
        }
      }
    }
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("keydown", onKey);
      document.body.style.overflow = overflow;
      anterior?.focus?.();
    };
  }, [open]);

  if (!open) return null;

  return (
    <div className="fixed inset-0 z-[60] flex items-end justify-center bg-slate-950/50 backdrop-blur-sm sm:items-center sm:p-4">
      <button type="button" aria-label="Fechar" tabIndex={-1} className="absolute inset-0 cursor-default" onClick={onClose} />
      <div
        ref={painelRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={tituloId}
        className={`relative max-h-[92dvh] w-full ${maxWidth} animate-fade-up overflow-y-auto rounded-t-3xl border border-slate-200 bg-surface shadow-float sm:rounded-3xl`}
      >
        <div className="sticky top-0 z-10 flex items-start justify-between gap-4 border-b border-slate-200/80 bg-surface/95 px-6 py-4 backdrop-blur">
          <div>
            <h2 id={tituloId} className="text-lg font-semibold tracking-tight text-slate-900">
              {title}
            </h2>
            {description && <p className="mt-0.5 text-sm text-slate-500">{description}</p>}
          </div>
          <button type="button" onClick={onClose} className="icon-btn border-transparent" aria-label="Fechar">
            <X className="h-5 w-5" />
          </button>
        </div>
        <div className="p-6 pb-safe">{children}</div>
      </div>
    </div>
  );
}
