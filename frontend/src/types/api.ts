export type StatusObra =
  | "PLANEJAMENTO"
  | "EM_ANDAMENTO"
  | "PARALISADA"
  | "CONCLUIDA"
  | "CANCELADA";

export type TipoLancamento = "RECEITA" | "DESPESA";

export type StatusPagamento = "PENDENTE" | "PAGO" | "CANCELADO";

export type TipoDocumento =
  | "NOTA_FISCAL"
  | "CONTRATO"
  | "ORCAMENTO"
  | "BOLETO"
  | "ALVARA"
  | "ART_RRT"
  | "RECIBO"
  | "OUTROS";

export type StatusProcessamentoDocumento =
  | "PROCESSADO"
  | "REVISAO_PENDENTE"
  | "ERRO";

export type FormatoExportacaoDocumento =
  | "ORIGINAL"
  | "PDF"
  | "JPG"
  | "JPEG"
  | "PNG";

export interface DocumentoObraResponse {
  id: number;
  obraId: number;
  obraNome: string;
  lancamentoId?: number;
  tipoDocumento: TipoDocumento;
  nomeOriginal: string;
  mimeType: string;
  tamanhoBytes: number;
  numeroDocumento?: string;
  chaveAcessoNfe?: string;
  fornecedorNome?: string;
  fornecedorCnpj?: string;
  valorExtraido?: number;
  dataEmissao?: string;
  metadadosJson?: string;
  statusProcessamento: StatusProcessamentoDocumento;
  visivelCliente: boolean;
  downloadUrl: string;
  createdAt: string;
  updatedAt: string;
}

export interface RegistrarLancamentoDocumentoRequest {
  centroCustoId?: number | null;
  descricao: string;
  tipo?: TipoLancamento;
  valor: number;
  dataCompetencia: string;
  statusPagamento?: StatusPagamento;
  dataPagamento?: string | null;
  observacoes?: string;
}

export type AcaoVoz =
  | "CRIAR_LANCAMENTO"
  | "ATUALIZAR_PROGRESSO_OBRA"
  | "DESCONHECIDO";

export interface ComandoVozRequest {
  transcricao: string;
  obraIdPadrao?: number | null;
  executarAutomaticamente: boolean;
}

export interface ComandoVozInterpretadoResponse {
  acao: AcaoVoz;
  transcricaoOriginal: string;
  obraId?: number;
  obraNome?: string;
  centroCustoId?: number;
  centroCustoNome?: string;
  tipoLancamento?: TipoLancamento;
  valor?: number;
  descricao?: string;
  dataCompetencia?: string;
  statusPagamento?: StatusPagamento;
  statusObra?: StatusObra;
  progressoPercentual?: number;
  fonteInterpretacao: string;
  executado: boolean;
  registroCriadoId?: number;
  mensagemResumo: string;
}

export type FormatoRelatorioCliente = "PDF" | "JPG" | "PNG" | "CSV";

export interface CategoriaClienteItem {
  categoria: string;
  percentualDoGasto: number;
  valorExecutado?: number;
}

export interface RelatorioClienteObraResponse {
  obraId: number;
  nomeObra: string;
  cliente?: string;
  endereco: string;
  responsavelTecnico: string;
  status: StatusObra;
  progressoPercentual: number;
  dataInicio: string;
  previsaoFim: string;
  dataConclusao?: string;
  diasRestantes: number;
  valoresAbsolutosOcultos: boolean;
  orcamentoPrevisto?: number;
  totalExecutado?: number;
  saldoOrcamento?: number;
  percentualOrcamentoExecutado: number;
  distribuicaoPorCategoria: CategoriaClienteItem[];
  dataGeracao: string;
}

export interface PageMeta {
  size: number;
  number: number;
  totalElements: number;
  totalPages: number;
}

export interface PageResponse<T> {
  content: T[];
  page: PageMeta;
}

export interface FieldErrorItem {
  field: string;
  message: string;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors?: FieldErrorItem[];
}

