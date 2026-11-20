package teachhub.com.TeachHub.model.inscricoes;

import org.springframework.data.jpa.repository.JpaRepository;
import teachhub.com.TeachHub.model.usuarios.Usuario;

public interface InscricoesRepository extends JpaRepository<Inscricoes, Long> {
    void deleteByUsuario(Usuario usuario);
}
