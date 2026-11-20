package teachhub.com.TeachHub.model.midia;

import org.springframework.data.jpa.repository.JpaRepository;
import teachhub.com.TeachHub.model.postagem.Postagem;

public interface MidiaRepositoy extends JpaRepository<Midia, Long> {
    void deleteByPostagem(Postagem postagem);
}
