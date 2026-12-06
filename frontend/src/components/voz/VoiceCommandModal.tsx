"use client";

import { useEffect, useRef, useState } from "react";
import { CheckCircle2, Mic, MicOff, Sparkles } from "lucide-react";
import { ErrorBanner, Modal } from "@/components/ui";
import { invalidarDadosOperacionais } from "@/hooks/useApiQuery";
import { formatCurrency } from "@/lib/format";
import { api, ApiClientError } from "@/lib/api";
import type { ComandoVozInterpretadoResponse, ObraResponse } from "@/types/api";

interface SpeechRecognitionAlternativeLike {
  transcript: string;
}

interface SpeechRecognitionResultLike {
  0: SpeechRecognitionAlternativeLike;
}

interface SpeechRecognitionEventLike {
  results: ArrayLike<SpeechRecognitionResultLike>;
}

interface SpeechRecognitionLike {
  lang: string;
  continuous: boolean;
  interimResults: boolean;
  onresult: ((event: SpeechRecognitionEventLike) => void) | null;
  onerror: ((event: { error: string }) => void) | null;
  onend: (() => void) | null;
  start: () => void;
  stop: () => void;
}

type SpeechRecognitionCtor = new () => SpeechRecognitionLike;

interface Props {
  open: boolean;
  onClose: () => void;
  onExecuted?: () => void;
}

