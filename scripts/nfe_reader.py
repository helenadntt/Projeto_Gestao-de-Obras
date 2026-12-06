#!/usr/bin/env python3
"""Leitor determinístico de Notas Fiscais Eletrônicas (NF-e / NFC-e XML).

Extrai fornecedor, CNPJ, número da nota, chave de acesso, data de emissão,
impostos, lista de itens e valor total, com opção de enviar diretamente à API
para registro financeiro automático no dashboard da obra.

Uso:
    python scripts/nfe_reader.py --arquivo nota.xml --obra-id 1
    python scripts/nfe_reader.py --arquivo nota.xml --obra-id 1 --enviar
"""

from __future__ import annotations

import argparse
import json
import sys
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from api_client import DEFAULT_API_URL, GestaoObrasClient  # noqa: E402


def _strip_ns(tag: str) -> str:
    return tag.split("}", 1)[-1] if "}" in tag else tag


def _find_text(element: ET.Element | None, tag_name: str) -> str | None:
    if element is None:
        return None
    for child in element.iter():
        if _strip_ns(child.tag) == tag_name and child.text and child.text.strip():
            return child.text.strip()
    return None


def _find_element(element: ET.Element, tag_name: str) -> ET.Element | None:
    for child in element.iter():
        if _strip_ns(child.tag) == tag_name:
            return child
    return None


def _format_cnpj(raw: str | None) -> str | None:
    if not raw:
        return None
    digits = "".join(ch for ch in raw if ch.isdigit())
    if len(digits) != 14:
        return raw
    return f"{digits[:2]}.{digits[2:5]}.{digits[5:8]}/{digits[8:12]}-{digits[12:]}"


def _to_float(raw: str | None) -> float | None:
    if not raw:
        return None
    try:
        return round(float(raw.replace(",", ".")), 2)
    except ValueError:
        return None


def parse_nfe_xml(file_path: Path) -> dict[str, Any]:
    tree = ET.parse(file_path)
    root = tree.getroot()

    inf_nfe = _find_element(root, "infNFe")
    chave = None
    if inf_nfe is not None and inf_nfe.attrib.get("Id"):
        chave = inf_nfe.attrib["Id"].removeprefix("NFe").removeprefix("nfe").strip()
    if not chave:
        chave = _find_text(root, "chNFe")

    emit = _find_element(root, "emit")
    icms_tot = _find_element(root, "ICMSTot")

    dh_emi = _find_text(root, "dhEmi") or _find_text(root, "dEmi")
    data_emissao = dh_emi[:10] if dh_emi and len(dh_emi) >= 10 else None

    itens: list[dict[str, Any]] = []
    for child in root.iter():
        if _strip_ns(child.tag) == "det":
            prod = _find_element(child, "prod")
            if prod is not None:
                itens.append(
                    {
                        "codigo": _find_text(prod, "cProd"),
                        "descricao": _find_text(prod, "xProd"),
                        "ncm": _find_text(prod, "NCM"),
                        "unidade": _find_text(prod, "uCom"),
                        "quantidade": _to_float(_find_text(prod, "qCom")),
                        "valor_unitario": _to_float(_find_text(prod, "vUnCom")),
                        "valor_total": _to_float(_find_text(prod, "vProd")),
                    }
                )

    impostos = {
        "icms": _to_float(_find_text(icms_tot, "vICMS")) or 0.0,
        "ipi": _to_float(_find_text(icms_tot, "vIPI")) or 0.0,
        "pis": _to_float(_find_text(icms_tot, "vPIS")) or 0.0,
        "cofins": _to_float(_find_text(icms_tot, "vCOFINS")) or 0.0,
    }

    return {
        "arquivo": file_path.name,
        "tipo_documento": "NOTA_FISCAL",
        "numero_documento": _find_text(root, "nNF"),
        "serie": _find_text(root, "serie"),
        "chave_acesso_nfe": chave,
        "fornecedor_nome": _find_text(emit, "xNome"),
        "fornecedor_cnpj": _format_cnpj(_find_text(emit, "CNPJ")),
        "data_emissao": data_emissao,
        "valor_produtos": _to_float(_find_text(icms_tot, "vProd")),
        "valor_total": _to_float(_find_text(icms_tot, "vNF")),
        "impostos": impostos,
        "quantidade_itens": len(itens),
        "itens": itens,
    }


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Extrai dados de uma NF-e XML e opcionalmente envia para a API Gestão de Obras."
    )
    parser.add_argument("--arquivo", required=True, type=Path, help="Caminho do arquivo XML da NF-e")
    parser.add_argument("--obra-id", type=int, help="ID da obra na API (obrigatório com --enviar)")
    parser.add_argument("--api-url", default=DEFAULT_API_URL, help="URL base da API")
    parser.add_argument("--enviar", action="store_true", help="Envia o arquivo para a API")
    parser.add_argument(
        "--nao-lancar",
        action="store_true",
        help="Armazena a nota sem criar o lançamento financeiro automaticamente",
    )
    parser.add_argument("--centro-custo-id", type=int, default=None)
    parser.add_argument("--status-pagamento", default="PAGO", choices=["PAGO", "PENDENTE"])
    args = parser.parse_args()

    if not args.arquivo.exists():
        print(f"Erro: arquivo não encontrado: {args.arquivo}", file=sys.stderr)
        return 1

    dados = parse_nfe_xml(args.arquivo)
    print(json.dumps(dados, ensure_ascii=False, indent=2))

    if args.enviar:
        if not args.obra_id:
            print("Erro: informe --obra-id ao usar --enviar.", file=sys.stderr)
            return 1
        client = GestaoObrasClient(base_url=args.api_url)
        resp = client.upload_nota_fiscal(
            obra_id=args.obra_id,
            file_path=args.arquivo,
            registrar_lancamento=not args.nao_lancar,
            centro_custo_id=args.centro_custo_id,
            status_pagamento=args.status_pagamento,
        )
        print("\n--- Resposta da API ---")
        print(json.dumps(resp, ensure_ascii=False, indent=2))

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
