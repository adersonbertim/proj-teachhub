package teachhub.com.TeachHub.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import teachhub.com.TeachHub.model.midia.MidiaRepositoy;
import teachhub.com.TeachHub.config.AService;
import teachhub.com.TeachHub.model.favorito.FavoritoRepository;
import teachhub.com.TeachHub.model.like.LikeRepository;
import teachhub.com.TeachHub.model.postagem.Postagem;
import teachhub.com.TeachHub.model.postagem.PostagemDTO;
import teachhub.com.TeachHub.model.postagem.PostagemRepository;
import teachhub.com.TeachHub.model.tag.Tag;
import teachhub.com.TeachHub.model.tag.TagRepository;
import teachhub.com.TeachHub.model.usuarios.Usuario;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.io.StringReader;
import java.io.StringWriter;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.parser.ParserDelegator;

import static org.springframework.data.jpa.domain.AbstractPersistable_.id;

@Service
public class PostagemService extends AService<Postagem, PostagemRepository> {
    private final FavoritoRepository favoritoRepository;
    private final TagRepository tagRepository;
    private final LikeRepository likeRepository;
    private final ComentariosService comentariosService;
    private final EmailService emailService;
    private final MidiaRepositoy midiaRepository;

    public PostagemService(PostagemRepository repository,
                           FavoritoRepository favoritoRepository,
                           TagRepository tagRepository,
                           LikeRepository likeRepository,
                           ComentariosService comentariosService,
                           EmailService emailService,
                           MidiaRepositoy midiaRepository) {
        super(repository);
        this.favoritoRepository = favoritoRepository;
        this.tagRepository = tagRepository;
        this.likeRepository = likeRepository;
        this.comentariosService = comentariosService;
        this.emailService = emailService;
        this.midiaRepository = midiaRepository;
    }

    @Override
    public Postagem salvar(Postagem novaPostagem) {
        if (novaPostagem.getId() == null) {
            novaPostagem.setDataCriacao(LocalDateTime.now());
        }
        novaPostagem.setDataAtualizacao(LocalDateTime.now());
        return super.salvar(novaPostagem);
    }

    @Transactional
    public Postagem criarPostagem(PostagemDTO.PostagemRequestDTO dto, Usuario usuario) {
        Postagem postagem = new Postagem();
        postagem.setDataCriacao(LocalDateTime.now());
        postagem.setAutor(usuario);
        preencherPostagem(postagem, dto);

        Postagem salva = repository.save(postagem);
        emailService.enviarEmailPostagemCriada(usuario.getEmail(), usuario.getNome(), salva.getTitulo());
        return salva;
    }

    @Transactional
    public Postagem editarPostagem(Long id, PostagemDTO.PostagemRequestDTO dto, Usuario usuarioLogado) {
        Postagem postagem = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Postagem não encontrada"));

        if (!postagem.getAutor().getId().equals(usuarioLogado.getId())) {
            throw new AccessDeniedException("Você não tem permissão para editar essa postagem");
        }
        preencherPostagem(postagem, dto);
        return repository.save(postagem);
    }

    private void preencherPostagem(Postagem postagem, PostagemDTO.PostagemRequestDTO dto) {
        if (dto.conteudo() == dto.tarefa()) {
            throw new IllegalArgumentException("Selecione Conteúdo ou Tarefa.");
        }
        postagem.setTitulo(dto.titulo());
        postagem.setTexto(dto.texto());
        postagem.setCategoria(dto.categoria());
        postagem.setConteudo(dto.conteudo());
        postagem.setTarefa(dto.tarefa());
        postagem.setDataAtualizacao(LocalDateTime.now());

        String textoResumo = extrairTexto(postagem.getTexto()).replaceAll("\\s+", " ").trim();
        postagem.setResumo(textoResumo.length() > 150 ? textoResumo.substring(0, 147) + "..." : textoResumo);

        Set<Tag> tags = new HashSet<>();
        for (String nome : normalizarTags(dto.tags())) {
            Tag tag = tagRepository.findByNome(nome)
                    .orElseGet(() -> tagRepository.save(new Tag(nome)));
            tags.add(tag);
        }
        postagem.setTags(tags);
    }