export function VoiceCommandModal({ open, onClose, onExecuted }: Props) {
  const [obras, setObras] = useState<ObraResponse[]>([]);
  const [obraIdPadrao, setObraIdPadrao] = useState<string>("");
  const [transcricao, setTranscricao] = useState("");
  const [listening, setListening] = useState(false);
  const [suportaVoz, setSuportaVoz] = useState(true);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [preview, setPreview] =
    useState<ComandoVozInterpretadoResponse | null>(null);

  const recognitionRef = useRef<SpeechRecognitionLike | null>(null);

  useEffect(() => {
    if (!open) return;
    setError(null);
    setPreview(null);
    setTranscricao("");

    const win = window as unknown as {
      SpeechRecognition?: SpeechRecognitionCtor;
      webkitSpeechRecognition?: SpeechRecognitionCtor;
    };
    setSuportaVoz(Boolean(win.SpeechRecognition || win.webkitSpeechRecognition));

    api.obras
      .listar({ size: 50 })
      .then((res) => setObras(res.content))
      .catch(() => {});

    return () => {
      recognitionRef.current?.stop();
      setListening(false);
    };
  }, [open]);

  function toggleListening() {
    if (listening) {
      recognitionRef.current?.stop();
      setListening(false);
      return;
    }

    const win = window as unknown as {
      SpeechRecognition?: SpeechRecognitionCtor;
      webkitSpeechRecognition?: SpeechRecognitionCtor;
    };
    const Ctor = win.SpeechRecognition || win.webkitSpeechRecognition;
    if (!Ctor) {
      setError(
        "Seu navegador não suporta Web Speech API. Digite o comando abaixo ou use scripts/voice_capture.py."
      );
      return;
    }

    setError(null);
    const recognition = new Ctor();
    recognition.lang = "pt-BR";
    recognition.continuous = false;
    recognition.interimResults = true;

    recognition.onresult = (event) => {
      let text = "";
      for (let i = 0; i < event.results.length; i++) {
        text += event.results[i][0].transcript;
      }
      setTranscricao(text.trim());
    };

    recognition.onerror = (event) => {
      setError(`Erro no microfone: ${event.error}`);
      setListening(false);
    };

    recognition.onend = () => {
      setListening(false);
    };

    recognitionRef.current = recognition;
    recognition.start();
    setListening(true);
  }

  async function interpretar(executarAutomaticamente: boolean) {
    if (!transcricao.trim()) {
      setError("Fale ou digite um comando primeiro.");
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const resp = await api.voz.interpretar({
        transcricao,
        obraIdPadrao: obraIdPadrao ? Number(obraIdPadrao) : null,
        executarAutomaticamente,
      });
      setPreview(resp);
      if (resp.executado) {
        invalidarDadosOperacionais();
        onExecuted?.();
      }
    } catch (err) {
      if (err instanceof ApiClientError) {
        setError(err.message);
      } else {
        setError("Não foi possível interpretar o comando de voz.");
      }
    } finally {
      setLoading(false);
    }
  }

  return (
    <Modal
      open={open}
      title="Registro por Comando de Voz"
      onClose={onClose}
      maxWidth="max-w-xl"
    >
      <div className="space-y-4">
        {error && <ErrorBanner message={error} />}

        <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 text-center">
          <button
            type="button"
            onClick={toggleListening}
            disabled={!suportaVoz}
            className={`mx-auto flex h-16 w-16 items-center justify-center rounded-full shadow-md transition ${
              listening
                ? "animate-pulse bg-rose-500 text-white"
                : "bg-brand-600 text-brand-fg hover:brightness-110"
            } disabled:cursor-not-allowed disabled:opacity-40`}
            aria-label={listening ? "Parar gravação" : "Iniciar gravação de voz"}
          >
            {listening ? (
              <MicOff className="h-7 w-7" />
            ) : (
              <Mic className="h-7 w-7" />
            )}
          </button>
          <p className="mt-2.5 text-sm font-medium text-slate-800">
            {listening
              ? "Ouvindo em português... clique para parar"
              : suportaVoz
                ? "Toque no microfone e fale o lançamento ou progresso"
                : "Navegador sem Web Speech API — digite o comando abaixo"}
          </p>
          <p className="mt-1 text-xs text-slate-500">
            Ex.: &ldquo;Despesa de 1.850 reais de cimento na obra Residencial pago hoje&rdquo; ou &ldquo;Atualizar progresso da obra Escola para 90%&rdquo;
          </p>
        </div>

        <div>
          <label className="label-field">Obra padrão (opcional se citada na fala)</label>
          <select
            value={obraIdPadrao}
            onChange={(e) => setObraIdPadrao(e.target.value)}
            className="input-field"
          >
            <option value="">Detectar obra pela fala</option>
            {obras.map((o) => (
              <option key={o.id} value={o.id}>
                {o.nome}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="label-field">Transcrição captada</label>
          <textarea
            rows={3}
            value={transcricao}
            onChange={(e) => setTranscricao(e.target.value)}
            placeholder="O texto falado aparece aqui (você também pode editar antes de confirmar)..."
            className="input-field"
          />
        </div>

        {preview && (
          <div
            className={`rounded-xl border p-4 text-sm ${
              preview.executado
                ? "border-emerald-200 bg-emerald-50"
                : preview.acao === "DESCONHECIDO"
                  ? "border-amber-200 bg-amber-50"
                  : "border-sky-200 bg-sky-50"
            }`}
          >
            <div className="flex items-center gap-2 font-semibold text-slate-900">
              {preview.executado ? (
                <CheckCircle2 className="h-5 w-5 text-emerald-600" />
              ) : (
                <Sparkles className="h-5 w-5 text-sky-600" />
              )}
              <span>{preview.mensagemResumo}</span>
            </div>

            <dl className="mt-3 grid grid-cols-2 gap-2 text-xs">
              <div>
                <dt className="text-slate-500">Ação</dt>
                <dd className="font-semibold text-slate-900">{preview.acao}</dd>
              </div>
              {preview.obraNome && (
                <div>
                  <dt className="text-slate-500">Obra</dt>
                  <dd className="font-semibold text-slate-900">{preview.obraNome}</dd>
                </div>
              )}
              {preview.valor !== undefined && (
                <div>
                  <dt className="text-slate-500">Valor</dt>
                  <dd className="font-semibold text-slate-900">
                    {formatCurrency(preview.valor)} ({preview.tipoLancamento})
                  </dd>
                </div>
              )}
              {preview.centroCustoNome && (
                <div>
                  <dt className="text-slate-500">Centro de Custo</dt>
                  <dd className="font-semibold text-slate-900">
                    {preview.centroCustoNome}
                  </dd>
                </div>
              )}
              {preview.progressoPercentual !== undefined && (
                <div>
                  <dt className="text-slate-500">Progresso</dt>
                  <dd className="font-semibold text-slate-900">
                    {preview.progressoPercentual}% ({preview.statusObra})
                  </dd>
                </div>
              )}
            </dl>
          </div>
        )}

        <div className="flex flex-wrap justify-end gap-2 border-t border-slate-200 pt-4">
          <button type="button" onClick={onClose} className="btn-secondary">
            Fechar
          </button>
          <button
            type="button"
            disabled={loading || !transcricao.trim()}
            onClick={() => interpretar(false)}
            className="btn-secondary"
          >
            {loading ? "Analisando..." : "Pré-visualizar"}
          </button>
          <button
            type="button"
            disabled={loading || !transcricao.trim() || preview?.executado}
            onClick={() => interpretar(true)}
            className="btn-primary"
          >
            {preview?.executado ? "Registrado!" : "Confirmar e Registrar"}
          </button>
        </div>
      </div>
    </Modal>
  );
}
