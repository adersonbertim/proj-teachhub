package teachhub.com.TeachHub.core;

import teachhub.com.TeachHub.model.usuarios.Usuario;

import java.time.LocalDateTime;

public record LoginResponseDTO(
        Long id,
        String nome,
        String email,
        String role,
        String token,
        LocalDateTime dataCadastro
){
    public static LoginResponseDTO of(Usuario user, String token){
        return new LoginResponseDTO(user.getId(), user.getNome(), user.getEmail(), user.getRole().getNomeFuncao(), token, user.getDataCadastro());
    }
}