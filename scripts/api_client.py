"""Cliente HTTP leve para comunicação dos scripts com a API Gestão de Obras.

Usa `requests` quando disponível e faz fallback automático para `urllib`
da biblioteca padrão do Python, funcionando mesmo em ambientes mínimos.
"""

from __future__ import annotations

import json
import mimetypes
import os
import uuid
from pathlib import Path
from typing import Any
from urllib import error as urllib_error
from urllib import parse as urllib_parse
from urllib import request as urllib_request

try:
    import requests  # type: ignore
except ImportError:
    requests = None

DEFAULT_API_URL = os.getenv("GESTAO_OBRAS_API_URL", "http://localhost:8080/api").rstrip("/")

# A API exige autenticação JWT. Informe um token pronto (GESTAO_OBRAS_TOKEN) ou e-mail e senha de um
# usuário (GESTAO_OBRAS_EMAIL / GESTAO_OBRAS_SENHA); o login é feito automaticamente na primeira chamada.
# Prefira um usuário dedicado aos scripts, com perfil USUARIO.
ENV_TOKEN = "GESTAO_OBRAS_TOKEN"
ENV_EMAIL = "GESTAO_OBRAS_EMAIL"
ENV_SENHA = "GESTAO_OBRAS_SENHA"


class ApiError(RuntimeError):
    def __init__(self, status_code: int, message: str) -> None:
        super().__init__(f"HTTP {status_code}: {message}")
        self.status_code = status_code
        self.message = message


