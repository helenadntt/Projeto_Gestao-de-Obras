#!/usr/bin/env python3
"""Extrator inteligente de documentos extras de obra.

Suporta:
- Contratos, boletos, alvarás, ARTs/RRTs, recibos e orçamentos em PDF, TXT,
  planilhas (CSV / XLSX) e imagens (JPG / JPEG / PNG).
- Classificação automática do tipo de documento.
- Extração determinística (regex + CSV/XLSX + pypdf) 100% gratuita,
  com suporte opcional a pytesseract (OCR local) e Gemini API multimodal
  (via GEMINI_API_KEY) para documentos escaneados/fotografados.

Uso:
    python scripts/doc_extractor.py --arquivo boleto_aco.pdf --obra-id 1
    python scripts/doc_extractor.py --arquivo orcamento.csv --obra-id 1 --enviar
"""

from __future__ import annotations

import argparse
import base64
import csv
import json
import os
import re
import sys
from pathlib import Path
from typing import Any
from urllib import request as urllib_request

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from api_client import DEFAULT_API_URL, GestaoObrasClient  # noqa: E402
from nfe_reader import parse_nfe_xml  # noqa: E402

CNPJ_RE = re.compile(r"\b(\d{2}\.\d{3}\.\d{3}/\d{4}-\d{2})\b")
DATA_BR_RE = re.compile(r"\b(\d{2}/\d{2}/\d{4})\b")
LINHA_DIGITAVEL_RE = re.compile(
    r"\b(\d{5}\.\d{5}\s+\d{5}\.\d{6}\s+\d{5}\.\d{6}\s+\d\s+\d{14}|\d{47,48})\b"
)
MOEDA_RE = re.compile(r"R\$\s*([0-9]{1,3}(?:\.[0-9]{3})*,[0-9]{2}|[0-9]+,[0-9]{2})")
VALOR_ROTULADO_RE = re.compile(
    r"(?:VALOR\s+(?:TOTAL|DO\s+DOCUMENTO|CONTRATADO|A\s+PAGAR)|TOTAL\s+GERAL)[^0-9]{0,25}(?:R\$\s*)?([0-9]{1,3}(?:\.[0-9]{3})*,[0-9]{2})",
    re.IGNORECASE,
)
NUMERO_DOC_RE = re.compile(
    r"(?:CONTRATO|ALVAR[AÁ]|ART|RRT|BOLETO|RECIBO|OR[CÇ]AMENTO|PROTOCOLO)\s*(?:N[º°o.]?)?\s*[:#-]?\s*([A-Z0-9./-]{3,30})",
    re.IGNORECASE,
)
FORNECEDOR_RE = re.compile(
    r"(?:CONTRATADA|FORNECEDOR|CEDENTE|BENEFICI[AÁ]RIO|EMITENTE|RAZ[AÃ]O\s+SOCIAL)\s*[:\-]\s*([^\r\n]{3,120})",
    re.IGNORECASE,
)
VENCIMENTO_RE = re.compile(
    r"VENCIMENTO[^0-9]{0,20}(\d{2}/\d{2}/\d{4})",
    re.IGNORECASE,
)


def parse_brl(raw: str | None) -> float | None:
    if not raw:
        return None
    cleaned = raw.strip().replace("R$", "").strip()
    if "," in cleaned:
        cleaned = cleaned.replace(".", "").replace(",", ".")
    try:
        return round(float(cleaned), 2)
    except ValueError:
        return None


def br_date_to_iso(raw: str | None) -> str | None:
    if not raw or len(raw) != 10:
        return None
    parts = raw.split("/")
    if len(parts) != 3:
        return None
    return f"{parts[2]}-{parts[1]}-{parts[0]}"


