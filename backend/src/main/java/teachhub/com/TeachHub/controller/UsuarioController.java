package teachhub.com.TeachHub.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import teachhub.com.TeachHub.core.ApiResponse;
import teachhub.com.TeachHub.service.AdminService;
import teachhub.com.TeachHub.config.AController;
import teachhub.com.TeachHub.model.usuarios.Usuario;
import teachhub.com.TeachHub.model.usuarios.UsuarioDTO;
import teachhub.com.TeachHub.service.UsuarioService;

@CrossOrigin(origins = "http://localhost:4200")
@RestController
@RequestMapping("/usuarios")
public class UsuarioController extends AController <Usuario, UsuarioDTO, Long, UsuarioService>{

    private final AdminService adminService;

    public UsuarioController(UsuarioService service, AdminService adminService) {
        super(service);
        this.adminService = adminService;
    }

    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<String>> deletar(@PathVariable Long id) {
        adminService.excluirConta(id);
        return ResponseEntity.ok(ApiResponse.success("Conta excluída"));
    }

    protected UsuarioDTO toDTO(Usuario entity) {
        return UsuarioDTO.fromEntity(entity);
    }
}
