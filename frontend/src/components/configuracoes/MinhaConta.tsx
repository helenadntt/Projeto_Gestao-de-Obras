"use client";

import { CheckCircle2, KeyRound } from "lucide-react";
import { useState } from "react";
import { ErrorBanner } from "@/components/ui";
import { mensagemDeErro } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import { useAuth } from "@/providers/AuthProvider";

export function MinhaConta() {
  const { usuario, renovarSessao } = useAuth();
  const [atual, setAtual] = useState("");
  const [nova, setNova] = useState("");
  const [confirmacao, setConfirmacao] = useState("");
  const [salvando, setSalvando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);
  const [ok, setOk] = useState(false);

  const divergente = confirmacao.length > 0 && nova !== confirmacao;

  async function salvar(e: React.FormEvent) {
    e.preventDefault();
    if (nova !== confirmacao) return;
    setSalvando(true);
    setErro(null);
    setOk(false);
    try {
      renovarSessao(await api.auth.alterarSenha(atual, nova));
      setAtual("");
      setNova("");
      setConfirmacao("");
      setOk(true);
    } catch (err) {
      setErro(mensagemDeErro(err, "Não foi possível alterar a senha."));
    } finally {
      setSalvando(false);
    }
  }

  return (
    <div className="grid gap-6 lg:grid-cols-5">
      <section className="card p-5 lg:col-span-2">
        <h2 className="card-title">Seus dados</h2>
        <dl className="mt-4 space-y-3 text-sm">
          <div>
            <dt className="text-xs text-slate-500">Nome</dt>
            <dd className="font-medium text-slate-900">{usuario?.nome}</dd>
          </div>
          <div>
            <dt className="text-xs text-slate-500">E-mail</dt>
            <dd className="font-medium text-slate-900">{usuario?.email}</dd>
          </div>
          <div>
            <dt className="text-xs text-slate-500">Perfil</dt>
            <dd className="font-medium text-slate-900">{usuario?.perfil === "ADMIN" ? "Administrador" : "Usuário"}</dd>
          </div>
        </dl>
        <p className="mt-4 text-xs text-slate-500">Para alterar nome ou e-mail, fale com um administrador.</p>
      </section>

      <form onSubmit={salvar} className="card space-y-4 p-5 lg:col-span-3">
        <div className="flex items-center gap-2">
          <KeyRound className="h-5 w-5 text-brand-700" aria-hidden />
          <h2 className="card-title">Alterar senha</h2>
        </div>
        <p className="text-sm text-slate-500">Ao trocar a senha, as outras sessões abertas são encerradas.</p>
        {erro && <ErrorBanner message={erro} />}
        {ok && (
          <p role="status" className="flex items-center gap-2 rounded-xl bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
            <CheckCircle2 className="h-4 w-4" aria-hidden /> Senha alterada com sucesso.
          </p>
        )}
        <div>
          <label htmlFor="senha-atual" className="label-field">
            Senha atual
          </label>
          <input id="senha-atual" type="password" autoComplete="current-password" required value={atual} onChange={(e) => setAtual(e.target.value)} className="input-field" />
        </div>
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="senha-nova" className="label-field">
              Nova senha
            </label>
            <input
              id="senha-nova"
              type="password"
              autoComplete="new-password"
              required
              minLength={8}
              value={nova}
              onChange={(e) => setNova(e.target.value)}
              className="input-field"
              aria-describedby="senha-regra"
            />
            <p id="senha-regra" className="mt-1 text-xs text-slate-500">
              Mínimo de 8 caracteres.
            </p>
          </div>
          <div>
            <label htmlFor="senha-conf" className="label-field">
              Confirmar nova senha
            </label>
            <input
              id="senha-conf"
              type="password"
              autoComplete="new-password"
              required
              value={confirmacao}
              onChange={(e) => setConfirmacao(e.target.value)}
              className="input-field"
              aria-invalid={divergente}
            />
            {divergente && <p className="mt-1 text-xs text-rose-600">As senhas não conferem.</p>}
          </div>
        </div>
        <div className="flex justify-end">
          <button type="submit" disabled={salvando || nova.length < 8 || divergente || !atual} className="btn-primary">
            {salvando ? "Salvando…" : "Alterar senha"}
          </button>
        </div>
      </form>
    </div>
  );
}
