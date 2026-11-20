package teachhub.com.TeachHub.model.usuarios;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RedefinirSenhaDTO(
        @NotBlank(message = "Informe a nova senha")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres") String novaSenha) {
    @Override
    public String toString() {
        return "RedefinirSenhaDTO[senha protegida]";
    }
}
