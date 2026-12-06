#!/usr/bin/env python3
"""Importação em lote de notas fiscais e documentos extras de uma pasta.

Percorre uma pasta local, classifica cada arquivo (XML NF-e, PDF, imagem,
planilha CSV/XLSX, TXT), extrai os dados estruturados, opcionalmente envia tudo
para a API da obra e gera um relatório consolidado em JSON.

Uso:
    # Simulação (sem enviar para a API)
    python scripts/batch_import.py --pasta ./documentos_obra --obra-id 1 --dry-run

    # Envio real para a API (registrando notas fiscais automaticamente no dashboard)
    python scripts/batch_import.py --pasta ./documentos_obra --obra-id 1 --enviar
"""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from api_client import DEFAULT_API_URL, ApiError, GestaoObrasClient  # noqa: E402
from doc_extractor import extract_document  # noqa: E402

SUPPORTED_EXTENSIONS = {".xml", ".pdf", ".jpg", ".jpeg", ".png", ".csv", ".xlsx", ".txt"}


def process_folder(
    pasta: Path,
    obra_id: int,
    recursivo: bool = False,
    enviar: bool = False,
    registrar_lancamento_notas: bool = True,
    api_url: str = DEFAULT_API_URL,
) -> dict[str, Any]:
    pattern = "**/*" if recursivo else "*"
    arquivos = sorted(
        p for p in pasta.glob(pattern) if p.is_file() and p.suffix.lower() in SUPPORTED_EXTENSIONS
    )

    client = GestaoObrasClient(base_url=api_url) if enviar else None
    resultados: list[dict[str, Any]] = []
    sucesso = 0
    erros = 0

    for arquivo in arquivos:
        item: dict[str, Any] = {"arquivo": str(arquivo), "status": "EXTRAIDO"}
        try:
            extraido = extract_document(arquivo)
            item["dados"] = extraido

            if enviar and client is not None:
                if extraido["tipo_documento"] == "NOTA_FISCAL":
                    resp = client.upload_nota_fiscal(
                        obra_id=obra_id,
                        file_path=arquivo,
                        registrar_lancamento=registrar_lancamento_notas,
                        valor=extraido.get("valor_extraido"),
                        fornecedor_nome=extraido.get("fornecedor_nome"),
                        data_emissao=extraido.get("data_emissao"),
                    )
                else:
                    resp = client.upload_documento(
                        obra_id=obra_id,
                        file_path=arquivo,
                        tipo_documento=extraido["tipo_documento"],
                        numero_documento=extraido.get("numero_documento"),
                        fornecedor_nome=extraido.get("fornecedor_nome"),
                        fornecedor_cnpj=extraido.get("fornecedor_cnpj"),
                        valor_extraido=extraido.get("valor_extraido"),
                        data_emissao=extraido.get("data_emissao"),
                        metadados=extraido.get("metadados"),
                    )
                item["status"] = "ENVIADO"
                item["documento_id"] = resp.get("id")
                item["lancamento_id"] = resp.get("lancamentoId")
            sucesso += 1
        except ApiError as exc:
            item["status"] = "ERRO_API"
            item["erro"] = str(exc)
            erros += 1
        except Exception as exc:
            item["status"] = "ERRO"
            item["erro"] = str(exc)
            erros += 1

        resultados.append(item)

    return {
        "obra_id": obra_id,
        "pasta": str(pasta),
        "total_arquivos": len(arquivos),
        "processados_com_sucesso": sucesso,
        "com_erro": erros,
        "itens": resultados,
    }


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Importação em lote de notas fiscais e documentos extras para uma obra."
    )
    parser.add_argument("--pasta", required=True, type=Path, help="Diretório com os documentos")
    parser.add_argument("--obra-id", required=True, type=int, help="ID da obra")
    parser.add_argument("--recursivo", action="store_true", help="Percorrer subpastas")
    parser.add_argument("--enviar", action="store_true", help="Envia para a API (padrão é simulação)")
    parser.add_argument("--dry-run", action="store_true", help="Apenas extrai e mostra o resumo sem enviar")
    parser.add_argument("--nao-lancar-notas", action="store_true")
    parser.add_argument("--api-url", default=DEFAULT_API_URL)
    parser.add_argument("--relatorio", type=Path, default=None, help="Salvar relatório JSON em arquivo")
    args = parser.parse_args()

    if not args.pasta.exists() or not args.pasta.is_dir():
        print(f"Erro: diretório inválido: {args.pasta}", file=sys.stderr)
        return 1

    enviar = args.enviar and not args.dry_run
    resumo = process_folder(
        pasta=args.pasta,
        obra_id=args.obra_id,
        recursivo=args.recursivo,
        enviar=enviar,
        registrar_lancamento_notas=not args.nao_lancar_notas,
        api_url=args.api_url,
    )

    output = json.dumps(resumo, ensure_ascii=False, indent=2)
    print(output)
    if args.relatorio:
        args.relatorio.write_text(output, encoding="utf-8")

    return 0 if resumo["com_erro"] == 0 else 2


if __name__ == "__main__":
    raise SystemExit(main())
