"use client";

import { Pencil, Trash2, UserPlus, Users } from "lucide-react";
import { useState } from "react";
import { Badge, EmptyState, ErrorBanner, Skeleton } from "@/components/ui";
import { invalidar, mensagemDeErro, useApiQuery } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import { useAuth } from "@/providers/AuthProvider";
import type { Usuario } from "@/types/api";
import { UsuarioFormModal } from "./UsuarioFormModal";

export function Usuarios() {
  const { usuario: eu } = useAuth();
  const { data, error, loading, recarregar } = useApiQuery("usuarios:lista", () => api.usuarios.listar(), {
    mensagemErro: "Não foi possível carregar os usuários.",
  });
  const [modalAberto, setModalAberto] = useState(false);
  const [editando, setEditando] = useState<Usuario | null>(null);
  const [erro, setErro] = useState<string | null>(null);

  async function excluir(u: Usuario) {
    if (!window.confirm(`Excluir o usuário ${u.nome}? O histórico de conversas dele com o assistente também será apagado.`)) return;
    setErro(null);
    try {
      await api.usuarios.excluir(u.id);
      invalidar("usuarios");
    } catch (err) {
      setErro(mensagemDeErro(err, "Não foi possível excluir o usuário."));
    }
  }

  return (
    <section className="card overflow-hidden">
      <div className="card-header">
        <div>
          <h2 className="card-title">Usuários da empresa</h2>
          <p className="text-xs text-slate-500">Administradores gerenciam usuários e aparência; usuários operam o dia a dia.</p>
        </div>
        <button
          type="button"
          onClick={() => {
            setEditando(null);
            setModalAberto(true);
          }}
          className="btn-primary btn-sm"
        >
          <UserPlus className="h-4 w-4" aria-hidden /> Novo usuário
        </button>
      </div>
      {(error || erro) && (
        <div className="p-5 pb-0">
          <ErrorBanner message={(erro ?? error)!} onRetry={erro ? undefined : recarregar} />
        </div>
      )}
      {!data ? (
        loading && <Skeleton className="m-5 h-40" />
      ) : data.length === 0 ? (
        <EmptyState icon={Users} title="Nenhum usuário" />
      ) : (
        <ul className="divide-y divide-slate-100">
          {data.map((u) => (
            <li key={u.id} className="flex flex-wrap items-center gap-4 px-5 py-4">
              <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-slate-200 text-sm font-bold text-slate-700">
                {u.nome.slice(0, 1).toUpperCase()}
              </div>
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2">
                  <p className="truncate font-semibold text-slate-900">{u.nome}</p>
                  {u.id === eu?.id && <Badge tom="info">Você</Badge>}
                  <Badge tom={u.perfil === "ADMIN" ? "marca" : "neutro"}>{u.perfil === "ADMIN" ? "Administrador" : "Usuário"}</Badge>
                  {!u.ativo && <Badge tom="perigo">Inativo</Badge>}
                </div>
                <p className="truncate text-sm text-slate-500">
                  {u.email}
                  {u.ultimoLoginEm && (
                    <span className="hidden sm:inline"> · último acesso {new Date(u.ultimoLoginEm).toLocaleString("pt-BR")}</span>
                  )}
                </p>
              </div>
              <div className="flex gap-1.5">
                <button
                  type="button"
                  onClick={() => {
                    setEditando(u);
                    setModalAberto(true);
                  }}
                  className="icon-btn"
                  aria-label={`Editar ${u.nome}`}
                >
                  <Pencil className="h-4 w-4" />
                </button>
                {u.id !== eu?.id && (
                  <button type="button" onClick={() => excluir(u)} className="icon-btn-danger" aria-label={`Excluir ${u.nome}`}>
                    <Trash2 className="h-4 w-4" />
                  </button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
      <UsuarioFormModal open={modalAberto} usuario={editando} onClose={() => setModalAberto(false)} />
    </section>
  );
}
