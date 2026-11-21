package teachhub.com.TeachHub.service;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import teachhub.com.TeachHub.config.AService;
import teachhub.com.TeachHub.core.UsuarioRegistroDTO;
import teachhub.com.TeachHub.model.postagem.Postagem;
import teachhub.com.TeachHub.model.roles.Roles;
import teachhub.com.TeachHub.model.roles.RolesRepository;
import teachhub.com.TeachHub.model.usuarios.Usuario;
import teachhub.com.TeachHub.model.usuarios.UsuarioRepository;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UsuarioService extends AService <Usuario, UsuarioRepository>{

    private final PasswordEncoder passwordEncoder;
    private final RolesRepository rolesRepository;
    private final EmailService emailService;

    private record CodigoRecuperacao(String codigo, LocalDateTime expiraEm, int tentativas) {}
    private final Map<String, CodigoRecuperacao> codigosRecuperacao = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public UsuarioService(UsuarioRepository repository, RolesRepository rolesRepository, PasswordEncoder passwordEncoder,
                          EmailService emailService) {
        super(repository);
        this.rolesRepository = rolesRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

//    @Override
//    public Usuario salvar(Usuario novaEntidade) {
//        if (novaEntidade.getRoles() == null) {
//
//    }

    public Usuario registrar(UsuarioRegistroDTO dto) {
        if (repository.existsByEmailIgnoreCase(dto.email().trim())) {
            throw new IllegalArgumentException("Já existe uma conta com esse e-mail");
        }

        Usuario novoUsuario = new Usuario();

        // 1. Mapeia dados básicos
        novoUsuario.setNome(dto.nome());
        novoUsuario.setEmail(dto.email().trim());
        novoUsuario.setScore(0);
        novoUsuario.setDataCadastro(LocalDateTime.now());


        // 2. Criptografa a senha antes de salvar
        String senhaCriptografada = passwordEncoder.encode(dto.senha());
        novoUsuario.setSenha(senhaCriptografada);

// Setamos como padrão 'professor'
        Roles roleProfessor = rolesRepository.findByNomeFuncao("professor")
                .orElseThrow(() -> new RuntimeException("Role não encontrado"));
        novoUsuario.setRole(roleProfessor);


        // 4. Salva de fato no banco de dados
        Usuario salvo = repository.save(novoUsuario);
        emailService.enviarEmailContaCriada(salvo.getEmail(), salvo.getNome());
        return salvo;
    }


    public void enviarCodigoRecuperacao(String email) {
        Optional<Usuario> usuario = repository.findByEmail(email.trim());
        if (usuario.isEmpty()) {
            return;
        }
        String codigo = String.format("%06d", random.nextInt(1_000_000));
        codigosRecuperacao.put(usuario.get().getEmail(),
                new CodigoRecuperacao(codigo, LocalDateTime.now().plusMinutes(15), 0));
        emailService.enviarEmailCodigoRecuperacao(usuario.get().getEmail(), usuario.get().getNome(), codigo);
    }

    public void redefinirSenhaComCodigo(String email, String codigo, String novaSenha) {
        Usuario usuario = repository.findByEmail(email.trim())
                .orElseThrow(() -> new IllegalArgumentException("Código inválido ou expirado. Peça um novo código."));
        CodigoRecuperacao salvo = codigosRecuperacao.get(usuario.getEmail());

        if (salvo == null || salvo.expiraEm().isBefore(LocalDateTime.now())) {
            codigosRecuperacao.remove(usuario.getEmail());
            throw new IllegalArgumentException("Código inválido ou expirado. Peça um novo código.");
        }
        if (!salvo.codigo().equals(codigo.trim())) {
            if (salvo.tentativas() + 1 >= 5) {
                codigosRecuperacao.remove(usuario.getEmail());
                throw new IllegalArgumentException("Muitas tentativas erradas. Peça um novo código.");
            }
            codigosRecuperacao.put(usuario.getEmail(),
                    new CodigoRecuperacao(salvo.codigo(), salvo.expiraEm(), salvo.tentativas() + 1));
            throw new IllegalArgumentException("Código incorreto.");
        }

        codigosRecuperacao.remove(usuario.getEmail());
        usuario.setSenha(passwordEncoder.encode(novaSenha));
        usuario.setVersaoAutenticacao(usuario.getVersaoAutenticacao() + 1);
        repository.save(usuario);
        emailService.enviarEmailSenhaAlterada(usuario.getEmail(), usuario.getNome());
    }

    public Usuario buscarPorId(Long id) {
        return  repository.findById(id).orElse(null);
    }
}
