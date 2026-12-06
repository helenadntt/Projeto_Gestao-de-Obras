/** Perguntas sugeridas conforme a página atual (contexto para quem ainda não sabe o que perguntar). */
export function sugestoesPara(pathname: string): string[] {
  if (pathname.startsWith("/obras/")) {
    return ["Como está o orçamento desta obra?", "Como importo uma nota fiscal?", "Atualizar o progresso desta obra"];
  }
  if (pathname.startsWith("/obras")) {
    return ["Quais obras estão atrasadas?", "Como cadastro uma nova obra?", "O que significa avanço defasado?"];
  }
  if (pathname.startsWith("/financeiro")) {
    return ["Quais despesas estão pendentes?", "Registrar uma despesa", "Qual a diferença entre saldo realizado e projetado?"];
  }
  if (pathname.startsWith("/centros-custo")) {
    return ["Por que não consigo excluir um centro de custo?", "Quanto gastei por centro de custo?"];
  }
  if (pathname.startsWith("/configuracoes")) {
    return ["Como troco minha senha?", "Como mudo a cor da empresa?", "Como cadastro um novo usuário?"];
  }
  return ["Resumo geral das obras", "Quais obras precisam de atenção?", "Como lançar uma despesa por voz?"];
}