def classificar_tipo_documento(filename: str, texto: str) -> str:
    corpus = f"{filename} {texto[:2000]}".lower()
    if "nf-e" in corpus or "danfe" in corpus or "nota fiscal" in corpus:
        return "NOTA_FISCAL"
    if "boleto" in corpus or "linha digitavel" in corpus or "linha digitável" in corpus or LINHA_DIGITAVEL_RE.search(texto):
        return "BOLETO"
    if "alvará" in corpus or "alvara" in corpus or "licença de obra" in corpus or "licenca de obra" in corpus:
        return "ALVARA"
    if "art " in corpus or "rrt " in corpus or "anotação de responsabilidade" in corpus or "crea" in corpus or "cau/" in corpus:
        return "ART_RRT"
    if "contrato" in corpus or "cláusula" in corpus or "clausula" in corpus:
        return "CONTRATO"
    if "orçamento" in corpus or "orcamento" in corpus or "planilha" in corpus or filename.lower().endswith((".csv", ".xlsx")):
        return "ORCAMENTO"
    if "recibo" in corpus:
        return "RECIBO"
    return "OUTROS"


def _extract_pdf_text(file_path: Path) -> str:
    try:
        from pypdf import PdfReader  # type: ignore

        reader = PdfReader(str(file_path))
        return "\n".join(page.extract_text() or "" for page in reader.pages)
    except Exception:
        return ""


def _extract_image_ocr_local(file_path: Path) -> str:
    try:
        import pytesseract  # type: ignore
        from PIL import Image  # type: ignore

        return pytesseract.image_to_string(Image.open(file_path), lang="por")
    except Exception:
        return ""


