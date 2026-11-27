package teachhub.com.TeachHub.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import jakarta.persistence.EntityNotFoundException;
import teachhub.com.TeachHub.model.inscricoes.InscricoesRepository;
import teachhub.com.TeachHub.model.curso.CursoPessoalRepository;
import teachhub.com.TeachHub.model.itens_notficacao.ItensNotificacaoRepository;
import org.springframework.web.multipart.MultipartFile;
import teachhub.com.TeachHub.model.like.LikeRepository;
import teachhub.com.TeachHub.model.log_ia.LogIARepository;
import teachhub.com.TeachHub.model.postagem.PostagemDTO;
import teachhub.com.TeachHub.model.usuarios.PerfilResponseDTO;
import teachhub.com.TeachHub.model.usuarios.PerfilUpdateDTO;
import teachhub.com.TeachHub.model.usuarios.Usuario;
import teachhub.com.TeachHub.model.usuarios.UsuarioRepository;

import java.util.List;

@Service
public class PerfilService {

    private final UsuarioService usuarioService;
    private final PostagemService postagemService;
    private final ArquivoService arquivoService;
    private final UsuarioRepository usuarioRepository;
    private final LogIARepository logIARepository;
    private final FavoritoService favoritoService;
    private final ComentariosService comentariosService;
    private final LikeRepository likeRepository;
    private final EmailService emailService;
    private final InscricoesRepository inscricoesRepository;
    private final CursoPessoalRepository cursoPessoalRepository;
    private final ItensNotificacaoRepository itensNotificacaoRepository;

    public PerfilService(
            UsuarioService usuarioService,
            PostagemService postagemService,
            ArquivoService arquivoService,
            UsuarioRepository usuarioRepository,
            LogIARepository logIARepository, FavoritoService favoritoService,
            ComentariosService comentariosService, LikeRepository likeRepository,
            EmailService emailService,
            InscricoesRepository inscricoesRepository,
            CursoPessoalRepository cursoPessoalRepository,
            ItensNotificacaoRepository itensNotificacaoRepository
    ) {
        this.usuarioService = usuarioService;
        this.postagemService = postagemService;
        this.arquivoService = arquivoService;
        this.usuarioRepository = usuarioRepository;
        this.logIARepository = logIARepository;
        this.favoritoService = favoritoService;
        this.comentariosService = comentariosService;
        this.likeRepository = likeRepository;
        this.emailService = emailService;
        this.inscricoesRepository = inscricoesRepository;
        this.cursoPessoalRepository = cursoPessoalRepository;
        this.itensNotificacaoRepository = itensNotificacaoRepository;
    }


    public PerfilResponseDTO buscarPerfil(Long idPerfilVisitado, Usuario usuarioLogado) {
        Usuario dono = usuarioService.buscarPorId(idPerfilVisitado);
        if (dono == null) {
            throw new RuntimeException("Usuário não encontrado");
        }

        boolean souDono = usuarioLogado != null && usuarioLogado.getId().equals(dono.getId());


        if ("PRIVADO".equalsIgnoreCase(dono.getVisibilidade()) && !souDono) {
            return new PerfilResponseDTO(
                    dono.getId(), dono.getNome(), null, dono.getImagemPerfil(),
                    dono.getVisibilidade(), null, List.of(), false
            );
        }


        List<PostagemDTO> postagens = postagemService.listarMinhas(dono);

        return PerfilResponseDTO.fromEntity(dono, postagens, souDono);
    }


    public PerfilResponseDTO atualizarPerfil(Usuario usuarioLogado, PerfilUpdateDTO dto) {
        if (dto.nome() == null || dto.nome().isBlank()) {
            throw new RuntimeException("O nome não pode ficar vazio");
        }

        usuarioLogado.setNome(dto.nome());
        usuarioLogado.setDescricao(dto.descricao());
        usuarioLogado.setVisibilidade(dto.visibilidade());
        usuarioLogado.setRedesSociais(dto.redesSociais());

        Usuario salvo = usuarioService.salvar(usuarioLogado);

        List<PostagemDTO> postagens = postagemService.listarMinhas(salvo);
        return PerfilResponseDTO.fromEntity(salvo, postagens, true);
    }


    public PerfilResponseDTO atualizarFotoPerfil(Usuario usuarioLogado, MultipartFile arquivo) {
        String urlImagem = arquivoService.salvarImagemPerfil(
                usuarioLogado.getId(), arquivo, usuarioLogado.getImagemPerfil()
        );
        usuarioLogado.setImagemPerfil(urlImagem);

        Usuario salvo = usuarioService.salvar(usuarioLogado);

        List<PostagemDTO> postagens = postagemService.listarMinhas(salvo);
        return PerfilResponseDTO.fromEntity(salvo, postagens, true);
    }

    @Transactional
    public void excluirConta(Usuario usuario) {
        var administradores = usuarioRepository.bloquearAdministradores();
        usuario = usuarioRepository.buscarParaAtualizar(usuario.getId())
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
        if ("administrador".equalsIgnoreCase(usuario.getRole().getNomeFuncao()) && administradores.size() <= 1) {
            throw new IllegalArgumentException("Não é possível excluir o último administrador do sistema");
        }
        inscricoesRepository.deleteByUsuario(usuario);
        cursoPessoalRepository.deleteByUsuario(usuario);
        itensNotificacaoRepository.deleteByUsuario(usuario);
        favoritoService.deletarTodosDoUsuario(usuario);
        likeRepository.deleteByUsuario(usuario);
        comentariosService.apagarTodosDoUsuario(usuario);
        postagemService.deletarTodasDoAutor(usuario);
        logIARepository.deleteByUser(usuario);

        usuarioRepository.delete(usuario);
        String email = usuario.getEmail();
        String nome = usuario.getNome();
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        emailService.enviarEmailContaExcluida(email, nome);
                    }
                });
    }
}
