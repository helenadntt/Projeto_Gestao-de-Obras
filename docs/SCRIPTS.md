# 🤖 Guia de Scripts Python (Notas Fiscais, Documentos Extras e Voz)

A pasta `scripts/` reúne utilitários em Python 3.11+ para automatizar a leitura de documentos e captura de voz fora do navegador, enviando tudo diretamente para a API do **Gestão de Obras**.

---

## 1. Instalação (opcional — funções básicas funcionam sem pacotes externos)

```bash
cd scripts
pip install -r requirements.txt
```

Variáveis de ambiente opcionais:
- `GESTAO_OBRAS_API_URL` — URL da API (padrão: `http://localhost:8080/api`)
- `GEMINI_API_KEY` — opcional; habilita OCR/transcrição via Gemini API para fotos escaneadas e áudios de WhatsApp (`.ogg`/`.mp3`).

---

## 2. Leitor de Nota Fiscal XML (`nfe_reader.py`)

Extrai cabeçalho, fornecedor, CNPJ, chave NF-e, impostos e itens:

```bash
# Apenas visualizar JSON extraído
python scripts/nfe_reader.py --arquivo ./nota_1042.xml

# Enviar para a obra #1 e registrar/descontar automaticamente no dashboard
python scripts/nfe_reader.py --arquivo ./nota_1042.xml --obra-id 1 --enviar
```

---

## 3. Leitor de Documentos Extras (`doc_extractor.py`)

Suporta **contratos, boletos, alvarás, ARTs/RRTs, recibos e planilhas (CSV/XLSX)** em PDF, texto, planilha ou imagem:

```bash
# Extrair dados de um boleto PDF ou contrato
python scripts/doc_extractor.py --arquivo ./boleto_locacao.pdf

# Extrair planilha de orçamento CSV/XLSX e armazenar na obra #1
python scripts/doc_extractor.py --arquivo ./orcamento_etapa1.csv --obra-id 1 --enviar

# Forçar tipo específico e criar despesa pendente automaticamente
python scripts/doc_extractor.py --arquivo ./boleto.pdf --obra-id 1 --tipo BOLETO --enviar --registrar-lancamento
```

---

## 4. Importação em Lote de uma Pasta (`batch_import.py`)

Classifica e importa todos os arquivos de uma pasta de uma só vez:

```bash
# Simulação (dry-run) salvando relatório JSON
python scripts/batch_import.py --pasta ./docs_obra_1 --obra-id 1 --dry-run --relatorio resumo.json

# Importação real para a API (incluindo subpastas)
python scripts/batch_import.py --pasta ./docs_obra_1 --obra-id 1 --recursivo --enviar
```

---

## 5. Captura de Voz do Usuário (`voice_capture.py`)

Aceita microfone ao vivo, arquivo de áudio (ex.: áudio do WhatsApp `.ogg`/`.mp3`/`.wav`) ou texto:

```bash
# Teste direto com texto
python scripts/voice_capture.py --texto "Despesa de 1500 reais de cimento na obra Residencial pago hoje" --executar

# Transcrever áudio de WhatsApp e registrar na obra #1
python scripts/voice_capture.py --audio ./audio_mestre_obra.ogg --obra-id 1 --executar

# Gravar 6 segundos direto do microfone (requer sounddevice + soundfile + faster-whisper ou SpeechRecognition)
python scripts/voice_capture.py --microfone --duracao 6 --obra-id 1 --executar
```

---

## 6. Testes Automatizados dos Scripts

```bash
python -m unittest discover -s scripts/tests -v
```

---

## 🔐 Autenticação dos scripts (v3.0)

A API passou a exigir login. Antes de usar `--enviar`, defina **uma** das opções:

```bash
# Opção A — usuário dedicado aos scripts (recomendado: perfil USUARIO)
export GESTAO_OBRAS_EMAIL="scripts@suaempresa.com.br"
export GESTAO_OBRAS_SENHA="senha-do-usuario"

# Opção B — token já emitido (expira conforme JWT_VALIDADE)
export GESTAO_OBRAS_TOKEN="eyJ..."
```

```powershell
$env:GESTAO_OBRAS_EMAIL="scripts@suaempresa.com.br"; $env:GESTAO_OBRAS_SENHA="senha-do-usuario"
```

O cliente faz o login uma vez e reutiliza o token. Sem credenciais, os comandos que enviam dados param com uma mensagem explicando o que configurar; os modos `--dry-run`/leitura local continuam funcionando sem API.

