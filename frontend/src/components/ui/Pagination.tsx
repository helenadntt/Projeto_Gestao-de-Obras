import { ChevronLeft, ChevronRight } from "lucide-react";
import type { PageMeta } from "@/types/api";

export function Pagination({ page, onPageChange }: { page: PageMeta; onPageChange: (nextPage: number) => void }) {
  if (page.totalPages <= 1) return null;
  return (
    <nav
      aria-label="Paginação"
      className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-200/80 px-5 py-3 text-sm text-slate-600"
    >
      <span>
        Página <strong className="text-slate-900">{page.number + 1}</strong> de{" "}
        <strong className="text-slate-900">{page.totalPages}</strong>
        <span className="hidden sm:inline"> · {page.totalElements} registros</span>
      </span>
      <div className="flex items-center gap-2">
        <button type="button" disabled={page.number === 0} onClick={() => onPageChange(page.number - 1)} className="btn-secondary btn-sm">
          <ChevronLeft className="h-4 w-4" aria-hidden />
          Anterior
        </button>
        <button
          type="button"
          disabled={page.number + 1 >= page.totalPages}
          onClick={() => onPageChange(page.number + 1)}
          className="btn-secondary btn-sm"
        >
          Próxima
          <ChevronRight className="h-4 w-4" aria-hidden />
        </button>
      </div>
    </nav>
  );
}
