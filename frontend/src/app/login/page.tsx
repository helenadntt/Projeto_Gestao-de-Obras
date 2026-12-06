"use client";

import { Eye, EyeOff, HardHat, Loader2, LogIn, Moon, Sun } from "lucide-react";
import { useRouter, useSearchParams } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { ErrorBanner } from "@/components/ui";
import { mensagemDeErro } from "@/hooks/useApiQuery";
import { useAuth } from "@/providers/AuthProvider";
import { useTheme } from "@/providers/ThemeProvider";

/** Só aceita destinos internos para evitar open redirect via ?next=. */
function destinoSeguro(next: string | null): string {
  return next && next.startsWith("/") && !next.startsWith("//") ? next : "/";
}

function LoginForm() {
  const { entrar, status } = useAuth();
  const { aparencia, logoUrl, modo, alternarModo } = useTheme();
  const router = useRouter();
  const params = useSearchParams();
  const destino = destinoSeguro(params.get("next"));

  const [email, setEmail] = useState("");
  const [senha, setSenha] = useState("");
  const [mostrarSenha, setMostrarSenha] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const [erro, setErro] = useState<string | null>(
    params.get("motivo") === "expirada" ? "Sua sessão expirou. Entre novamente." : null
  );

  useEffect(() => {
    if (status === "autenticado") router.replace(destino);
  }, [status, router, destino]);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    setEnviando(true);
    setErro(null);
    try {
      await entrar(email.trim(), senha);
      router.replace(destino);
    } catch (err) {
      setErro(mensagemDeErro(err, "Não foi possível entrar. Tente novamente."));
      setEnviando(false);
    }
  }

  return (
    <main className="relative grid min-h-dvh lg:grid-cols-[1.1fr_1fr]">
      {/* Painel de marca (desktop) */}
      <section className="relative hidden overflow-hidden bg-brand-600 text-brand-fg lg:flex lg:flex-col lg:justify-between lg:p-12">
        <div aria-hidden className="absolute -right-24 -top-24 h-96 w-96 rounded-full bg-white/10" />
        <div aria-hidden className="absolute -bottom-32 -left-16 h-[28rem] w-[28rem] rounded-full bg-black/10" />
        <div className="relative flex items-center gap-3">
          {logoUrl ? (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={logoUrl} alt="" className="h-11 w-11 rounded-xl bg-white object-contain p-1" />
          ) : (
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-white/15">
              <HardHat className="h-6 w-6" aria-hidden />
            </div>
          )}
          <span className="text-lg font-bold">{aparencia.nomeEmpresa}</span>
        </div>
        <div className="relative max-w-md">
          <h2 className="text-4xl font-bold leading-tight tracking-tight">Suas obras, finanças e documentos em um só lugar.</h2>
          <p className="mt-4 text-base opacity-80">
            Acompanhe prazos e orçamento, importe notas fiscais, lance despesas por voz e conte com o assistente virtual no canteiro
            ou no escritório.
          </p>
        </div>
        <p className="relative text-xs opacity-70">Acesso restrito a usuários cadastrados pela empresa.</p>
      </section>

      {/* Formulário */}
      <section className="flex items-center justify-center px-5 py-10">
        <button
          type="button"
          onClick={alternarModo}
          className="icon-btn absolute right-4 top-4"
          aria-label={modo === "escuro" ? "Usar tema claro" : "Usar tema escuro"}
        >
          {modo === "escuro" ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
        </button>

        <div className="w-full max-w-sm">
          <div className="mb-8 flex items-center gap-3 lg:hidden">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-brand-600 text-brand-fg">
              <HardHat className="h-6 w-6" aria-hidden />
            </div>
            <span className="text-lg font-bold">{aparencia.nomeEmpresa}</span>
          </div>

          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Entrar</h1>
          <p className="mt-1 text-sm text-slate-500">Use o e-mail e a senha fornecidos pelo administrador.</p>

          <form onSubmit={onSubmit} className="mt-8 space-y-4" noValidate>
            {erro && <ErrorBanner message={erro} />}
            <div>
              <label htmlFor="email" className="label-field">
                E-mail
              </label>
              <input
                id="email"
                type="email"
                autoComplete="username"
                inputMode="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="input-field"
                placeholder="voce@empresa.com.br"
                data-autofocus
              />
            </div>
            <div>
              <label htmlFor="senha" className="label-field">
                Senha
              </label>
              <div className="relative">
                <input
                  id="senha"
                  type={mostrarSenha ? "text" : "password"}
                  autoComplete="current-password"
                  required
                  value={senha}
                  onChange={(e) => setSenha(e.target.value)}
                  className="input-field pr-11"
                />
                <button
                  type="button"
                  onClick={() => setMostrarSenha((v) => !v)}
                  className="absolute inset-y-0 right-0 flex w-11 items-center justify-center text-slate-400 hover:text-slate-700"
                  aria-label={mostrarSenha ? "Ocultar senha" : "Mostrar senha"}
                >
                  {mostrarSenha ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
            </div>
            <button type="submit" disabled={enviando || !email || !senha} className="btn-primary w-full py-3">
              {enviando ? <Loader2 className="h-4 w-4 animate-spin" aria-hidden /> : <LogIn className="h-4 w-4" aria-hidden />}
              {enviando ? "Entrando…" : "Entrar"}
            </button>
            <p className="text-center text-xs text-slate-500">
              Esqueceu a senha? Peça ao administrador da empresa para redefini-la.
            </p>
          </form>
        </div>
      </section>
    </main>
  );
}

export default function LoginPage() {
  return (
    <Suspense>
      <LoginForm />
    </Suspense>
  );
}
