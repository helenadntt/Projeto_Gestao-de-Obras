import { Fragment, type ReactNode } from "react";

/**
 * Renderiza um subconjunto seguro de Markdown (parágrafos, listas, **negrito**, `código`) como elementos React.
 * Nunca usa HTML bruto: o texto da IA e dos usuários não pode injetar marcação (proteção contra XSS).
 */
function inline(texto: string): ReactNode[] {
  const partes = texto.split(/(\*\*[^*]+\*\*|`[^`]+`)/g);
  return partes.map((p, i) => {
    if (p.startsWith("**") && p.endsWith("**") && p.length > 4) {
      return (
        <strong key={i} className="font-semibold">
          {p.slice(2, -2)}
        </strong>
      );
    }
    if (p.startsWith("`") && p.endsWith("`") && p.length > 2) {
      return (
        <code key={i} className="rounded bg-slate-100 px-1 py-0.5 text-[0.85em]">
          {p.slice(1, -1)}
        </code>
      );
    }
    return <Fragment key={i}>{p}</Fragment>;
  });
}

export function MarkdownLite({ texto }: { texto: string }) {
  const blocos: ReactNode[] = [];
  let lista: { ordenada: boolean; itens: string[] } | null = null;
  let paragrafo: string[] = [];

  const fecharParagrafo = () => {
    if (paragrafo.length) {
      blocos.push(
        <p key={blocos.length}>
          {paragrafo.map((linha, i) => (
            <Fragment key={i}>
              {i > 0 && <br />}
              {inline(linha)}
            </Fragment>
          ))}
        </p>
      );
      paragrafo = [];
    }
  };
  const fecharLista = () => {
    if (lista) {
      const Tag = lista.ordenada ? "ol" : "ul";
      blocos.push(
        <Tag key={blocos.length} className={`space-y-1 pl-5 ${lista.ordenada ? "list-decimal" : "list-disc"}`}>
          {lista.itens.map((item, i) => (
            <li key={i}>{inline(item)}</li>
          ))}
        </Tag>
      );
      lista = null;
    }
  };

  for (const bruta of texto.split("\n")) {
    const linha = bruta.trimEnd();
    const itemNaoOrdenado = /^\s*[-*•]\s+(.*)$/.exec(linha);
    const itemOrdenado = /^\s*\d+[.)]\s+(.*)$/.exec(linha);
    if (itemNaoOrdenado || itemOrdenado) {
      fecharParagrafo();
      const ordenada = !!itemOrdenado;
      if (!lista || lista.ordenada !== ordenada) {
        fecharLista();
        lista = { ordenada, itens: [] };
      }
      lista.itens.push((itemOrdenado ?? itemNaoOrdenado)![1]);
    } else if (!linha.trim()) {
      fecharParagrafo();
      fecharLista();
    } else {
      fecharLista();
      paragrafo.push(linha.replace(/^#{1,6}\s+/, ""));
    }
  }
  fecharParagrafo();
  fecharLista();
  return <div className="space-y-2 break-words">{blocos}</div>;
}