export interface ObraResponse {
  id: number;
  nome: string;
  descricao?: string;
  cliente?: string;
  endereco: string;
  responsavel: string;
  orcamentoPrevisto: number;
  dataInicio: string;
  previsaoFim: string;
  dataConclusao?: string;
  status: StatusObra;
  progressoPercentual: number;
  atrasada: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface ObraRequest {
  nome: string;
  descricao?: string;
  cliente?: string;
  endereco: string;
  responsavel: string;
  orcamentoPrevisto: number;
  dataInicio: string;
  previsaoFim: string;
  dataConclusao?: string | null;
  status?: StatusObra;
  progressoPercentual?: number;
}

export interface ObraStatusUpdateRequest {
  status: StatusObra;
  progressoPercentual?: number;
  dataConclusao?: string | null;
}

export interface GastoPorCentroCusto {
  centroCustoId: number | null;
  centroCustoNome: string;
  totalValor: number;
  quantidadeLancamentos: number;
}

export interface ResumoFinanceiroObra {
  obraId: number;
  nomeObra: string;
  orcamentoPrevisto: number;
  totalReceitasPagas: number;
  totalReceitasPendentes: number;
  totalDespesasPagas: number;
  totalDespesasPendentes: number;
  saldoRealizado: number;
  saldoProjetado: number;
  orcamentoDisponivel: number;
  percentualOrcamentoUtilizado: number;
  orcamentoExcedido: boolean;
  quantidadeLancamentos: number;
  despesasPorCentroCusto: GastoPorCentroCusto[];
}

export interface ObraDetalheResponse {
  obra: ObraResponse;
  diasRestantes: number;
  resumoFinanceiro: ResumoFinanceiroObra;
}

export interface CentroCustoResponse {
  id: number;
  nome: string;
  descricao?: string;
  ativo: boolean;
  createdAt: string;
}

export interface CentroCustoRequest {
  nome: string;
  descricao?: string;
  ativo?: boolean;
}

export interface LancamentoResponse {
  id: number;
  obraId: number;
  obraNome: string;
  centroCustoId?: number;
  centroCustoNome?: string;
  descricao: string;
  tipo: TipoLancamento;
  valor: number;
  dataCompetencia: string;
  dataPagamento?: string;
  statusPagamento: StatusPagamento;
  comprovanteUrl?: string;
  observacoes?: string;
  createdAt: string;
  updatedAt: string;
}

export interface LancamentoRequest {
  obraId: number;
  centroCustoId?: number | null;
  descricao: string;
  tipo: TipoLancamento;
  valor: number;
  dataCompetencia: string;
  dataPagamento?: string | null;
  statusPagamento?: StatusPagamento;
  comprovanteUrl?: string;
  observacoes?: string;
}

export interface LancamentoPagamentoUpdateRequest {
  statusPagamento: StatusPagamento;
  dataPagamento?: string | null;
}

export type SeveridadeAlerta = "CRITICO" | "ATENCAO";

export type TipoAlerta =
  | "PRAZO_VENCIDO"
  | "ORCAMENTO_ESTOURADO"
  | "PRAZO_PROXIMO"
  | "ORCAMENTO_EM_RISCO"
  | "AVANCO_DEFASADO";

export interface AlertaObra {
  obraId: number;
  obraNome: string;
  status: StatusObra;
  atrasada: boolean;
  orcamentoExcedido: boolean;
  percentualOrcamentoUtilizado: number;
  previsaoFim: string;
  prazoProximo: boolean;
  orcamentoEmRisco: boolean;
  avancoDefasado: boolean;
  severidade: SeveridadeAlerta;
  tipos: TipoAlerta[];
}

export interface FluxoMensal {
  /** "yyyy-MM" */
  mes: string;
  receitas: number;
  despesas: number;
}

export interface DashboardResumoResponse {
  totalObras: number;
  obrasPorStatus: Record<StatusObra, number>;
  progressoMedioObras: number;
  orcamentoTotalPrevisto: number;
  totalReceitasPagas: number;
  totalReceitasPendentes: number;
  totalDespesasPagas: number;
  totalDespesasPendentes: number;
  saldoRealizadoGeral: number;
  saldoProjetadoGeral: number;
  despesasPorCentroCusto: GastoPorCentroCusto[];
  alertasObras: AlertaObra[];
  fluxoMensal: FluxoMensal[];
}

// ---------------------------------------------------------------------------
// Autenticação, usuários e aparência
// ---------------------------------------------------------------------------

export type PerfilUsuario = "ADMIN" | "USUARIO";

export interface Usuario {
  id: number;
  nome: string;
  email: string;
  perfil: PerfilUsuario;
  ativo: boolean;
  ultimoLoginEm?: string;
}

export interface LoginResponse {
  token: string;
  expiraEm: string;
  usuario: Usuario;
}

export interface UsuarioCreateRequest {
  nome: string;
  email: string;
  senha: string;
  perfil: PerfilUsuario;
}

export interface UsuarioUpdateRequest {
  nome: string;
  perfil: PerfilUsuario;
  ativo: boolean;
  novaSenha?: string;
}

export type TemaPadrao = "CLARO" | "ESCURO" | "SISTEMA";

export interface Aparencia {
  nomeEmpresa: string;
  corPrimaria: string;
  temaPadrao: TemaPadrao;
  possuiLogo: boolean;
  logoVersao: number;
}

export interface AparenciaUpdateRequest {
  nomeEmpresa: string;
  corPrimaria: string;
  temaPadrao: TemaPadrao;
}

// ---------------------------------------------------------------------------
// Assistente virtual
// ---------------------------------------------------------------------------

export type StatusAcaoChat =
  | "PENDENTE"
  | "EXECUTANDO"
  | "EXECUTADA"
  | "CANCELADA"
  | "FALHOU"
  | "EXPIRADA";

export interface ChatAcao {
  id: number;
  ferramenta: string;
  titulo: string;
  resumo: string;
  status: StatusAcaoChat;
  resultado?: string;
  erro?: string;
  expiraEm: string;
}

export interface ChatAcaoCliente {
  tipo: "NAVEGAR";
  rota: string;
  rotulo: string;
}

export interface ChatMensagem {
  id: number;
  papel: "USUARIO" | "ASSISTENTE";
  conteudo: string;
  acoes: ChatAcao[];
  acoesCliente: ChatAcaoCliente[];
  fontes: string[];
  criadaEm: string;
}

export interface ChatConversa {
  id: number;
  titulo: string;
  mensagens: ChatMensagem[];
}

export interface ChatResposta {
  conversaId: number;
  mensagem: ChatMensagem;
  iaDisponivel: boolean;
}

export interface ChatStatus {
  iaDisponivel: boolean;
  provedor?: string;
}
