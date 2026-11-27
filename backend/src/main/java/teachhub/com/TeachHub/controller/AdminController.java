package teachhub.com.TeachHub.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import teachhub.com.TeachHub.core.ApiResponse;
import teachhub.com.TeachHub.model.usuarios.*;
import teachhub.com.TeachHub.service.AdminService;
import teachhub.com.TeachHub.service.EmailService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/usuarios")
@RequiredArgsConstructor
public class AdminController {
    private final AdminService service;
    private final EmailService emailService;

    @GetMapping
    public ApiResponse<Page<UsuarioAdminDTO>> listar(@RequestParam(defaultValue = "") String busca,
            @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return ApiResponse.success(service.listar(busca, pagina, tamanho));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> excluir(@PathVariable Long id) {
        service.excluirConta(id);
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}/administrador")
    public ApiResponse<UsuarioAdminDTO> promover(@PathVariable Long id) {
        return ApiResponse.success(service.promover(id));
    }

    @DeleteMapping("/{id}/administrador")
    public ApiResponse<UsuarioAdminDTO> removerAdministrador(@PathVariable Long id) {
        return ApiResponse.success(service.removerAdministrador(id));
    }

    @PutMapping("/{id}/senha")
    public ApiResponse<Map<String, Boolean>> redefinirSenha(@PathVariable Long id,
            @RequestBody @Valid RedefinirSenhaDTO dto) {
        // O serviço confirma a transação antes do envio. Uma falha SMTP não desfaz a senha já alterada.
        var usuario = service.redefinirSenha(id, dto.novaSenha());
        boolean enviado = emailService.enviarEmailSenhaAlteradaPorAdministrador(usuario.email(), usuario.nome());
        return ApiResponse.success(Map.of("emailEnviado", enviado));
    }

    @GetMapping("/{id}/conteudos")
    public ApiResponse<List<ConteudoAdminDTO>> conteudos(@PathVariable Long id) {
        return ApiResponse.success(service.listarConteudos(id));
    }

    @DeleteMapping("/{id}/conteudos")
    public ApiResponse<Void> excluirConteudos(@PathVariable Long id) {
        service.excluirConteudos(id);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}/conteudos/{tipo}/{conteudoId}")
    public ApiResponse<Void> excluirConteudo(@PathVariable Long id, @PathVariable String tipo,
            @PathVariable Long conteudoId) {
        service.excluirConteudo(id, tipo, conteudoId);
        return ApiResponse.success(null);
    }
}
