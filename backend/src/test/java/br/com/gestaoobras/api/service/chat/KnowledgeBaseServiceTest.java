package br.com.gestaoobras.api.service.chat;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KnowledgeBaseServiceTest {

    private final KnowledgeBaseService kb = new KnowledgeBaseService();

    @Test
    void indexaTodaADocumentacao() {
        assertThat(kb.totalTrechos()).isGreaterThan(30);
    }

    @Test
    void encontraSecaoCertaParaPerguntasComVariacoes() {
        assertThat(kb.buscar("não consigo excluir o centro de custo", 1).getFirst().titulo())
                .containsIgnoringCase("centro de custo");
        assertThat(kb.buscar("esqueci minha senha", 1).getFirst().titulo()).contains("Esqueci a senha");
        assertThat(kb.buscar("como instalo o aplicativo no celular", 1).getFirst().titulo()).contains("Instalar o app");
        assertThat(kb.buscar("importar NF-e XML", 1).getFirst().titulo()).containsIgnoringCase("nota fiscal");
    }

    @Test
    void naoRetornaNadaParaAssuntoForaDoEscopo() {
        assertThat(kb.buscar("qual o melhor time de futebol do campeonato", 3)).isEmpty();
    }
}
