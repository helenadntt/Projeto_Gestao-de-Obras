package br.com.gestaoobras.api.service.chat;

import br.com.gestaoobras.api.ai.AiMensagem;
import br.com.gestaoobras.api.domain.entity.ChatAcao;
import br.com.gestaoobras.api.domain.entity.ChatConversa;
import br.com.gestaoobras.api.domain.entity.ChatMensagem;
import br.com.gestaoobras.api.domain.enums.PapelMensagemChat;
import br.com.gestaoobras.api.domain.enums.StatusAcaoChat;
import br.com.gestaoobras.api.dto.chat.AcaoClienteDTO;
import br.com.gestaoobras.api.dto.chat.ChatAcaoDTO;
import br.com.gestaoobras.api.dto.chat.ChatConversaDTO;
import br.com.gestaoobras.api.dto.chat.ChatMensagemDTO;
import br.com.gestaoobras.api.exception.ResourceNotFoundException;
import br.com.gestaoobras.api.repository.ChatAcaoRepository;
import br.com.gestaoobras.api.repository.ChatConversaRepository;
import br.com.gestaoobras.api.repository.ChatMensagemRepository;
import br.com.gestaoobras.api.repository.UsuarioRepository;
import br.com.gestaoobras.api.service.chat.tools.FerramentaAcao;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Operações de banco do assistente em transações curtas. O orquestrador ({@link ChatService}) não abre
 * transação, para não segurar conexões do pool durante a chamada (lenta) ao provedor de IA.
 * Todas as consultas filtram pelo usuário dono: um usuário nunca lê nem altera a conversa de outro.
 */
@Component
@RequiredArgsConstructor
public class ChatPersistencia {

    static final Duration VALIDADE_ACAO = Duration.ofMinutes(15);

    private final ChatConversaRepository conversaRepository;
    private final ChatMensagemRepository mensagemRepository;
    private final ChatAcaoRepository acaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public record Metadados(List<Long> acoesIds, List<AcaoClienteDTO> acoesCliente, List<String> fontes,
                            List<String> ferramentas, String provedor) {
        public static Metadados vazio() {
            return new Metadados(List.of(), List.of(), List.of(), List.of(), null);
        }
    }

    @Transactional
    public Long obterOuCriarConversa(Long conversaId, Long usuarioId, String primeiraMensagem) {
        if (conversaId != null) {
            ChatConversa c = carregarConversa(conversaId, usuarioId);
            c.setUpdatedAt(OffsetDateTime.now(clock));
            return c.getId();
        }
        ChatConversa nova = new ChatConversa();
        nova.setUsuario(usuarioRepository.getReferenceById(usuarioId));
        String titulo = primeiraMensagem.strip().replaceAll("\\s+", " ");
        nova.setTitulo(titulo.length() > 80 ? titulo.substring(0, 77) + "..." : titulo);
        return conversaRepository.save(nova).getId();
    }

    @Transactional(readOnly = true)
    public List<AiMensagem> historico(Long conversaId, int limite) {
        List<ChatMensagem> recentes = new ArrayList<>(mensagemRepository.findRecentes(conversaId, PageRequest.of(0, limite)));
        Collections.reverse(recentes);
        return recentes.stream()
                .map(m -> new AiMensagem(m.getPapel() == PapelMensagemChat.USUARIO
                        ? AiMensagem.Papel.USUARIO : AiMensagem.Papel.ASSISTENTE, m.getConteudo()))
                .toList();
    }

    @Transactional
    public ChatMensagemDTO salvarMensagem(Long conversaId, PapelMensagemChat papel, String conteudo, Metadados meta) {
        ChatMensagem m = new ChatMensagem();
        m.setConversa(conversaRepository.getReferenceById(conversaId));
        m.setPapel(papel);
        m.setConteudo(conteudo);
        m.setMetadadosJson(meta == null ? null : escrever(meta));
        return paraDto(mensagemRepository.save(m));
    }

    @Transactional
    public ChatAcao criarAcao(Long conversaId, Long usuarioId, String ferramenta, FerramentaAcao.AcaoPreparada prep) {
        ChatAcao a = new ChatAcao();
        a.setConversa(conversaRepository.getReferenceById(conversaId));
        a.setUsuarioId(usuarioId);
        a.setFerramenta(ferramenta);
        a.setTitulo(prep.titulo());
        a.setResumo(prep.resumo());
        a.setArgumentosJson(prep.argumentos().toString());
        a.setStatus(StatusAcaoChat.PENDENTE);
        a.setExpiraEm(OffsetDateTime.now(clock).plus(VALIDADE_ACAO));
        return acaoRepository.save(a);
    }

