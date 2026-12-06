package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.support.ComUsuario;
import br.com.gestaoobras.api.domain.enums.TemaPadrao;
import br.com.gestaoobras.api.dto.configuracao.AparenciaUpdateDTO;
import br.com.gestaoobras.api.service.AparenciaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ComUsuario
class AparenciaControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AparenciaService aparenciaService;

    @AfterEach
    void restaurarPadrao() {
        aparenciaService.removerLogo();
        aparenciaService.atualizar(new AparenciaUpdateDTO("Gestão de Obras", "#EA580C", TemaPadrao.SISTEMA));
    }

    @Test
    void deveAtualizarIdentidadeVisual() throws Exception {
        var dto = new AparenciaUpdateDTO("Construtora Horizonte", "#16a34a", TemaPadrao.ESCURO);

        mockMvc.perform(put("/configuracoes/aparencia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeEmpresa", is("Construtora Horizonte")))
                .andExpect(jsonPath("$.corPrimaria", is("#16A34A")))
                .andExpect(jsonPath("$.temaPadrao", is("ESCURO")));

        mockMvc.perform(get("/configuracoes/aparencia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeEmpresa", is("Construtora Horizonte")))
                .andExpect(jsonPath("$.possuiLogo", is(false)));
    }

    @Test
    void deveRejeitarCorInvalida() throws Exception {
        var dto = new AparenciaUpdateDTO("Construtora", "verde", TemaPadrao.CLARO);

        mockMvc.perform(put("/configuracoes/aparencia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveEnviarBaixarERemoverLogo() throws Exception {
        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        byte[] png = out.toByteArray();

        mockMvc.perform(multipart("/configuracoes/aparencia/logo")
                        .file(new MockMultipartFile("arquivo", "logo.png", "image/png", png)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.possuiLogo", is(true)));

        mockMvc.perform(get("/configuracoes/aparencia/logo"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(png));

        mockMvc.perform(delete("/configuracoes/aparencia/logo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.possuiLogo", is(false)));

        mockMvc.perform(get("/configuracoes/aparencia/logo"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveRejeitarArquivoQueNaoEImagemMesmoComContentTypeDeImagem() throws Exception {
        byte[] svg = "<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>".getBytes();

        mockMvc.perform(multipart("/configuracoes/aparencia/logo")
                        .file(new MockMultipartFile("arquivo", "logo.png", "image/png", svg)))
                .andExpect(status().is4xxClientError());
    }
}
