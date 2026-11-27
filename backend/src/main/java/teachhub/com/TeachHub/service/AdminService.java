package teachhub.com.TeachHub.service;

import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import teachhub.com.TeachHub.model.comentarios.ComentariosRepository;
import teachhub.com.TeachHub.model.postagem.PostagemRepository;
import teachhub.com.TeachHub.model.roles.RolesRepository;
import teachhub.com.TeachHub.model.usuarios.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final UsuarioRepository usuarios;
    private final RolesRepository roles;
    private final PostagemRepository postagens;
    private final ComentariosRepository comentarios;
    private final PerfilService perfilService;
    private final PostagemService postagemService;
    private final ComentariosService comentariosService;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager entityManager;

    private Usuario exigirAdministrador() {
        var autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null || !(autenticacao.getPrincipal() instanceof Usuario usuario)
                || autenticacao.getAuthorities().stream()
                .noneMatch(a -> "ROLE_ADMINISTRADOR".equals(a.getAuthority()))) {
            throw new AccessDeniedException("Acesso exclusivo para administradores");
        }
        return usuario;
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
    }

    @Transactional(readOnly = true)
    public Page<UsuarioAdminDTO> listar(String busca, int pagina, int tamanho) {
        var administrador = exigirAdministrador();
        if (pagina < 0 || tamanho < 1 || tamanho > 100 || busca.length() > 100) {
            throw new IllegalArgumentException("Parâmetros de busca inválidos");
        }
        return usuarios.findByNomeContainingIgnoreCaseOrEmailContainingIgnoreCase(busca.trim(), busca.trim(),
                        PageRequest.of(pagina, tamanho, Sort.by("nome", "id")))
                .map(u -> UsuarioAdminDTO.fromEntity(u, administrador.getId()));
    }

    @Transactional
    public void excluirConta(Long id) {
        var administrador = exigirAdministrador();
        if (administrador.getId().equals(id)) {
            throw new IllegalArgumentException("Você não pode excluir sua própria conta pela administração");
        }
        perfilService.excluirConta(buscar(id));
    }

    @Transactional
    public UsuarioAdminDTO promover(Long id) {
        var administrador = exigirAdministrador();
        var usuario = usuarios.buscarParaAtualizar(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
        usuario.setRole(roles.findByNomeFuncao("administrador")
                .orElseThrow(() -> new EntityNotFoundException("Papel de administrador não configurado")));
        usuarios.save(usuario);
        return UsuarioAdminDTO.fromEntity(usuario, administrador.getId());
    }

    @Transactional
    public UsuarioAdminDTO removerAdministrador(Long id) {
        var administrador = exigirAdministrador();
        if (administrador.getId().equals(id)) {
            throw new IllegalArgumentException("Você não pode remover seu próprio acesso de administrador");
        }

        // Serializa rebaixamentos e exclusões de administradores na mesma ordem de bloqueio.
        var administradores = usuarios.bloquearAdministradores();
        // A autenticação pode ter carregado entidades antes de aguardar os bloqueios.
        administradores.forEach(entityManager::refresh);
        var administradoresAtuais = administradores.stream()
                .filter(u -> "administrador".equalsIgnoreCase(u.getRole().getNomeFuncao()))
                .toList();
        if (administradoresAtuais.stream().noneMatch(u -> u.getId().equals(administrador.getId()))) {
            throw new AccessDeniedException("Seu acesso de administrador foi removido. Faça login novamente");
        }

        var usuario = administradoresAtuais.stream().filter(u -> u.getId().equals(id)).findFirst()
                .orElseThrow(() -> {
                    buscar(id);
                    return new IllegalArgumentException("Este usuário não é administrador");
                });
        if (administradoresAtuais.size() <= 1) {
            throw new IllegalArgumentException("Não é possível remover o último administrador do sistema");
        }

        usuario.setRole(roles.findByNomeFuncao("professor")
                .orElseThrow(() -> new EntityNotFoundException("Papel de professor não configurado")));
        usuario.setVersaoAutenticacao(usuario.getVersaoAutenticacao() + 1);
        usuarios.save(usuario);
        return UsuarioAdminDTO.fromEntity(usuario, administrador.getId());
    }

    @Transactional
    public UsuarioAdminDTO redefinirSenha(Long id, String novaSenha) {
        var administrador = exigirAdministrador();
        if (novaSenha == null || novaSenha.isBlank() || novaSenha.length() < 8
                || novaSenha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("A senha deve ter pelo menos 8 caracteres e no máximo 72 bytes UTF-8");
        }
        var usuario = usuarios.buscarParaAtualizar(id)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
        usuario.setSenha(passwordEncoder.encode(novaSenha));
        usuario.setVersaoAutenticacao(usuario.getVersaoAutenticacao() + 1);
        usuarios.save(usuario);
        return UsuarioAdminDTO.fromEntity(usuario, administrador.getId());
    }

    @Transactional(readOnly = true)
    public List<ConteudoAdminDTO> listarConteudos(Long id) {
        exigirAdministrador();
        var usuario = buscar(id);
        var conteudos = new ArrayList<ConteudoAdminDTO>();
        postagens.findByAutor(usuario).forEach(p -> conteudos.add(
                new ConteudoAdminDTO(p.getId(), "postagem", p.getTitulo(), p.getDataCriacao(), p.getId())));
        comentarios.findByUsuario(usuario).forEach(c -> conteudos.add(
                new ConteudoAdminDTO(c.getId_comentarios(), "comentario", c.getTexto(), c.getData(), c.getPostagem().getId())));
        conteudos.sort(Comparator.comparing(ConteudoAdminDTO::data).reversed());
        return conteudos;
    }

    @Transactional
    public void excluirConteudos(Long id) {
        exigirAdministrador();
        var usuario = buscar(id);
        comentariosService.apagarConteudosDoUsuario(usuario);
        postagemService.deletarTodasDoAutor(usuario);
    }

    @Transactional
    public void excluirConteudo(Long id, String tipo, Long conteudoId) {
        exigirAdministrador();
        var usuario = buscar(id);
        if ("postagem".equals(tipo)) {
            var postagem = postagens.findById(conteudoId)
                    .orElseThrow(() -> new EntityNotFoundException("Postagem não encontrada"));
            if (!postagem.getAutor().getId().equals(id)) {
                throw new IllegalArgumentException("A postagem não pertence ao usuário selecionado");
            }
            postagemService.deletarPostagem(conteudoId, usuario);
        } else if ("comentario".equals(tipo)) {
            var comentario = comentarios.findById(conteudoId)
                    .orElseThrow(() -> new EntityNotFoundException("Comentário não encontrado"));
            if (!comentario.getUsuario().getId().equals(id)) {
                throw new IllegalArgumentException("O comentário não pertence ao usuário selecionado");
            }
            comentariosService.excluirComentario(comentario, usuario);
        } else {
            throw new IllegalArgumentException("Tipo de conteúdo inválido");
        }
    }
}
