package teachhub.com.TeachHub.model.usuarios;

import java.time.LocalDateTime;

public record ConteudoAdminDTO(Long id, String tipo, String texto, LocalDateTime data, Long postagemId) {
}
