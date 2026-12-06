import type { MetadataRoute } from "next";

export default function manifest(): MetadataRoute.Manifest {
  return {
    name: "Gestão de Obras — Operacional & Financeiro",
    short_name: "Gestão Obras",
    description:
      "Acompanhamento de obras, leitura de notas fiscais, comandos de voz e relatórios para clientes.",
    start_url: "/",
    display: "standalone",
    orientation: "portrait",
    background_color: "#0f172a",
    theme_color: "#ea580c",
    lang: "pt-BR",
    categories: ["business", "finance", "productivity"],
    icons: [
      {
        src: "/icons/icon-192.png",
        sizes: "192x192",
        type: "image/png",
        purpose: "any",
      },
      {
        src: "/icons/icon-512.png",
        sizes: "512x512",
        type: "image/png",
        purpose: "maskable",
      },
    ],
    shortcuts: [
      {
        name: "Dashboard",
        short_name: "Dashboard",
        url: "/",
      },
      {
        name: "Obras",
        short_name: "Obras",
        url: "/obras",
      },
      {
        name: "Financeiro",
        short_name: "Financeiro",
        url: "/financeiro",
      },
    ],
  };
}
