"use client";

import { Download, X } from "lucide-react";
import { useEffect, useState } from "react";

interface BeforeInstallPromptEvent extends Event {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: "accepted" | "dismissed" }>;
}

const CHAVE_DISPENSADO = "go-pwa-dispensado";

export function PwaRegistrar() {
  const [deferredPrompt, setDeferredPrompt] = useState<BeforeInstallPromptEvent | null>(null);
  const [dismissed, setDismissed] = useState(true);

  useEffect(() => {
    setDismissed(localStorage.getItem(CHAVE_DISPENSADO) === "1");
    if ("serviceWorker" in navigator) {
      navigator.serviceWorker.register("/sw.js").catch(() => undefined);
    }
    const onBeforeInstall = (e: Event) => {
      e.preventDefault();
      setDeferredPrompt(e as BeforeInstallPromptEvent);
    };
    window.addEventListener("beforeinstallprompt", onBeforeInstall);
    return () => window.removeEventListener("beforeinstallprompt", onBeforeInstall);
  }, []);

  if (!deferredPrompt || dismissed) return null;

  async function instalar() {
    if (!deferredPrompt) return;
    await deferredPrompt.prompt();
    await deferredPrompt.userChoice;
    setDeferredPrompt(null);
  }

  function dispensar() {
    localStorage.setItem(CHAVE_DISPENSADO, "1");
    setDismissed(true);
  }

  return (
    <div
      role="dialog"
      aria-label="Instalar aplicativo"
      className="fixed bottom-24 left-4 right-4 z-40 mx-auto flex max-w-md animate-fade-up items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-surface px-4 py-3 shadow-float lg:bottom-6 lg:left-6 lg:right-auto"
    >
      <div className="min-w-0">
        <p className="text-sm font-semibold text-slate-900">Instalar o app</p>
        <p className="text-xs text-slate-500">Tela cheia no celular, com câmera e voz.</p>
      </div>
      <div className="flex shrink-0 items-center gap-1.5">
        <button type="button" onClick={instalar} className="btn-primary btn-sm">
          <Download className="h-3.5 w-3.5" aria-hidden />
          Instalar
        </button>
        <button type="button" onClick={dispensar} className="icon-btn border-transparent" aria-label="Dispensar">
          <X className="h-4 w-4" />
        </button>
      </div>
    </div>
  );
}
