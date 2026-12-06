import sys
import unittest
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

import api_client  # noqa: E402
from api_client import ApiError, GestaoObrasClient  # noqa: E402


class ApiClientAuthTest(unittest.TestCase):
    def test_sem_credenciais_falha_com_mensagem_clara(self):
        with mock.patch.dict("os.environ", {}, clear=True):
            client = GestaoObrasClient("http://api.local/api")
            with self.assertRaises(ApiError) as ctx:
                client.listar_obras()
        self.assertEqual(ctx.exception.status_code, 401)
        self.assertIn("GESTAO_OBRAS_TOKEN", ctx.exception.message)

    def test_faz_login_uma_vez_e_envia_bearer_nas_chamadas(self):
        chamadas = []

        class Resp:
            def __init__(self, data):
                import json

                self.ok = True
                self.status_code = 200
                self.text = json.dumps(data)
                self._data = data

            def json(self):
                return self._data

        def fake_request(method, url, json=None, headers=None, timeout=None):
            chamadas.append((method, url, dict(headers or {})))
            if url.endswith("/auth/login"):
                return Resp({"token": "tok-123", "expiraEm": "2099-01-01T00:00:00Z"})
            return Resp({"content": [{"id": 1}]})

        fake_requests = mock.Mock()
        fake_requests.request.side_effect = fake_request
        with mock.patch.object(api_client, "requests", fake_requests):
            client = GestaoObrasClient("http://api.local/api", email="u@x.com", senha="segredo-123")
            self.assertEqual(client.listar_obras(), [{"id": 1}])
            client.listar_obras()

        logins = [c for c in chamadas if c[1].endswith("/auth/login")]
        self.assertEqual(len(logins), 1)
        self.assertNotIn("Authorization", logins[0][2])
        self.assertEqual(chamadas[-1][2]["Authorization"], "Bearer tok-123")


if __name__ == "__main__":
    unittest.main()
