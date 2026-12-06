import type { Metadata, Viewport } from "next";
import { PwaRegistrar } from "@/components/pwa/PwaRegistrar";
import { SCRIPT_TEMA_INICIAL } from "@/lib/theme/storage";
import { AuthProvider } from "@/providers/AuthProvider";
import { ThemeProvider } from "@/providers/ThemeProvider";
import "./tokens.css";
import "./globals.css";

export const metadata: Metadata = {
  title: {
    default: "Gestão de Obras",
    template: "%s · Gestão de Obras",
  },
  description:
    "Gestão operacional e financeira de obras: lançamentos, notas fiscais, voz, relatórios para clientes e assistente virtual.",
  manifest: "/manifest.webmanifest",
  appleWebApp: {
    capable: true,
    title: "Gestão de Obras",
    statusBarStyle: "black-translucent",
  },
  icons: {
    icon: "/icons/icon-192.png",
    apple: "/icons/icon-192.png",
  },
};

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  viewportFit: "cover",
  themeColor: "#ea580c",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="pt-BR" suppressHydrationWarning>
      <head>
        {/* Aplica tema e cor da empresa antes da primeira pintura (conteúdo estático, sem dados do usuário). */}
        <script dangerouslySetInnerHTML={{ __html: SCRIPT_TEMA_INICIAL }} />
      </head>
      <body>
        <ThemeProvider>
          <AuthProvider>{children}</AuthProvider>
        </ThemeProvider>
        <PwaRegistrar />
      </body>
    </html>
  );
}
