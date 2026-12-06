import type { Config } from "tailwindcss";

/** Cor baseada em variável CSS (triplet RGB), compatível com modificadores de opacidade (bg-brand-600/20). */
const v = (name: string) => `rgb(var(--${name}) / <alpha-value>)`;

const escala = (prefixo: string, shades: number[]) =>
  Object.fromEntries(shades.map((s) => [s, v(`${prefixo}-${s}`)]));

const SHADES = [50, 100, 200, 300, 400, 500, 600, 700, 800, 900];

const config: Config = {
  darkMode: "class",
  content: [
    "./src/pages/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/components/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/app/**/*.{js,ts,jsx,tsx,mdx}",
  ],
  theme: {
    extend: {
      colors: {
        canvas: v("canvas"),
        surface: { DEFAULT: v("surface"), raised: v("surface-raised") },
        slate: escala("n", [...SHADES, 950]),
        brand: { ...escala("brand", SHADES), fg: v("brand-fg") },
        emerald: escala("emerald", SHADES),
        rose: escala("rose", SHADES),
        amber: escala("amber", SHADES),
        sky: escala("sky", SHADES),
        indigo: escala("indigo", SHADES),
      },
      fontFamily: {
        sans: [
          "Inter",
          "ui-sans-serif",
          "system-ui",
          "-apple-system",
          "Segoe UI",
          "Roboto",
          "Helvetica Neue",
          "Arial",
          "sans-serif",
        ],
      },
      borderRadius: {
        "4xl": "2rem",
      },
      boxShadow: {
        card: "0 1px 2px rgb(0 0 0 / 0.04), 0 1px 1px rgb(0 0 0 / 0.02)",
        float: "0 10px 30px -10px rgb(0 0 0 / 0.25)",
      },
      keyframes: {
        "fade-up": {
          from: { opacity: "0", transform: "translateY(6px)" },
          to: { opacity: "1", transform: "translateY(0)" },
        },
        blink: {
          "0%, 80%, 100%": { opacity: "0.2" },
          "40%": { opacity: "1" },
        },
      },
      animation: {
        "fade-up": "fade-up 180ms ease-out",
        blink: "blink 1.2s infinite ease-in-out",
      },
    },
  },
  plugins: [],
};

export default config;
