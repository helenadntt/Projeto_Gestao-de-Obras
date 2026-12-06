#!/usr/bin/env python3
"""Script de captura de voz do usuário e registro automático na API Gestão de Obras.

Suporta 3 modos de entrada:
1. --microfone : grava áudio direto do microfone e transcreve em pt-BR
2. --audio     : transcreve arquivo de áudio (.wav, .mp3, .ogg, .m4a - ex.: WhatsApp)
3. --texto     : envia frase já transcrita para teste rápido/automação

Motores de transcrição (híbrido gratuito por padrão):
- Local offline : faster-whisper (se instalado)
- Gratuito web  : SpeechRecognition (Google Web Speech)
- Opcional cloud: Gemini API (via GEMINI_API_KEY)

Uso:
    python scripts/voice_capture.py --texto "Despesa de 1500 reais de cimento na obra Solar pago hoje" --executar
    python scripts/voice_capture.py --audio mensagem_obra.ogg --obra-id 1 --executar
    python scripts/voice_capture.py --microfone --duracao 6 --obra-id 1
"""

from __future__ import annotations

import argparse
import base64
import json
import mimetypes
import os
import sys
import tempfile
from pathlib import Path
from typing import Any
from urllib import request as urllib_request

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from api_client import DEFAULT_API_URL, GestaoObrasClient  # noqa: E402


def transcrever_com_gemini(audio_path: Path) -> str | None:
    api_key = os.getenv("GEMINI_API_KEY", "").strip()
    if not api_key:
        return None
    model = os.getenv("GEMINI_MODEL", "gemini-2.5-flash")
    mime = mimetypes.guess_type(audio_path.name)[0] or "audio/ogg"
    payload = {
        "contents": [
            {
                "role": "user",
                "parts": [
                    {
                        "text": (
                            "Transcreva fielmente em português do Brasil o áudio a seguir "
                            "sobre gestão de obras e lançamentos financeiros. Responda apenas o texto falado."
                        )
                    },
                    {
                        "inline_data": {
                            "mime_type": mime,
                            "data": base64.b64encode(audio_path.read_bytes()).decode("ascii"),
                        }
                    },
                ],
            }
        ]
    }
    base_url = (
        "https://aiplatform.googleapis.com/v1/publishers/google/models"
        if api_key.startswith("AQ.")
        else "https://generativelanguage.googleapis.com/v1beta/models"
    )
    url = f"{base_url}/{model}:generateContent"
    req = urllib_request.Request(
        url,
        data=json.dumps(payload).encode("utf-8"),
        headers={"Content-Type": "application/json", "x-goog-api-key": api_key},
        method="POST",
    )
    try:
        with urllib_request.urlopen(req, timeout=45) as resp:
            body = json.loads(resp.read().decode("utf-8"))
        return body["candidates"][0]["content"]["parts"][0]["text"].strip()
    except Exception:
        return None


def transcrever_audio(audio_path: Path) -> tuple[str, str]:
    # 1. Tenta faster-whisper local (100% offline e gratuito)
    try:
        from faster_whisper import WhisperModel  # type: ignore

        model = WhisperModel(os.getenv("WHISPER_MODEL", "small"), compute_type="int8")
        segments, _ = model.transcribe(str(audio_path), language="pt")
        text = " ".join(seg.text.strip() for seg in segments).strip()
        if text:
            return text, "FASTER_WHISPER_LOCAL"
    except ImportError:
        pass

    # 2. Tenta Gemini API se chave configurada
    gemini_text = transcrever_com_gemini(audio_path)
    if gemini_text:
        return gemini_text, "GEMINI_AUDIO"

    # 3. Tenta SpeechRecognition (Google Web Speech gratuito para .wav)
    try:
        import speech_recognition as sr  # type: ignore

        recognizer = sr.Recognizer()
        with sr.AudioFile(str(audio_path)) as source:
            audio_data = recognizer.record(source)
        text = recognizer.recognize_google(audio_data, language="pt-BR")
        if text:
            return text, "SPEECH_RECOGNITION"
    except Exception:
        pass

    raise RuntimeError(
        "Nenhum motor de transcrição disponível. Instale `faster-whisper` ou `SpeechRecognition` "
        "(veja scripts/requirements.txt) ou defina a variável de ambiente GEMINI_API_KEY."
    )


def gravar_microfone(duracao_segundos: int) -> Path:
    try:
        import sounddevice as sd  # type: ignore
        import soundfile as sf  # type: ignore
    except ImportError as exc:
        raise RuntimeError(
            "Para gravar do microfone instale: pip install sounddevice soundfile"
        ) from exc

    sample_rate = 16000
    print(f"Gravando microfone por {duracao_segundos}s... Fale agora!")
    recording = sd.rec(int(duracao_segundos * sample_rate), samplerate=sample_rate, channels=1)
    sd.wait()
    print("Gravação concluída. Transcrevendo...")

    tmp = Path(tempfile.gettempdir()) / "gestao_obras_voz.wav"
    sf.write(str(tmp), recording, sample_rate)
    return tmp


def enviar_comando_voz(
    transcricao: str,
    obra_id_padrao: int | None = None,
    executar: bool = False,
    api_url: str = DEFAULT_API_URL,
) -> dict[str, Any]:
    client = GestaoObrasClient(base_url=api_url)
    payload: dict[str, Any] = {
        "transcricao": transcricao,
        "executarAutomaticamente": executar,
    }
    if obra_id_padrao is not None:
        payload["obraIdPadrao"] = obra_id_padrao
    return client.post_json("/voz/interpretar", payload)


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Capta voz do usuário (microfone, áudio ou texto) e registra na API Gestão de Obras."
    )
    grupo = parser.add_mutually_exclusive_group(required=True)
    grupo.add_argument("--microfone", action="store_true", help="Grava áudio direto do microfone")
    grupo.add_argument("--audio", type=Path, help="Caminho de arquivo de áudio (.wav, .mp3, .ogg)")
    grupo.add_argument("--texto", type=str, help="Frase transcrita diretamente")

    parser.add_argument("--duracao", type=int, default=6, help="Segundos de gravação no modo --microfone")
    parser.add_argument("--obra-id", type=int, default=None, help="Obra padrão caso não seja dita na fala")
    parser.add_argument("--executar", action="store_true", help="Registra automaticamente na API sem pedir confirmação")
    parser.add_argument("--api-url", default=DEFAULT_API_URL)
    args = parser.parse_args()

    if args.texto:
        transcricao, motor = args.texto.strip(), "TEXTO_DIRETO"
    elif args.audio:
        if not args.audio.exists():
            print(f"Erro: áudio não encontrado: {args.audio}", file=sys.stderr)
            return 1
        transcricao, motor = transcrever_audio(args.audio)
    else:
        wav_path = gravar_microfone(args.duracao)
        transcricao, motor = transcrever_audio(wav_path)

    print(f"\nTranscrição ({motor}): \"{transcricao}\"")
    resposta = enviar_comando_voz(
        transcricao=transcricao,
        obra_id_padrao=args.obra_id,
        executar=args.executar,
        api_url=args.api_url,
    )
    print(json.dumps(resposta, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
