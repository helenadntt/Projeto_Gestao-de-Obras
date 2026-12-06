"use client";

import { Loader2 } from "lucide-react";
import { useState, type ReactNode } from "react";
import { mensagemDeErro } from "@/hooks/useApiQuery";

/**
 * Botão para ações assíncronas (downloads autenticados, exportações): mostra carregamento,
 * impede clique duplo e expõe o erro ao chamador.
 */
export function AsyncButton({
  onClick,
  children,
  className = "btn-secondary btn-sm",
  title,
  onError,
}: {
  onClick: () => Promise<unknown>;
  children: ReactNode;
  className?: string;
  title?: string;
  onError?: (mensagem: string) => void;
}) {
  const [ocupado, setOcupado] = useState(false);
  return (
    <button
      type="button"
      title={title}
      disabled={ocupado}
      aria-busy={ocupado}
      className={className}
      onClick={async () => {
        setOcupado(true);
        try {
          await onClick();
        } catch (err) {
          onError?.(mensagemDeErro(err, "Não foi possível concluir a operação."));
        } finally {
          setOcupado(false);
        }
      }}
    >
      {ocupado && <Loader2 className="h-3.5 w-3.5 animate-spin" aria-hidden />}
      {children}
    </button>
  );
}
