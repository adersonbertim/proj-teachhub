package teachhub.com.TeachHub.model.curso;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import teachhub.com.TeachHub.model.usuarios.Usuario;

@Entity
@Table(name = "curso_pessoal", uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "id_externo"}))
@Getter
@Setter
@NoArgsConstructor
public class CursoPessoal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "id_externo", nullable = false)
    private String idExterno;

    @Column(nullable = false)
    private String titulo;

    @Column(columnDefinition = "text")
    private String descricao;

    private String imagem;
    private String canal;

    @Column(nullable = false)
    private String categoria;

    @Column(nullable = false)
    private String link;
}
