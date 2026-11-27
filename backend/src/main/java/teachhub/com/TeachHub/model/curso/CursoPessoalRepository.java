package teachhub.com.TeachHub.model.curso;

import org.springframework.data.jpa.repository.JpaRepository;
import teachhub.com.TeachHub.model.usuarios.Usuario;

import java.util.List;
import java.util.Optional;

public interface CursoPessoalRepository extends JpaRepository<CursoPessoal, Long> {
    List<CursoPessoal> findByUsuarioOrderByIdDesc(Usuario usuario);
    Optional<CursoPessoal> findByIdAndUsuario(Long id, Usuario usuario);
    boolean existsByUsuarioAndIdExterno(Usuario usuario, String idExterno);
    void deleteByUsuario(Usuario usuario);
}
