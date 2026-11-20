package teachhub.com.TeachHub.model.itens_notficacao;

import org.springframework.data.jpa.repository.JpaRepository;
import teachhub.com.TeachHub.model.usuarios.Usuario;

public interface ItensNotificacaoRepository extends JpaRepository<ItensNotificacao,Long> {
    void deleteByUsuario(Usuario usuario);
}