def _extract_via_gemini(file_path: Path, mime_type: str) -> dict[str, Any] | None:
    api_key = os.getenv("GEMINI_API_KEY", "").strip()
    if not api_key:
        return None
    model = os.getenv("GEMINI_MODEL", "gemini-2.5-flash")
    prompt = (
        "Analise este documento de obra de construção civil e retorne APENAS JSON válido: "
        '{"tipo_documento":"NOTA_FISCAL|CONTRATO|ORCAMENTO|BOLETO|ALVARA|ART_RRT|RECIBO|OUTROS",'
        '"numero_documento":"string ou null","fornecedor_nome":"string ou null",'
        '"fornecedor_cnpj":"XX.XXX.XXX/XXXX-XX ou null","valor_extraido":0.0,'
        '"data_emissao":"YYYY-MM-DD ou null","resumo":"resumo curto"}'
    )
    payload = {
        "contents": [
            {
                "role": "user",
                "parts": [
                    {"text": prompt},
                    {
                        "inline_data": {
                            "mime_type": mime_type,
                            "data": base64.b64encode(file_path.read_bytes()).decode("ascii"),
                        }
                    },
                ],
            }
        ],
        "generationConfig": {"responseMimeType": "application/json"},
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
        with urllib_request.urlopen(req, timeout=30) as resp:
            body = json.loads(resp.read().decode("utf-8"))
        text = body["candidates"][0]["content"]["parts"][0]["text"]
        return json.loads(text)
    except Exception:
        return None


def _extract_spreadsheet_csv(file_path: Path) -> dict[str, Any]:
    with file_path.open("r", encoding="utf-8-sig", newline="") as fh:
        sample = fh.read(2048)
        fh.seek(0)
        delimiter = ";" if sample.count(";") > sample.count(",") else ","
        reader = csv.DictReader(fh, delimiter=delimiter)
        rows = list(reader)

    return _summarize_tabular_rows(file_path, rows)


def _extract_spreadsheet_xlsx(file_path: Path) -> dict[str, Any]:
    try:
        import openpyxl  # type: ignore
    except ImportError:
        return {
            "arquivo": file_path.name,
            "tipo_documento": "ORCAMENTO",
            "metadados": {"aviso": "Instale openpyxl para leitura detalhada de planilhas .xlsx"},
        }

    wb = openpyxl.load_workbook(file_path, data_only=True, read_only=True)
    ws = wb.active
    raw_rows = list(ws.iter_rows(values_only=True))
    if not raw_rows:
        return _summarize_tabular_rows(file_path, [])

    headers = [str(h or f"col_{idx}").strip() for idx, h in enumerate(raw_rows[0])]
    rows: list[dict[str, Any]] = []
    for values in raw_rows[1:]:
        if any(v is not None for v in values):
            rows.append({headers[i]: values[i] for i in range(min(len(headers), len(values)))})
    return _summarize_tabular_rows(file_path, rows)


def _summarize_tabular_rows(file_path: Path, rows: list[dict[str, Any]]) -> dict[str, Any]:
    valor_keys = ("valor_total", "valor", "total", "custo", "preco", "preço")
    soma = 0.0
    itens_preview: list[dict[str, Any]] = []

    for row in rows:
        if len(itens_preview) < 25:
            itens_preview.append({k: str(v) for k, v in row.items() if k is not None})
        for key, val in row.items():
            if not key or val is None:
                continue
            key_low = key.lower().strip()
            if any(vk in key_low for vk in valor_keys):
                parsed = val if isinstance(val, (int, float)) else parse_brl(str(val))
                if parsed is not None:
                    soma += float(parsed)
                    break

    return {
        "arquivo": file_path.name,
        "tipo_documento": "ORCAMENTO",
        "numero_documento": None,
        "fornecedor_nome": None,
        "fornecedor_cnpj": None,
        "valor_extraido": round(soma, 2) if soma > 0 else None,
        "data_emissao": None,
        "metadados": {
            "fonte_extracao": "PLANILHA",
            "total_linhas": len(rows),
            "colunas": list(rows[0].keys()) if rows else [],
            "itens_amostra": itens_preview,
        },
    }


def extract_document(file_path: Path, tipo_override: str | None = None) -> dict[str, Any]:
    ext = file_path.suffix.lower()

    if ext == ".xml":
        nfe = parse_nfe_xml(file_path)
        return {
            "arquivo": file_path.name,
            "tipo_documento": tipo_override or "NOTA_FISCAL",
            "numero_documento": nfe.get("numero_documento"),
            "fornecedor_nome": nfe.get("fornecedor_nome"),
            "fornecedor_cnpj": nfe.get("fornecedor_cnpj"),
            "valor_extraido": nfe.get("valor_total"),
            "data_emissao": nfe.get("data_emissao"),
            "metadados": nfe,
        }

    if ext == ".csv":
        data = _extract_spreadsheet_csv(file_path)
        if tipo_override:
            data["tipo_documento"] = tipo_override
        return data

    if ext == ".xlsx":
        data = _extract_spreadsheet_xlsx(file_path)
        if tipo_override:
            data["tipo_documento"] = tipo_override
        return data

    texto = ""
    fonte = "TEXTO"
    if ext == ".pdf":
        texto = _extract_pdf_text(file_path)
        fonte = "PDF_TEXTO" if texto.strip() else "PDF_SEM_TEXTO"
    elif ext in {".jpg", ".jpeg", ".png"}:
        texto = _extract_image_ocr_local(file_path)
        fonte = "OCR_TESSERACT" if texto.strip() else "IMAGEM_SEM_OCR"
    else:
        try:
            texto = file_path.read_text(encoding="utf-8", errors="ignore")
        except Exception:
            texto = ""

    # Se não extraiu texto suficiente, tenta Gemini API multimodal se configurada
    if not texto.strip() and ext in {".pdf", ".jpg", ".jpeg", ".png"}:
        mime = "application/pdf" if ext == ".pdf" else ("image/png" if ext == ".png" else "image/jpeg")
        gemini_data = _extract_via_gemini(file_path, mime)
        if gemini_data:
            return {
                "arquivo": file_path.name,
                "tipo_documento": tipo_override or gemini_data.get("tipo_documento") or "OUTROS",
                "numero_documento": gemini_data.get("numero_documento"),
                "fornecedor_nome": gemini_data.get("fornecedor_nome"),
                "fornecedor_cnpj": gemini_data.get("fornecedor_cnpj"),
                "valor_extraido": gemini_data.get("valor_extraido"),
                "data_emissao": gemini_data.get("data_emissao"),
                "metadados": {"fonte_extracao": "GEMINI_MULTIMODAL", **gemini_data},
            }

    tipo = tipo_override or classificar_tipo_documento(file_path.name, texto)

    cnpj = CNPJ_RE.search(texto)
    numero = NUMERO_DOC_RE.search(texto)
    fornecedor = FORNECEDOR_RE.search(texto)
    linha_digitavel = LINHA_DIGITAVEL_RE.search(texto)
    vencimento = VENCIMENTO_RE.search(texto)

    valor_match = VALOR_ROTULADO_RE.search(texto)
    valor = parse_brl(valor_match.group(1)) if valor_match else None
    if valor is None:
        valores = [v for v in (parse_brl(m) for m in MOEDA_RE.findall(texto)) if v is not None]
        valor = max(valores) if valores else None

    datas = DATA_BR_RE.findall(texto)
    data_emissao = br_date_to_iso(datas[0]) if datas else None

    metadados: dict[str, Any] = {
        "fonte_extracao": fonte,
        "tamanho_texto_chars": len(texto),
    }
    if linha_digitavel:
        metadados["linha_digitavel"] = linha_digitavel.group(1)
    if vencimento:
        metadados["data_vencimento"] = br_date_to_iso(vencimento.group(1))
    if texto.strip():
        metadados["trecho_resumo"] = " ".join(texto.split())[:300]

    return {
        "arquivo": file_path.name,
        "tipo_documento": tipo,
        "numero_documento": numero.group(1).strip() if numero else None,
        "fornecedor_nome": fornecedor.group(1).strip() if fornecedor else None,
        "fornecedor_cnpj": cnpj.group(1) if cnpj else None,
        "valor_extraido": valor,
        "data_emissao": data_emissao,
        "metadados": metadados,
    }


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Extrai dados de documentos extras de obra e opcionalmente armazena via API."
    )
    parser.add_argument("--arquivo", required=True, type=Path, help="Caminho do documento")
    parser.add_argument("--obra-id", type=int, help="ID da obra na API (obrigatório com --enviar)")
    parser.add_argument(
        "--tipo",
        choices=["NOTA_FISCAL", "CONTRATO", "ORCAMENTO", "BOLETO", "ALVARA", "ART_RRT", "RECIBO", "OUTROS"],
        default=None,
        help="Sobrescreve o tipo classificado automaticamente",
    )
    parser.add_argument("--api-url", default=DEFAULT_API_URL)
    parser.add_argument("--enviar", action="store_true", help="Envia arquivo e dados extraídos para a API")
    parser.add_argument(
        "--registrar-lancamento",
        action="store_true",
        help="Cria despesa pendente automaticamente caso um valor seja extraído",
    )
    parser.add_argument("--visivel-cliente", action="store_true")
    parser.add_argument("--centro-custo-id", type=int, default=None)
    args = parser.parse_args()

    if not args.arquivo.exists():
        print(f"Erro: arquivo não encontrado: {args.arquivo}", file=sys.stderr)
        return 1

    extraido = extract_document(args.arquivo, tipo_override=args.tipo)
    print(json.dumps(extraido, ensure_ascii=False, indent=2))

    if args.enviar:
        if not args.obra_id:
            print("Erro: informe --obra-id ao usar --enviar.", file=sys.stderr)
            return 1
        client = GestaoObrasClient(base_url=args.api_url)
        if extraido["tipo_documento"] == "NOTA_FISCAL":
            resp = client.upload_nota_fiscal(
                obra_id=args.obra_id,
                file_path=args.arquivo,
                registrar_lancamento=args.registrar_lancamento,
                centro_custo_id=args.centro_custo_id,
                valor=extraido.get("valor_extraido"),
                fornecedor_nome=extraido.get("fornecedor_nome"),
                data_emissao=extraido.get("data_emissao"),
                visivel_cliente=args.visivel_cliente,
            )
        else:
            resp = client.upload_documento(
                obra_id=args.obra_id,
                file_path=args.arquivo,
                tipo_documento=extraido["tipo_documento"],
                numero_documento=extraido.get("numero_documento"),
                fornecedor_nome=extraido.get("fornecedor_nome"),
                fornecedor_cnpj=extraido.get("fornecedor_cnpj"),
                valor_extraido=extraido.get("valor_extraido"),
                data_emissao=extraido.get("data_emissao"),
                metadados=extraido.get("metadados"),
                visivel_cliente=args.visivel_cliente,
                registrar_lancamento=args.registrar_lancamento,
                centro_custo_id=args.centro_custo_id,
            )
        print("\n--- Resposta da API ---")
        print(json.dumps(resp, ensure_ascii=False, indent=2))

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
