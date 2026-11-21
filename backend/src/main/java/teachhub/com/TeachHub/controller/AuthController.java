package teachhub.com.TeachHub.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import teachhub.com.TeachHub.core.*;
import teachhub.com.TeachHub.model.usuarios.Usuario;
import teachhub.com.TeachHub.model.usuarios.UsuarioDTO;
import teachhub.com.TeachHub.service.GoogleAuthService;
import teachhub.com.TeachHub.service.UsuarioService;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JWTService jwtService;
    private final UsuarioService usuarioService;
    private final GoogleAuthService googleAuthService;

    public record SessaoAtualDTO(String role) {}

    public record EsqueciSenhaDTO(
            @NotBlank(message = "Informe o e-mail") @Email(message = "E-mail inválido") String email) {}

    public record RedefinirSenhaCodigoDTO(
            @NotBlank(message = "Informe o e-mail") String email,
            @NotBlank(message = "Informe o código") String codigo,
            @NotBlank(message = "Informe a nova senha")
            @Size(min = 6, message = "A senha precisa ter pelo menos 6 caracteres") String novaSenha) {}

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<SessaoAtualDTO>> sessaoAtual(@AuthenticationPrincipal Usuario usuario) {
        if (usuario == null) {
            return ResponseEntity.status(401).body(ApiResponse.error("Não autenticado"));
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(ApiResponse.success(new SessaoAtualDTO(usuario.getRole().getNomeFuncao())));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponseDTO>> login (@RequestBody @Valid UsuarioLoginDTO dto){
        // Serve para preparar as credenciais para o Spring Security
        var credenciais = new UsernamePasswordAuthenticationToken(dto.email(), dto.senha());

        // Vai tentar autenticar chamando o banco, valida a senha criptografada
        var auth = authenticationManager.authenticate(credenciais);

        //Vai gerar o token
        Usuario user  = (Usuario) auth.getPrincipal();
        String token = jwtService.generateToken(user);

        return ResponseEntity.ok(ApiResponse.success(LoginResponseDTO.of(user, token)));


    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UsuarioDTO>> registrar (@RequestBody @Valid UsuarioRegistroDTO dto){
        Usuario usuarioSalvo = usuarioService.registrar(dto);
        return ResponseEntity.ok(ApiResponse.success(UsuarioDTO.fromEntity(usuarioSalvo)));
    }

    @PostMapping("/google")
    public ResponseEntity<ApiResponse<LoginResponseDTO>> loginGoogle(@RequestBody @Valid GoogleLoginDTO dto){
        Usuario user = googleAuthService.autenticar(dto.credential());
        String token = jwtService.generateToken(user);
        return ResponseEntity.ok(ApiResponse.success(LoginResponseDTO.of(user, token)));
    }

    @PostMapping("/esqueci-senha")
    public ResponseEntity<ApiResponse<Void>> esqueciSenha(@RequestBody @Valid EsqueciSenhaDTO dto) {
        usuarioService.enviarCodigoRecuperacao(dto.email());
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PostMapping("/redefinir-senha")
    public ResponseEntity<ApiResponse<Void>> redefinirSenha(@RequestBody @Valid RedefinirSenhaCodigoDTO dto) {
        usuarioService.redefinirSenhaComCodigo(dto.email(), dto.codigo(), dto.novaSenha());
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
