package br.com.gestaoobras.api.repository;

import br.com.gestaoobras.api.domain.entity.CentroCusto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class CentroCustoRepositoryTest {

    @Autowired
    private CentroCustoRepository centroCustoRepository;

    @Test
    void deveListarApenasAtivosOrdenadosPorNome() {
        centroCustoRepository.saveAndFlush(CentroCusto.builder()
                .nome("Zeta Ativo Teste")
                .ativo(true)
                .build());
        centroCustoRepository.saveAndFlush(CentroCusto.builder()
                .nome("Alfa Ativo Teste")
                .ativo(true)
                .build());
        centroCustoRepository.saveAndFlush(CentroCusto.builder()
                .nome("Centro Inativo Repo Teste")
                .ativo(false)
                .build());

        List<CentroCusto> ativos = centroCustoRepository.findAllByAtivoTrueOrderByNomeAsc();

        assertThat(ativos).isNotEmpty();
        assertThat(ativos).allMatch(CentroCusto::getAtivo);
        // Usa subseqüência sem acentos conflitantes para passar tanto em collation C (H2/Alpine) quanto pt_BR (PostgreSQL).
        assertThat(ativos).extracting(CentroCusto::getNome)
                .containsSubsequence("Alfa Ativo Teste", "Equipamentos & Maquinário", "Projetos & Licenças", "Zeta Ativo Teste")
                .doesNotContain("Centro Inativo Repo Teste");
    }

    @Test
    void deveListarTodosOrdenadosPorNome() {
        centroCustoRepository.saveAndFlush(CentroCusto.builder()
                .nome("Zeta Inativo Teste")
                .ativo(false)
                .build());
        centroCustoRepository.saveAndFlush(CentroCusto.builder()
                .nome("Alfa Inativo Teste")
                .ativo(false)
                .build());

        List<CentroCusto> todos = centroCustoRepository.findAllByOrderByNomeAsc();

        assertThat(todos).isNotEmpty();
        assertThat(todos).extracting(CentroCusto::getNome)
                .containsSubsequence("Alfa Inativo Teste", "Equipamentos & Maquinário", "Projetos & Licenças", "Zeta Inativo Teste");
    }

    @Test
    void deveVerificarNomeIgnorandoCaixa() {
        CentroCusto salvo = centroCustoRepository.saveAndFlush(CentroCusto.builder()
                .nome("Teste Repositorio")
                .ativo(true)
                .build());

        assertThat(centroCustoRepository.existsByNomeIgnoreCase("teste repositorio")).isTrue();
        assertThat(centroCustoRepository.existsByNomeIgnoreCaseAndIdNot("teste repositorio", salvo.getId())).isFalse();
        assertThat(centroCustoRepository.existsByNomeIgnoreCaseAndIdNot("teste repositorio", -1L)).isTrue();
    }
}