    private String extrairTexto(String html) {
        StringBuilder texto = new StringBuilder();
        HTMLEditorKit.ParserCallback callback = new HTMLEditorKit.ParserCallback() {
            @Override
            public void handleText(char[] data, int pos) {
                texto.append(data).append(' ');
            }
        };
        try {
            new ParserDelegator().parse(new StringReader(html), callback, true);
        } catch (java.io.IOException e) {
            throw new IllegalArgumentException("Não foi possível processar o texto da postagem.", e);
        }
        return texto.toString();
    }

    private List<String> normalizarTags(String entrada) {
        if (entrada == null || !entrada.trim().startsWith("#")) {
            throw new IllegalArgumentException("Informe de 1 a 10 tags no formato #tag.");
        }

        List<String> tags = Arrays.stream(entrada.split("#"))
                .map(String::trim)
                .filter(nome -> !nome.isBlank())
                .map(nome -> nome.toLowerCase(Locale.ROOT))
                .distinct()
                .toList();

        if (tags.isEmpty() || tags.size() > 10) {
            throw new IllegalArgumentException("Informe de 1 a 10 tags no formato #tag.");
        }
        return tags;
    }

    @Transactional(readOnly = true)
    public Page<PostagemDTO> listarTodas(String tipo, Pageable pageable, Usuario usuarioLogado) {
        return repository.listarPorTipo(tipoValido(tipo), pageable).map(p -> paraCard(p, usuarioLogado));
    }

    @Transactional(readOnly = true)
    public Page<PostagemDTO> buscar(String termo, String tipo, Pageable pageable, Usuario usuarioLogado) {
        String consulta = termo == null ? "" : termo.trim().replaceAll("^#+", "").trim();
        if (consulta.isBlank()) {
            throw new IllegalArgumentException("Informe um termo para pesquisar.");
        }
        return repository.buscarPorTituloOuTag(consulta.toLowerCase(Locale.ROOT), tipoValido(tipo), pageable)
                .map(p -> paraCard(p, usuarioLogado));
    }

    @Transactional(readOnly = true)
    public List<PostagemDTO> listarMinhas(Usuario autor) {
        return repository.findByAutor(autor).stream()
                .map(p -> paraCard(p, autor))
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<PostagemDTO> listarEmAlta(String tipo, Pageable pageable, Usuario usuarioLogado) {
        return repository.listarEmAlta(tipoValido(tipo), pageable).map(p -> paraCard(p, usuarioLogado));
    }

    private String tipoValido(String tipo) {
        return "conteudo".equals(tipo) || "tarefa".equals(tipo) ? tipo : "todos";
    }

    @Transactional
    public void deletarPostagem(Long id, Usuario usuarioLogado) {
        Postagem postagem = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Postagem não encontrada"));

        if (!postagem.getAutor().getId().equals(usuarioLogado.getId())) {
            throw new AccessDeniedException("Você não tem permissão para excluir essa postagem");
        }
        apagarPostagem(postagem);
        String email = postagem.getAutor().getEmail();
        String nome = postagem.getAutor().getNome();
        String titulo = postagem.getTitulo();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                emailService.enviarEmailPostagemExcluida(email, nome, titulo);
            }
        });
    }

    @Transactional
    public void deletarTodasDoAutor(Usuario autor) {
        for (Postagem postagem : repository.findByAutor(autor)) {
            apagarPostagem(postagem);
        }
    }

    private void apagarPostagem(Postagem postagem) {
        midiaRepository.deleteByPostagem(postagem);
        favoritoRepository.deleteByPostagem(postagem);
        likeRepository.deleteByPostagem(postagem);
        comentariosService.apagarTodosDaPostagem(postagem);
        repository.delete(postagem);
    }

    public Optional<Postagem> buscarPorId(Long id) {
        return repository.findById(id);
    }


    @Transactional(readOnly = true)
    public Page<PostagemDTO> listarRelacionadas(Long postagemId, Pageable pageable) {
        return repository.buscarRelacionadas(postagemId, pageable)
                .map(PostagemDTO::fromEntity);
    }

    private PostagemDTO paraCard(Postagem postagem, Usuario usuarioLogado) {
        PostagemDTO dto = PostagemDTO.fromEntity(postagem);
        dto.setLikes((int) likeRepository.countByPostagem(postagem));
        dto.setCurtido(usuarioLogado != null
                && likeRepository.findByUsuarioAndPostagem(usuarioLogado, postagem).isPresent());
        dto.setIsFavorita(usuarioLogado != null
                && favoritoRepository.existsByUsuarioIdAndPostagemId(usuarioLogado.getId(), postagem.getId()));
        return dto;
    }
}