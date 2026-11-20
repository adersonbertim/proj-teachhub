package teachhub.com.TeachHub.model.usuarios;

import java.time.LocalDateTime;

public record UsuarioAdminDTO(Long id, String nome, String email, String role,
                              LocalDateTime dataCadastro, boolean proprioUsuario) {
    public static UsuarioAdminDTO fromEntity(Usuario usuario, Long administradorId) {
        return new UsuarioAdminDTO(usuario.getId(), usuario.getNome(), usuario.getEmail(),
                usuario.getRole().getNomeFuncao(), usuario.getDataCadastro(),
                usuario.getId().equals(administradorId));
    }
}
