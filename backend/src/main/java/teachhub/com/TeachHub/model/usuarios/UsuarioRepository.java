package teachhub.com.TeachHub.model.usuarios;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;

import java.util.Optional;
import java.util.List;

public interface UsuarioRepository extends JpaRepository<Usuario,Long> {

    Page<Usuario> findByNomeContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String nome, String email, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where lower(u.role.nomeFuncao) = 'administrador' order by u.id")
    List<Usuario> bloquearAdministradores();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.id = :id")
    Optional<Usuario> buscarParaAtualizar(@Param("id") Long id);

    Optional<Usuario> findByEmail(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByImagemPerfil(String imagemPerfil);
}
