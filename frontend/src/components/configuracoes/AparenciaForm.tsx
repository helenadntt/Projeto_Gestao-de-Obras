"use client";

import { Check, HardHat, ImageUp, Monitor, Moon, Sun, Trash2 } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { ErrorBanner } from "@/components/ui";
import { mensagemDeErro } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import { corTextoSobre, hexValido, PALETAS_SUGERIDAS } from "@/lib/theme/palette";
import { useTheme } from "@/providers/ThemeProvider";
import type { TemaPadrao } from "@/types/api";

const TEMAS: { valor: TemaPadrao; rotulo: string; icon: typeof Sun }[] = [
  { valor: "CLARO", rotulo: "Claro", icon: Sun },
  { valor: "ESCURO", rotulo: "Escuro", icon: Moon },
  { valor: "SISTEMA", rotulo: "Do sistema", icon: Monitor },
];

export function AparenciaForm() {
  const { aparencia, aplicarAparencia, logoUrl } = useTheme();
  const [nome, setNome] = useState(aparencia.nomeEmpresa);
  const [cor, setCor] = useState(aparencia.corPrimaria);
  const [tema, setTema] = useState<TemaPadrao>(aparencia.temaPadrao);
  const [salvando, setSalvando] = useState(false);
  const [enviandoLogo, setEnviandoLogo] = useState(false);
  const [erro, setErro] = useState<string | null>(null);
  const [salvo, setSalvo] = useState(false);
  const original = useRef(aparencia);
  const inputLogo = useRef<HTMLInputElement>(null);

  // Pré-visualização ao vivo da cor em todo o app; desfeita se sair sem salvar.
  useEffect(() => {
    if (hexValido(cor)) aplicarAparencia({ ...original.current, ...aparenciaAtual(), corPrimaria: cor });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cor]);
  useEffect(() => () => aplicarAparencia(original.current), [aplicarAparencia]);

  function aparenciaAtual() {
    return { nomeEmpresa: nome, temaPadrao: tema, possuiLogo: aparencia.possuiLogo, logoVersao: aparencia.logoVersao };
  }

  const alterado =
    nome.trim() !== original.current.nomeEmpresa ||
    cor.toUpperCase() !== original.current.corPrimaria.toUpperCase() ||
    tema !== original.current.temaPadrao;

  async function salvar(e: React.FormEvent) {
    e.preventDefault();
    setSalvando(true);
    setErro(null);
    setSalvo(false);
    try {
      const nova = await api.aparencia.atualizar({ nomeEmpresa: nome.trim(), corPrimaria: cor.toUpperCase(), temaPadrao: tema });
      original.current = nova;
      aplicarAparencia(nova);
      setSalvo(true);
    } catch (err) {
      setErro(mensagemDeErro(err, "Não foi possível salvar a aparência."));
    } finally {
      setSalvando(false);
    }
  }

  async function enviarLogo(arquivo: File | undefined) {
    if (!arquivo) return;
    setEnviandoLogo(true);
    setErro(null);
    try {
      const nova = await api.aparencia.enviarLogo(arquivo);
      original.current = { ...original.current, possuiLogo: nova.possuiLogo, logoVersao: nova.logoVersao };
      aplicarAparencia({ ...nova, corPrimaria: cor, nomeEmpresa: nome, temaPadrao: tema });
    } catch (err) {
      setErro(mensagemDeErro(err, "Não foi possível enviar o logo."));
    } finally {
      setEnviandoLogo(false);
      if (inputLogo.current) inputLogo.current.value = "";
    }
  }

  async function removerLogo() {
    setErro(null);
    try {
      const nova = await api.aparencia.removerLogo();
      original.current = { ...original.current, possuiLogo: false, logoVersao: nova.logoVersao };
      aplicarAparencia({ ...nova, corPrimaria: cor, nomeEmpresa: nome, temaPadrao: tema });
    } catch (err) {
      setErro(mensagemDeErro(err, "Não foi possível remover o logo."));
    }
  }

  const fg = hexValido(cor) ? `rgb(${corTextoSobre(cor).replace(/ /g, ",")})` : "#fff";

  return (
    <form onSubmit={salvar} className="grid gap-6 lg:grid-cols-5">
      <div className="space-y-6 lg:col-span-3">
        {erro && <ErrorBanner message={erro} />}
        {salvo && !alterado && (
          <p role="status" className="rounded-xl bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
            Aparência salva. Todos os usuários verão a nova identidade.
          </p>
        )}

        <section className="card space-y-4 p-5">
          <h2 className="card-title">Identidade</h2>
          <div>
            <label htmlFor="ap-nome" className="label-field">
              Nome da empresa
            </label>
            <input id="ap-nome" required maxLength={120} value={nome} onChange={(e) => setNome(e.target.value)} className="input-field" />
          </div>
          <div>
            <span className="label-field">Logo</span>
            <div className="flex flex-wrap items-center gap-3">
              <div className="flex h-14 w-14 items-center justify-center overflow-hidden rounded-2xl border border-slate-200 bg-white">
                {logoUrl ? (
                  // eslint-disable-next-line @next/next/no-img-element
                  <img src={logoUrl} alt="Logo atual" className="h-full w-full object-contain p-1" />
                ) : (
                  <HardHat className="h-6 w-6 text-slate-400" aria-hidden />
                )}
              </div>
              <label className={`btn-secondary btn-sm cursor-pointer ${enviandoLogo ? "pointer-events-none opacity-60" : ""}`}>
                <ImageUp className="h-4 w-4" aria-hidden />
                {enviandoLogo ? "Enviando…" : logoUrl ? "Trocar logo" : "Enviar logo"}
                <input
                  ref={inputLogo}
                  type="file"
                  accept="image/png,image/jpeg,image/webp"
                  className="sr-only"
                  onChange={(e) => enviarLogo(e.target.files?.[0])}
                />
              </label>
              {logoUrl && (
                <button type="button" onClick={removerLogo} className="btn-ghost btn-sm text-rose-700">
                  <Trash2 className="h-4 w-4" aria-hidden /> Remover
                </button>
              )}
              <p className="w-full text-xs text-slate-500">PNG, JPG ou WEBP até 2 MB. Fundo transparente fica melhor. Aparece no menu e no PDF do cliente (PNG/JPG).</p>
            </div>
          </div>
        </section>

        <section className="card space-y-4 p-5">
          <h2 className="card-title">Cor principal</h2>
          <div className="grid grid-cols-4 gap-2 sm:grid-cols-8" role="radiogroup" aria-label="Paletas sugeridas">
            {PALETAS_SUGERIDAS.map((p) => {
              const selecionada = p.cor.toUpperCase() === cor.toUpperCase();
              return (
                <button
                  key={p.cor}
                  type="button"
                  role="radio"
                  aria-checked={selecionada}
                  title={p.nome}
                  onClick={() => setCor(p.cor)}
                  className={`relative flex aspect-square items-center justify-center rounded-2xl ring-offset-2 ring-offset-surface transition ${
                    selecionada ? "ring-2 ring-slate-900" : "hover:scale-105"
                  }`}
                  style={{ background: p.cor }}
                >
                  {selecionada && <Check className="h-5 w-5" style={{ color: `rgb(${corTextoSobre(p.cor).replace(/ /g, ",")})` }} aria-hidden />}
                  <span className="sr-only">{p.nome}</span>
                </button>
              );
            })}
          </div>
          <div className="flex items-center gap-3">
            <input
              type="color"
              value={hexValido(cor) ? cor : "#000000"}
              onChange={(e) => setCor(e.target.value.toUpperCase())}
              className="h-11 w-14 cursor-pointer rounded-xl border border-slate-200 bg-surface p-1"
              aria-label="Escolher cor personalizada"
            />
            <input
              value={cor}
              onChange={(e) => setCor(e.target.value)}
              maxLength={7}
              pattern="^#[0-9a-fA-F]{6}$"
              className="input-field w-36 font-mono uppercase"
              aria-label="Código hexadecimal da cor"
              aria-invalid={!hexValido(cor)}
            />
            {!hexValido(cor) && <span className="text-xs text-rose-600">Use o formato #RRGGBB</span>}
          </div>
          <p className="text-xs text-slate-500">
            O contraste do texto sobre a cor é ajustado automaticamente para manter a leitura (padrão WCAG).
          </p>
        </section>

        <section className="card space-y-4 p-5">
          <h2 className="card-title">Tema padrão</h2>
          <div className="grid grid-cols-3 gap-2" role="radiogroup" aria-label="Tema padrão">
            {TEMAS.map(({ valor, rotulo, icon: Icon }) => (
              <button
                key={valor}
                type="button"
                role="radio"
                aria-checked={tema === valor}
                onClick={() => setTema(valor)}
                className={`flex flex-col items-center gap-2 rounded-2xl border p-4 text-sm font-medium transition ${
                  tema === valor ? "border-brand-600 bg-brand-50 text-brand-800" : "border-slate-200 text-slate-600 hover:bg-slate-50"
                }`}
              >
                <Icon className="h-5 w-5" aria-hidden />
                {rotulo}
              </button>
            ))}
          </div>
          <p className="text-xs text-slate-500">Cada usuário ainda pode alternar o tema no próprio aparelho.</p>
        </section>

        <div className="flex justify-end gap-3">
          <button
            type="button"
            disabled={!alterado}
            onClick={() => {
              setNome(original.current.nomeEmpresa);
              setCor(original.current.corPrimaria);
              setTema(original.current.temaPadrao);
            }}
            className="btn-secondary"
          >
            Descartar
          </button>
          <button type="submit" disabled={!alterado || salvando || !hexValido(cor) || !nome.trim()} className="btn-primary">
            {salvando ? "Salvando…" : "Salvar aparência"}
          </button>
        </div>
      </div>

      <aside className="lg:col-span-2" aria-label="Pré-visualização">
        <div className="sticky top-24 space-y-3">
          <p className="section-label">Pré-visualização</p>
          <div className="overflow-hidden rounded-3xl border border-slate-200 bg-canvas p-4">
            <div className="flex items-center gap-2.5">
              <div className="flex h-9 w-9 items-center justify-center rounded-xl" style={{ background: cor, color: fg }}>
                <HardHat className="h-5 w-5" aria-hidden />
              </div>
              <span className="text-sm font-bold text-slate-900">{nome || "Sua empresa"}</span>
            </div>
            <div className="mt-4 rounded-2xl p-4 shadow-float" style={{ background: cor, color: fg }}>
              <p className="text-xs opacity-80">Saldo realizado</p>
              <p className="text-2xl font-bold">R$ 248.300,00</p>
              <p className="text-xs opacity-75">Projetado: R$ 312.900,00</p>
            </div>
            <div className="mt-3 grid grid-cols-2 gap-3">
              <div className="rounded-2xl bg-surface p-3">
                <p className="text-[11px] text-slate-500">Obras</p>
                <p className="text-lg font-bold text-slate-900">12</p>
              </div>
              <div className="rounded-2xl bg-surface p-3">
                <p className="text-[11px] text-slate-500">Progresso</p>
                <div className="mt-2 h-2 rounded-full bg-slate-100">
                  <div className="h-2 w-2/3 rounded-full" style={{ background: cor }} />
                </div>
              </div>
            </div>
            <button type="button" tabIndex={-1} className="mt-3 w-full rounded-xl py-2.5 text-sm font-semibold" style={{ background: cor, color: fg }}>
              Botão principal
            </button>
          </div>
        </div>
      </aside>
    </form>
  );
}
