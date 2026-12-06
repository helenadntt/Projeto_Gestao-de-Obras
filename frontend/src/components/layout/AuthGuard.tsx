"use client";

import { HardHat } from "lucide-react";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, type ReactNode } from "react";
import { useAuth } from "@/providers/AuthProvider";

/**
 * Proteção de navegação no cliente. A segurança real está na API (todas as rotas exigem JWT);
 * aqui só evitamos renderizar telas vazias para quem não está logado.
 */
export function AuthGuard({ children }: { children: ReactNode }) {
  const { status } = useAuth();
  const router = useRouter();
  const pathname = usePathname();

  useEffect(() => {
    if (status === "anonimo") {
      router.replace(pathname && pathname !== "/" ? `/login?next=${encodeURIComponent(pathname)}` : "/login");
    }
  }, [status, router, pathname]);

  if (status !== "autenticado") {
    return (
      <div className="flex min-h-dvh items-center justify-center" aria-busy="true" aria-live="polite">
        <div className="flex flex-col items-center gap-3 text-slate-500">
          <div className="flex h-12 w-12 animate-pulse items-center justify-center rounded-2xl bg-brand-600 text-brand-fg">
            <HardHat className="h-6 w-6" aria-hidden />
          </div>
          <span className="text-sm">Carregando…</span>
        </div>
      </div>
    );
  }
  return <>{children}</>;
}
