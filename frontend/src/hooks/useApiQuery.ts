"use client";

import { useCallback, useEffect, useRef, useState, useSyncExternalStore } from "react";
import { ApiClientError } from "@/lib/api";

/**
 * Cache mínimo de consultas (estilo SWR) sem dependência externa:
 * - deduplica requisições simultâneas com a mesma chave (ex.: Dashboard e painel lateral);
 * - reaproveita o último resultado enquanto revalida em segundo plano;
 * - `invalidar(prefixo)` força recarga após mutações.
 */
interface Entrada {
  data?: unknown;
  error?: string;
  atualizadoEm: number;
  emVoo?: Promise<unknown>;
}

const cache = new Map<string, Entrada>();
const ouvintes = new Map<string, Set<() => void>>();
const VALIDADE_MS = 30_000;

function notificar(chave: string) {
  ouvintes.get(chave)?.forEach((fn) => fn());
}

export function invalidar(...prefixos: string[]) {
  for (const chave of cache.keys()) {
    if (prefixos.some((p) => chave === p || chave.startsWith(`${p}:`))) {
      cache.delete(chave);
      notificar(chave);
    }
  }
}

export function limparCache() {
  const chaves = [...cache.keys()];
  cache.clear();
  chaves.forEach(notificar);
}

export function mensagemDeErro(err: unknown, padrao: string): string {
  return err instanceof ApiClientError ? err.message : padrao;
}

async function buscar<T>(chave: string, fn: () => Promise<T>, mensagemErro: string): Promise<void> {
  const atual = cache.get(chave);
  if (atual?.emVoo) {
    await atual.emVoo.catch(() => undefined);
    return;
  }
  const promessa = fn();
  cache.set(chave, { ...(atual ?? { atualizadoEm: 0 }), emVoo: promessa });
  try {
    const data = await promessa;
    cache.set(chave, { data, atualizadoEm: Date.now() });
  } catch (err) {
    cache.set(chave, { data: atual?.data, error: mensagemDeErro(err, mensagemErro), atualizadoEm: Date.now() });
  }
  notificar(chave);
}

export interface Consulta<T> {
  data: T | undefined;
  error: string | null;
  loading: boolean;
  recarregar: () => Promise<void>;
}

/**
 * @param chave identificador estável da consulta (inclua os filtros); `null` desativa a consulta
 */
export function useApiQuery<T>(
  chave: string | null,
  fn: () => Promise<T>,
  opcoes: { mensagemErro?: string } = {}
): Consulta<T> {
  const fnRef = useRef(fn);
  fnRef.current = fn;
  const mensagemErro = opcoes.mensagemErro ?? "Não foi possível carregar os dados.";

  const assinar = useCallback(
    (cb: () => void) => {
      if (!chave) return () => undefined;
      const set = ouvintes.get(chave) ?? new Set();
      set.add(cb);
      ouvintes.set(chave, set);
      return () => set.delete(cb);
    },
    [chave]
  );
  const entrada = useSyncExternalStore(
    assinar,
    () => (chave ? cache.get(chave) : undefined),
    () => undefined
  );
  const [carregando, setCarregando] = useState(false);

  const recarregar = useCallback(async () => {
    if (!chave) return;
    setCarregando(true);
    await buscar(chave, () => fnRef.current(), mensagemErro);
    setCarregando(false);
  }, [chave, mensagemErro]);

  useEffect(() => {
    if (!chave) return;
    const e = cache.get(chave);
    // Erros não disparam nova tentativa automática (evita laço); o usuário usa "Tentar novamente".
    if (!e || (!e.emVoo && !e.error && Date.now() - e.atualizadoEm > VALIDADE_MS)) {
      void recarregar();
    }
  }, [chave, entrada, recarregar]);

  return {
    data: entrada?.data as T | undefined,
    error: entrada?.error ?? null,
    loading: carregando || (!!chave && entrada?.data === undefined && !entrada?.error),
    recarregar,
  };
}

/** Após qualquer alteração de obras, lançamentos ou documentos: indicadores e listas voltam a ser buscados. */
export function invalidarDadosOperacionais() {
  invalidar("dashboard", "lancamentos", "obras", "documentos", "centros");
}
