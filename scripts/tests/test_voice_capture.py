import unittest
from unittest.mock import patch
from pathlib import Path
import sys

SCRIPTS_DIR = Path(__file__).resolve().parents[1]
if str(SCRIPTS_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPTS_DIR))

import voice_capture  # noqa: E402


class VoiceCaptureTest(unittest.TestCase):
    def test_enviar_comando_voz_monta_payload_correto(self) -> None:
        fake_response = {
            "acao": "CRIAR_LANCAMENTO",
            "valor": 2400.0,
            "executado": True,
            "registroCriadoId": 42,
        }
        with patch.object(voice_capture.GestaoObrasClient, "post_json", return_value=fake_response) as mock_post:
            res = voice_capture.enviar_comando_voz(
                transcricao="Despesa de 2400 reais de cimento pago hoje",
                obra_id_padrao=1,
                executar=True,
                api_url="http://localhost:8080/api",
            )
            self.assertEqual(res["registroCriadoId"], 42)
            mock_post.assert_called_once_with(
                "/voz/interpretar",
                {
                    "transcricao": "Despesa de 2400 reais de cimento pago hoje",
                    "executarAutomaticamente": True,
                    "obraIdPadrao": 1,
                },
            )


if __name__ == "__main__":
    unittest.main()
