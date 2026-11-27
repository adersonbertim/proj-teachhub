package teachhub.com.TeachHub.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import teachhub.com.TeachHub.model.curso.*;
import teachhub.com.TeachHub.model.usuarios.Usuario;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CursoPessoalService {
    private static final long INTERVALO_PESQUISA_SEGUNDOS = 10;
    private final CursoPessoalRepository repository;
    private final YoutubeService youtubeService;
    private final Map<Long, Instant> ultimasPesquisas = new ConcurrentHashMap<>();

    public CursoPessoalService(CursoPessoalRepository repository, YoutubeService youtubeService) {
        this.repository = repository;
        this.youtubeService = youtubeService;
    }

    public List<ResultadoYoutubeDTO> pesquisar(String termo, Usuario usuario) {
        if (termo == null || termo.isBlank()) {
            throw new IllegalArgumentException("Informe um tema para pesquisar.");
        }
        Instant agora = Instant.now();
        ultimasPesquisas.entrySet().removeIf(e -> !e.getValue().plusSeconds(INTERVALO_PESQUISA_SEGUNDOS).isAfter(agora));
        ultimasPesquisas.compute(usuario.getId(), (id, ultima) -> {
            if (ultima != null && ultima.plusSeconds(INTERVALO_PESQUISA_SEGUNDOS).isAfter(agora)) {
                throw new IllegalArgumentException("Aguarde 10 segundos entre as pesquisas no YouTube.");
            }
            return agora;
        });
        List<ResultadoYoutubeDTO> resultados;
        try {
            resultados = youtubeService.pesquisar(termo.trim());
        } catch (RestClientException | IllegalStateException e) {
            throw new IllegalArgumentException("Não foi possível pesquisar no YouTube. Tente novamente mais tarde.");
        }
        var idsSalvos = repository.findByUsuarioOrderByIdDesc(usuario).stream()
                .map(CursoPessoal::getIdExterno).toList();
        return resultados.stream().map(r -> r.comJaAdicionado(idsSalvos.contains(r.idExterno()))).toList();
    }

    public List<CursoDTO> listar(Usuario usuario) {
        return repository.findByUsuarioOrderByIdDesc(usuario).stream().map(this::toDTO).toList();
    }

    public CursoDTO buscar(Long id, Usuario usuario) {
        return toDTO(buscarDoUsuario(id, usuario));
    }

    @Transactional
    public CursoDTO adicionar(CursoLinkDTO dto, Usuario usuario) {
        if (dto.categoria().trim().length() > 255) {
            throw new IllegalArgumentException("A categoria deve ter no máximo 255 caracteres.");
        }
        ResultadoYoutubeDTO resultado;
        try {
            resultado = youtubeService.buscarPorLink(dto.link().trim());
        } catch (RestClientException | IllegalStateException e) {
            throw new IllegalArgumentException("Não foi possível consultar esse curso no YouTube. Tente novamente mais tarde.");
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Link inválido ou conteúdo não encontrado no YouTube.");
        }
        if (repository.existsByUsuarioAndIdExterno(usuario, resultado.idExterno())) {
            throw new IllegalArgumentException("Esse curso já está em Meus cursos.");
        }
        CursoPessoal curso = new CursoPessoal();
        curso.setUsuario(usuario);
        curso.setIdExterno(resultado.idExterno());
        curso.setTitulo(resultado.titulo());
        curso.setDescricao(resultado.descricao());
        curso.setImagem(resultado.imagem());
        curso.setCanal(resultado.canal());
        curso.setCategoria(dto.categoria().trim());
        curso.setLink(YoutubeService.montarLink(resultado.idExterno(), resultado.tipo()));
        return toDTO(repository.save(curso));
    }

    @Transactional
    public void remover(Long id, Usuario usuario) {
        repository.delete(buscarDoUsuario(id, usuario));
    }

    private CursoPessoal buscarDoUsuario(Long id, Usuario usuario) {
        return repository.findByIdAndUsuario(id, usuario)
                .orElseThrow(() -> new EntityNotFoundException("Curso pessoal não encontrado."));
    }

    private CursoDTO toDTO(CursoPessoal curso) {
        return CursoDTO.builder()
                .idCurso(curso.getId()).titulo(curso.getTitulo()).plataforma("YouTube")
                .categoria(curso.getCategoria()).link(curso.getLink()).descricao(curso.getDescricao())
                .imagem(curso.getImagem()).canal(curso.getCanal()).idExterno(curso.getIdExterno())
                .build();
    }
}
