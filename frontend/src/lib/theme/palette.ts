/**
 * Gera a paleta "brand" (50–900) a partir da cor escolhida pela empresa, para os temas claro e escuro.
 * Convenção: brand-600 é exatamente a cor escolhida (botões e destaques); tons claros servem de fundo
 * e tons escuros de texto. No tema escuro os papéis se invertem para manter contraste.
 */

type RGB = [number, number, number];

export type BrandVars = Record<string, string>;

export const COR_PADRAO = "#EA580C";

const BRANCO: RGB = [255, 255, 255];
const PRETO: RGB = [0, 0, 0];
const SUPERFICIE_ESCURA: RGB = [23, 24, 27];

export function hexValido(hex: string): boolean {
  return /^#[0-9a-fA-F]{6}$/.test(hex);
}

function paraRgb(hex: string): RGB {
  const h = hex.replace("#", "");
  return [0, 2, 4].map((i) => parseInt(h.slice(i, i + 2), 16)) as RGB;
}

/** Mistura: peso = fração de "b" no resultado. */
function misturar(a: RGB, b: RGB, peso: number): RGB {
  return a.map((v, i) => Math.round(v * (1 - peso) + b[i] * peso)) as RGB;
}

function triplet(c: RGB): string {
  return c.join(" ");
}

function luminancia([r, g, b]: RGB): number {
  const canal = (v: number) => {
    const s = v / 255;
    return s <= 0.03928 ? s / 12.92 : ((s + 0.055) / 1.055) ** 2.4;
  };
  return 0.2126 * canal(r) + 0.7152 * canal(g) + 0.0722 * canal(b);
}

function contraste(a: RGB, b: RGB): number {
  const [l1, l2] = [luminancia(a), luminancia(b)].sort((x, y) => y - x);
  return (l1 + 0.05) / (l2 + 0.05);
}

/** Texto sobre a cor da marca: branco ou quase-preto, o que tiver maior contraste (WCAG). */
export function corTextoSobre(hex: string): string {
  const base = paraRgb(hex);
  const escuro: RGB = [17, 17, 17];
  return contraste(base, BRANCO) >= contraste(base, escuro) ? triplet(BRANCO) : triplet(escuro);
}

export function gerarPaleta(hex: string): { claro: BrandVars; escuro: BrandVars } {
  const cor = hexValido(hex) ? hex : COR_PADRAO;
  const b = paraRgb(cor);
  const fg = corTextoSobre(cor);

  const claro: BrandVars = {
    "--brand-50": triplet(misturar(BRANCO, b, 0.07)),
    "--brand-100": triplet(misturar(BRANCO, b, 0.14)),
    "--brand-200": triplet(misturar(BRANCO, b, 0.28)),
    "--brand-300": triplet(misturar(BRANCO, b, 0.45)),
    "--brand-400": triplet(misturar(BRANCO, b, 0.65)),
    "--brand-500": triplet(misturar(BRANCO, b, 0.85)),
    "--brand-600": triplet(b),
    "--brand-700": triplet(misturar(b, PRETO, 0.15)),
    "--brand-800": triplet(misturar(b, PRETO, 0.3)),
    "--brand-900": triplet(misturar(b, PRETO, 0.45)),
    "--brand-fg": fg,
  };
  // Cores muito claras (ex.: lima) ficam ilegíveis como texto no fundo claro: escurecemos os tons de texto.
  if (luminancia(b) > 0.5) {
    claro["--brand-700"] = triplet(misturar(b, PRETO, 0.45));
    claro["--brand-800"] = triplet(misturar(b, PRETO, 0.55));
    claro["--brand-900"] = triplet(misturar(b, PRETO, 0.65));
  }

  const escuro: BrandVars = {
    "--brand-50": triplet(misturar(SUPERFICIE_ESCURA, b, 0.12)),
    "--brand-100": triplet(misturar(SUPERFICIE_ESCURA, b, 0.18)),
    "--brand-200": triplet(misturar(SUPERFICIE_ESCURA, b, 0.3)),
    "--brand-300": triplet(misturar(SUPERFICIE_ESCURA, b, 0.5)),
    "--brand-400": triplet(misturar(b, BRANCO, 0.2)),
    "--brand-500": triplet(b),
    "--brand-600": triplet(b),
    "--brand-700": triplet(misturar(b, BRANCO, 0.25)),
    "--brand-800": triplet(misturar(b, BRANCO, 0.4)),
    "--brand-900": triplet(misturar(b, BRANCO, 0.55)),
    "--brand-fg": fg,
  };
  return { claro, escuro };
}

/** Paletas prontas oferecidas em Configurações > Aparência. */
export const PALETAS_SUGERIDAS: { nome: string; cor: string }[] = [
  { nome: "Laranja obra", cor: "#EA580C" },
  { nome: "Verde floresta", cor: "#0F5132" },
  { nome: "Verde lima", cor: "#A3E635" },
  { nome: "Esmeralda", cor: "#059669" },
  { nome: "Azul corporativo", cor: "#2563EB" },
  { nome: "Ciano", cor: "#0891B2" },
  { nome: "Amarelo segurança", cor: "#EAB308" },
  { nome: "Grafite", cor: "#334155" },
];
