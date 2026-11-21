package teachhub.com.TeachHub.model.postagem;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import teachhub.com.TeachHub.model.usuarios.Usuario;
import teachhub.com.TeachHub.model.like.Like;

import java.util.List;

public interface PostagemRepository extends JpaRepository<Postagem, Long> {

    List<Postagem> findByAutor(Usuario autor);
    void deleteByAutor(Usuario autor);

    @Query("""
            select p from Postagem p
            where :tipo = 'todos'
               or (:tipo = 'conteudo' and p.conteudo = true)
               or (:tipo = 'tarefa' and p.tarefa = true)
            """)
    Page<Postagem> listarPorTipo(@Param("tipo") String tipo, Pageable pageable);

    @Query("""
            select distinct p from Postagem p
            left join p.tags t
            where (lower(p.titulo) like concat('%', lower(:termo), '%')
                   or lower(t.nome) = lower(:termo))
              and (:tipo = 'todos'
                   or (:tipo = 'conteudo' and p.conteudo = true)
                   or (:tipo = 'tarefa' and p.tarefa = true))
            """)
    Page<Postagem> buscarPorTituloOuTag(@Param("termo") String termo, @Param("tipo") String tipo, Pageable pageable);

    @Query(
            value = """
                    select p from Postagem p
                    join p.tags t
                    where p.id <> :postagemId
                      and t.id in (
                          select tagAtual.id from Postagem atual
                          join atual.tags tagAtual
                          where atual.id = :postagemId
                      )
                    group by p
                    order by count(distinct t.id) desc, p.dataCriacao desc
                    """,
            countQuery = """
                    select count(distinct p.id) from Postagem p
                    join p.tags t
                    where p.id <> :postagemId
                      and t.id in (
                          select tagAtual.id from Postagem atual
                          join atual.tags tagAtual
                          where atual.id = :postagemId
                      )
                    """
    )
    Page<Postagem> buscarRelacionadas(@Param("postagemId") Long postagemId, Pageable pageable);

    @Query(value = """
        SELECT p FROM Postagem p
        LEFT JOIN Like l ON l.postagem = p
        WHERE :tipo = 'todos'
           OR (:tipo = 'conteudo' AND p.conteudo = true)
           OR (:tipo = 'tarefa' AND p.tarefa = true)
        GROUP BY p
        ORDER BY COUNT(l) DESC, p.dataCriacao DESC
        """,
            countQuery = """
        SELECT COUNT(p) FROM Postagem p
        WHERE :tipo = 'todos'
           OR (:tipo = 'conteudo' AND p.conteudo = true)
           OR (:tipo = 'tarefa' AND p.tarefa = true)
        """)
    Page<Postagem> listarEmAlta(@Param("tipo") String tipo, Pageable pageable);

}
