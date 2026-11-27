package teachhub.com.TeachHub.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import teachhub.com.TeachHub.core.ApiResponse;
import teachhub.com.TeachHub.model.curso.*;
import teachhub.com.TeachHub.model.usuarios.Usuario;
import teachhub.com.TeachHub.service.CursoPessoalService;

import java.util.List;

@RestController
@RequestMapping("/curso/meus")
public class CursoPessoalController {
    private final CursoPessoalService service;

    public CursoPessoalController(CursoPessoalService service) {
        this.service = service;
    }

    @GetMapping("/youtube")
    public ResponseEntity<ApiResponse<List<ResultadoYoutubeDTO>>> pesquisar(
            @RequestParam String termo, @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(ApiResponse.success(service.pesquisar(termo, usuario)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CursoDTO>>> listar(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(ApiResponse.success(service.listar(usuario)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CursoDTO>> adicionar(
            @RequestBody @Valid CursoLinkDTO dto, @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(ApiResponse.success(service.adicionar(dto, usuario)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CursoDTO>> buscar(@PathVariable Long id, @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(ApiResponse.success(service.buscar(id, usuario)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<String>> remover(@PathVariable Long id, @AuthenticationPrincipal Usuario usuario) {
        service.remover(id, usuario);
        return ResponseEntity.ok(ApiResponse.success("Curso removido da sua lista."));
    }
}
