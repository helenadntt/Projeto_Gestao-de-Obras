import tempfile
import unittest
from pathlib import Path
import sys

SCRIPTS_DIR = Path(__file__).resolve().parents[1]
if str(SCRIPTS_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPTS_DIR))

from batch_import import process_folder  # noqa: E402
from doc_extractor import extract_document  # noqa: E402
from nfe_reader import parse_nfe_xml  # noqa: E402


SAMPLE_NFE_XML = """<?xml version="1.0" encoding="UTF-8"?>
<nfeProc xmlns="http://www.portalfiscal.inf.br/nfe">
  <NFe>
    <infNFe Id="NFe35261212345678000199550010000020501000020509">
      <ide>
        <nNF>2050</nNF>
        <serie>1</serie>
        <dhEmi>2026-12-01T14:30:00-03:00</dhEmi>
      </ide>
      <emit>
        <CNPJ>12345678000199</CNPJ>
        <xNome>Aço Forte Distribuidora Ltda</xNome>
      </emit>
      <det nItem="1">
        <prod>
          <cProd>ACO50</cProd>
          <xProd>Vergalhão CA-50 10mm</xProd>
          <NCM>72142000</NCM>
          <uCom>BR</uCom>
          <qCom>80</qCom>
          <vUnCom>55.00</vUnCom>
          <vProd>4400.00</vProd>
        </prod>
      </det>
      <total>
        <ICMSTot>
          <vProd>4400.00</vProd>
          <vNF>4400.00</vNF>
          <vICMS>792.00</vICMS>
        </ICMSTot>
      </total>
    </infNFe>
  </NFe>
</nfeProc>
"""


class ScriptsExtractorsTest(unittest.TestCase):
    def test_parse_nfe_xml_extrai_cabecalho_impostos_e_itens(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            xml_path = Path(tmp) / "nfe_2050.xml"
            xml_path.write_text(SAMPLE_NFE_XML, encoding="utf-8")

            dados = parse_nfe_xml(xml_path)
            self.assertEqual(dados["numero_documento"], "2050")
            self.assertEqual(dados["fornecedor_nome"], "Aço Forte Distribuidora Ltda")
            self.assertEqual(dados["fornecedor_cnpj"], "12.345.678/0001-99")
            self.assertEqual(dados["valor_total"], 4400.00)
            self.assertEqual(dados["data_emissao"], "2026-12-01")
            self.assertEqual(dados["quantidade_itens"], 1)
            self.assertEqual(dados["impostos"]["icms"], 792.00)

    def test_extract_boleto_e_contrato_e_orcamento_csv(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_dir = Path(tmp)

            boleto = tmp_dir / "boleto_locacao.txt"
            boleto.write_text(
                "BOLETO BANCÁRIO Nº 778899\n"
                "CEDENTE: Locadora MaqObra S.A.\n"
                "CNPJ: 11.222.333/0001-44\n"
                "VENCIMENTO: 20/12/2026\n"
                "VALOR DO DOCUMENTO: R$ 1.850,50\n"
                "34191.79001 01043.510047 91020.150008 4 91230000185050\n",
                encoding="utf-8",
            )
            res_boleto = extract_document(boleto)
            self.assertEqual(res_boleto["tipo_documento"], "BOLETO")
            self.assertEqual(res_boleto["valor_extraido"], 1850.50)
            self.assertEqual(res_boleto["fornecedor_cnpj"], "11.222.333/0001-44")
            self.assertEqual(res_boleto["metadados"]["data_vencimento"], "2026-12-20")
            self.assertIn("linha_digitavel", res_boleto["metadados"])

            contrato = tmp_dir / "contrato_eletrica.txt"
            contrato.write_text(
                "CONTRATO Nº CT-2026-09\n"
                "CONTRATADA: EletroTech Instalações Ltda\n"
                "CNPJ: 55.666.777/0001-88\n"
                "DATA: 05/12/2026\n"
                "VALOR CONTRATADO: R$ 32.000,00\n",
                encoding="utf-8",
            )
            res_contrato = extract_document(contrato)
            self.assertEqual(res_contrato["tipo_documento"], "CONTRATO")
            self.assertEqual(res_contrato["valor_extraido"], 32000.00)
            self.assertEqual(res_contrato["fornecedor_nome"], "EletroTech Instalações Ltda")

            planilha = tmp_dir / "orcamento_etapa1.csv"
            planilha.write_text(
                "item;quantidade;valor_total\n"
                "Cimento CP-II;100;3800,00\n"
                "Areia Média m3;20;2400,50\n",
                encoding="utf-8",
            )
            res_csv = extract_document(planilha)
            self.assertEqual(res_csv["tipo_documento"], "ORCAMENTO")
            self.assertEqual(res_csv["valor_extraido"], 6200.50)
            self.assertEqual(res_csv["metadados"]["total_linhas"], 2)

            # Testa batch_import em modo dry-run na pasta inteira
            (tmp_dir / "nota.xml").write_text(SAMPLE_NFE_XML, encoding="utf-8")
            resumo = process_folder(tmp_dir, obra_id=1, enviar=False)
            self.assertEqual(resumo["total_arquivos"], 4)
            self.assertEqual(resumo["processados_com_sucesso"], 4)
            self.assertEqual(resumo["com_erro"], 0)


if __name__ == "__main__":
    unittest.main()