    @Transactional(readOnly = true)
    public ChatAcao carregarAcao(Long id, Long usuarioId) {
        ChatAcao a = acaoRepository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Ação não encontrada."));
        a.getConversa().getId(); // inicializa o id da conversa fora da sessão
        return a;
    }

    @Transactional
    public boolean transicionar(Long id, Long usuarioId, StatusAcaoChat esperado, StatusAcaoChat novo) {
        return acaoRepository.transicionar(id, usuarioId, esperado, novo) == 1;
    }

    @Transactional
    public ChatAcaoDTO finalizarAcao(Long id, StatusAcaoChat status, String resultado, String erro) {
        ChatAcao a = acaoRepository.findById(id).orElseThrow();
        a.setStatus(status);
        a.setResultado(resultado);
        a.setErro(erro);
        a.setExecutadaEm(OffsetDateTime.now(ZoneOffset.UTC));
        return ChatAcaoDTO.de(a);
    }

    @Transactional(readOnly = true)
    public ChatConversaDTO conversaMaisRecente(Long usuarioId, int limiteMensagens) {
        return conversaRepository.findFirstByUsuarioIdOrderByUpdatedAtDesc(usuarioId)
                .map(c -> {
                    List<ChatMensagem> msgs = new ArrayList<>(
                            mensagemRepository.findRecentes(c.getId(), PageRequest.of(0, limiteMensagens)));
                    Collections.reverse(msgs);
                    return new ChatConversaDTO(c.getId(), c.getTitulo(), msgs.stream().map(this::paraDto).toList());
                })
                .orElse(null);
    }

    @Transactional
    public void excluirConversa(Long conversaId, Long usuarioId) {
        conversaRepository.delete(carregarConversa(conversaId, usuarioId));
    }

    private ChatConversa carregarConversa(Long conversaId, Long usuarioId) {
        return conversaRepository.findByIdAndUsuarioId(conversaId, usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversa não encontrada."));
    }

    private ChatMensagemDTO paraDto(ChatMensagem m) {
        Metadados meta = ler(m.getMetadadosJson());
        List<ChatAcaoDTO> acoes = List.of();
        if (!meta.acoesIds().isEmpty()) {
            Map<Long, ChatAcao> porId = acaoRepository.findByIdIn(meta.acoesIds()).stream()
                    .collect(Collectors.toMap(ChatAcao::getId, Function.identity()));
            OffsetDateTime agora = OffsetDateTime.now(clock);
            acoes = meta.acoesIds().stream().map(porId::get).filter(a -> a != null).map(a -> {
                ChatAcaoDTO dto = ChatAcaoDTO.de(a);
                // Exibe como expirada sem precisar de job de limpeza; a confirmação também verifica a validade.
                if (a.getStatus() == StatusAcaoChat.PENDENTE && a.getExpiraEm().isBefore(agora)) {
                    return new ChatAcaoDTO(dto.id(), dto.ferramenta(), dto.titulo(), dto.resumo(),
                            StatusAcaoChat.EXPIRADA, null, null, dto.expiraEm());
                }
                return dto;
            }).toList();
        }
        return new ChatMensagemDTO(m.getId(), m.getPapel(), m.getConteudo(), acoes,
                meta.acoesCliente(), meta.fontes(), m.getCreatedAt());
    }

    private String escrever(Metadados meta) {
        try {
            return objectMapper.writeValueAsString(meta);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private Metadados ler(String json) {
        if (json == null || json.isBlank()) {
            return Metadados.vazio();
        }
        try {
            Metadados m = objectMapper.readValue(json, Metadados.class);
            return new Metadados(
                    m.acoesIds() == null ? List.of() : m.acoesIds(),
                    m.acoesCliente() == null ? List.of() : m.acoesCliente(),
                    m.fontes() == null ? List.of() : m.fontes(),
                    m.ferramentas() == null ? List.of() : m.ferramentas(),
                    m.provedor());
        } catch (JsonProcessingException ex) {
            return Metadados.vazio();
        }
    }
}