class GestaoObrasClient:
    def __init__(
        self,
        base_url: str = DEFAULT_API_URL,
        timeout: int = 30,
        token: str | None = None,
        email: str | None = None,
        senha: str | None = None,
    ) -> None:
        self.base_url = base_url.rstrip("/")
        self.timeout = timeout
        self._token = token or os.getenv(ENV_TOKEN) or None
        self._email = email or os.getenv(ENV_EMAIL)
        self._senha = senha or os.getenv(ENV_SENHA)

    def _auth_headers(self) -> dict[str, str]:
        if not self._token and self._email and self._senha:
            resposta = self._request_json(
                "POST", "/auth/login", {"email": self._email, "senha": self._senha}, autenticar=False
            )
            self._token = resposta["token"]
        if not self._token:
            raise ApiError(
                401,
                f"Credenciais ausentes: defina {ENV_TOKEN} ou {ENV_EMAIL} e {ENV_SENHA}.",
            )
        return {"Authorization": f"Bearer {self._token}"}

    def listar_obras(self, size: int = 100) -> list[dict[str, Any]]:
        data = self._request_json("GET", f"/obras?size={size}")
        return data.get("content", []) if isinstance(data, dict) else []

    def listar_centros_custo(self, apenas_ativos: bool = True) -> list[dict[str, Any]]:
        data = self._request_json(
            "GET", f"/centros-custo?apenasAtivos={'true' if apenas_ativos else 'false'}"
        )
        return data if isinstance(data, list) else []

    def upload_nota_fiscal(
        self,
        obra_id: int,
        file_path: Path,
        registrar_lancamento: bool = True,
        centro_custo_id: int | None = None,
        status_pagamento: str = "PAGO",
        valor: float | None = None,
        descricao: str | None = None,
        fornecedor_nome: str | None = None,
        data_emissao: str | None = None,
        visivel_cliente: bool = False,
    ) -> dict[str, Any]:
        params: dict[str, Any] = {
            "registrarLancamento": str(registrar_lancamento).lower(),
            "statusPagamento": status_pagamento,
            "visivelCliente": str(visivel_cliente).lower(),
        }
        if centro_custo_id is not None:
            params["centroCustoId"] = centro_custo_id
        if valor is not None:
            params["valor"] = f"{valor:.2f}"
        if descricao:
            params["descricao"] = descricao
        if fornecedor_nome:
            params["fornecedorNome"] = fornecedor_nome
        if data_emissao:
            params["dataEmissao"] = data_emissao

        return self._post_multipart(
            f"/obras/{obra_id}/documentos/nota-fiscal", file_path, params
        )

    def upload_documento(
        self,
        obra_id: int,
        file_path: Path,
        tipo_documento: str = "OUTROS",
        numero_documento: str | None = None,
        fornecedor_nome: str | None = None,
        fornecedor_cnpj: str | None = None,
        valor_extraido: float | None = None,
        data_emissao: str | None = None,
        metadados: dict[str, Any] | None = None,
        visivel_cliente: bool = False,
        registrar_lancamento: bool = False,
        centro_custo_id: int | None = None,
    ) -> dict[str, Any]:
        params: dict[str, Any] = {
            "tipoDocumento": tipo_documento,
            "visivelCliente": str(visivel_cliente).lower(),
            "registrarLancamento": str(registrar_lancamento).lower(),
        }
        if numero_documento:
            params["numeroDocumento"] = numero_documento
        if fornecedor_nome:
            params["fornecedorNome"] = fornecedor_nome
        if fornecedor_cnpj:
            params["fornecedorCnpj"] = fornecedor_cnpj
        if valor_extraido is not None:
            params["valorExtraido"] = f"{valor_extraido:.2f}"
        if data_emissao:
            params["dataEmissao"] = data_emissao
        if metadados is not None:
            params["metadadosJson"] = json.dumps(metadados, ensure_ascii=False)
        if centro_custo_id is not None:
            params["centroCustoId"] = centro_custo_id

        return self._post_multipart(f"/obras/{obra_id}/documentos", file_path, params)

    def post_json(self, path: str, payload: dict[str, Any]) -> dict[str, Any]:
        return self._request_json("POST", path, payload)

    def patch_json(self, path: str, payload: dict[str, Any]) -> dict[str, Any]:
        return self._request_json("PATCH", path, payload)

    def _request_json(
        self,
        method: str,
        path: str,
        payload: dict[str, Any] | None = None,
        autenticar: bool = True,
    ) -> Any:
        url = f"{self.base_url}{path}"
        auth = self._auth_headers() if autenticar else {}
        if requests is not None:
            resp = requests.request(
                method, url, json=payload, headers=auth, timeout=self.timeout
            )
            if not resp.ok:
                raise ApiError(resp.status_code, _extract_error_msg(resp.text))
            return resp.json() if resp.text else None

        body = json.dumps(payload).encode("utf-8") if payload is not None else None
        headers = {"Content-Type": "application/json"} if body is not None else {}
        headers.update(auth)
        req = urllib_request.Request(url, data=body, headers=headers, method=method)
        try:
            with urllib_request.urlopen(req, timeout=self.timeout) as resp:
                raw = resp.read().decode("utf-8")
                return json.loads(raw) if raw else None
        except urllib_error.HTTPError as exc:
            err_body = exc.read().decode("utf-8", errors="ignore")
            raise ApiError(exc.code, _extract_error_msg(err_body)) from exc

    def _post_multipart(
        self, path: str, file_path: Path, params: dict[str, Any]
    ) -> dict[str, Any]:
        mime_type = mimetypes.guess_type(file_path.name)[0] or "application/octet-stream"
        auth = self._auth_headers()
        query = urllib_parse.urlencode(params)
        url = f"{self.base_url}{path}?{query}" if query else f"{self.base_url}{path}"

        if requests is not None:
            with file_path.open("rb") as fh:
                resp = requests.post(
                    url,
                    files={"arquivo": (file_path.name, fh, mime_type)},
                    headers=auth,
                    timeout=self.timeout,
                )
            if not resp.ok:
                raise ApiError(resp.status_code, _extract_error_msg(resp.text))
            return resp.json()

        boundary = f"----GestaoObrasBoundary{uuid.uuid4().hex}"
        file_bytes = file_path.read_bytes()
        body = (
            f"--{boundary}\r\n"
            f'Content-Disposition: form-data; name="arquivo"; filename="{file_path.name}"\r\n'
            f"Content-Type: {mime_type}\r\n\r\n"
        ).encode("utf-8") + file_bytes + f"\r\n--{boundary}--\r\n".encode("utf-8")

        req = urllib_request.Request(
            url,
            data=body,
            headers={"Content-Type": f"multipart/form-data; boundary={boundary}", **auth},
            method="POST",
        )
        try:
            with urllib_request.urlopen(req, timeout=self.timeout) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except urllib_error.HTTPError as exc:
            err_body = exc.read().decode("utf-8", errors="ignore")
            raise ApiError(exc.code, _extract_error_msg(err_body)) from exc


def _extract_error_msg(raw: str) -> str:
    try:
        parsed = json.loads(raw)
        if isinstance(parsed, dict) and parsed.get("message"):
            return str(parsed["message"])
    except Exception:
        pass
    return raw.strip() or "Erro desconhecido na API"
