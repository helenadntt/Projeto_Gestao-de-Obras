"use client";

import { useEffect, useState } from "react";
import { ErrorBanner, Modal } from "@/components/ui";
import { invalidar, mensagemDeErro } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import type { PerfilUsuario, Usuario } from "@/types/api";

export function UsuarioFormModal({ open, usuario, onClose }: { open: boolean; usuario: Usuario | null; onClose: () => void }) {
  const [nome, setNome] = useState("");
  const [email, setEmail] = useState("");
  const [senha, setSenha] = useState("");
  const [perfil, setPerfil] = useState<PerfilUsuario>("USUARIO");
  const [ativo, setAtivo] = useState(true);
  const [salvando, setSalvando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);
  const [errosCampo, setErrosCampo] = useState<Record<string, string>>({});

  useEffect(() => {
    if (!open) return;
    setNome(usuario?.nome ?? "");
    setEmail(usuario?.email ?? "");
    setSenha("");
    setPerfil(usuario?.perfil ?? "USUARIO");
    setAtivo(usuario?.ativo ?? true);
    setErro(null);
    setErrosCampo({});
  }, [open, usuario]);

  async function salvar(e: React.FormEvent) {
    e.preventDefault();
    setSalvando(true);
    setErro(null);
    setErrosCampo({});
    try {
      if (usuario) {
        await api.usuarios.atualizar(usuario.id, { nome: nome.trim(), perfil, ativo, novaSenha: senha || undefined });
      } else {
        await api.usuarios.criar({ nome: nome.trim(), email: email.trim(), senha, perfil });
      }
      invalidar("usuarios");
      onClose();
    } catch (err) {
      setErro(mensagemDeErro(err, "Não foi possível salvar o usuário."));
      if (err && typeof err === "object" && "fieldErrors" in err) setErrosCampo((err as { fieldErrors: Record<string, string> }).fieldErrors);
    } finally {
      setSalvando(false);
    }
  }

  return (
    <Modal open={open} title={usuario ? "Editar usuário" : "Novo usuário"} onClose={onClose} maxWidth="max-w-lg">
      <form onSubmit={salvar} className="space-y-4">
        {erro && <ErrorBanner message={erro} />}
        <div>
          <label htmlFor="u-nome" className="label-field">
            Nome *
          </label>
          <input id="u-nome" required maxLength={120} value={nome} onChange={(e) => setNome(e.target.value)} className="input-field" data-autofocus />
          {errosCampo.nome && <p className="mt-1 text-xs text-rose-600">{errosCampo.nome}</p>}
        </div>
        <div>
          <label htmlFor="u-email" className="label-field">
            E-mail *
          </label>
          <input
            id="u-email"
            type="email"
            required
            disabled={!!usuario}
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            className="input-field disabled:opacity-60"
          />
          {errosCampo.email && <p className="mt-1 text-xs text-rose-600">{errosCampo.email}</p>}
        </div>
        <div>
          <label htmlFor="u-senha" className="label-field">
            {usuario ? "Redefinir senha (opcional)" : "Senha inicial *"}
          </label>
          <input
            id="u-senha"
            type="password"
            autoComplete="new-password"
            required={!usuario}
            minLength={8}
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
            className="input-field"
            placeholder={usuario ? "Deixe em branco para manter" : "Mínimo de 8 caracteres"}
          />
          {errosCampo.senha && <p className="mt-1 text-xs text-rose-600">{errosCampo.senha}</p>}
        </div>
        <fieldset>
          <legend className="label-field">Perfil</legend>
          <div className="grid grid-cols-2 gap-2">
            {(
              [
                ["USUARIO", "Usuário", "Obras, financeiro, documentos e assistente"],
                ["ADMIN", "Administrador", "Tudo, incluindo usuários e aparência"],
              ] as const
            ).map(([valor, rotulo, desc]) => (
              <label
                key={valor}
                className={`cursor-pointer rounded-2xl border p-3 text-sm transition ${
                  perfil === valor ? "border-brand-600 bg-brand-50" : "border-slate-200 hover:bg-slate-50"
                }`}
              >
                <input type="radio" name="perfil" value={valor} checked={perfil === valor} onChange={() => setPerfil(valor)} className="sr-only" />
                <span className="block font-semibold text-slate-900">{rotulo}</span>
                <span className="block text-xs text-slate-500">{desc}</span>
              </label>
            ))}
          </div>
        </fieldset>
        {usuario && (
          <label className="flex cursor-pointer items-center justify-between rounded-xl border border-slate-200 px-4 py-3 text-sm">
            <span>
              <span className="block font-medium text-slate-900">Acesso ativo</span>
              <span className="text-xs text-slate-500">Desativar encerra as sessões do usuário imediatamente</span>
            </span>
            <input type="checkbox" checked={ativo} onChange={(e) => setAtivo(e.target.checked)} className="h-5 w-5 accent-brand-600" />
          </label>
        )}
        <div className="flex justify-end gap-3 border-t border-slate-200/80 pt-4">
          <button type="button" onClick={onClose} className="btn-secondary">
            Cancelar
          </button>
          <button type="submit" disabled={salvando} className="btn-primary">
            {salvando ? "Salvando…" : usuario ? "Salvar" : "Criar usuário"}
          </button>
        </div>
      </form>
    </Modal>
  );
}
