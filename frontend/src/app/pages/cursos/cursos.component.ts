import { CommonModule, isPlatformBrowser } from '@angular/common';
import { Component, OnInit, PLATFORM_ID, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MaterialModule } from '../../material-module';
import { CursoService } from '../../services/curso.service';
import { CursoDTO, ResultadoYoutubeDTO } from '../../services/model.service';
import Swal from 'sweetalert2';
import { AuthService } from '../../core/services/auth/auth.service';
import { CATEGORIAS_CURSO, ehPlaylist, iconeDaCategoria } from './categorias';

@Component({
  selector: 'app-cursos',
  imports: [CommonModule, FormsModule, MaterialModule, RouterLink],
  templateUrl: './cursos.component.html',
  styleUrl: './cursos.component.scss'
})
export class CursosComponent implements OnInit {
  categorias = CATEGORIAS_CURSO;
  iconeDaCategoria = iconeDaCategoria;
  ehPlaylist = ehPlaylist;

  cursos: CursoDTO[] = [];
  termo = '';
  categoriaSelecionada: string | null = null;
  carregando = true;
  erro = false;
  private readonly platformId = inject(PLATFORM_ID);
  aba: 'plataforma' | 'meus' | 'youtube' = 'plataforma';
  meusCursos: CursoDTO[] = [];
  carregandoMeus = false;
  erroMeus = false;
  termoYoutube = '';
  resultados: ResultadoYoutubeDTO[] = [];
  categoriaDoResultado: Record<string, string> = {};
  pesquisando = false;
  pesquisou = false;
  erroPesquisa = '';
  adicionando = new Set<string>();
  removendo = new Set<number>();

  get isAdmin(): boolean {
    return this.authService.isAdmin();
  }

  get logado(): boolean {
    return isPlatformBrowser(this.platformId) && !!localStorage.getItem('teachhub_token');
  }

  get cursosDaAba(): CursoDTO[] {
    return this.aba === 'meus' ? this.meusCursos : this.cursos;
  }

  get carregandoLista(): boolean {
    return this.aba === 'meus' ? this.carregandoMeus : this.carregando;
  }

  get erroLista(): boolean {
    return this.aba === 'meus' ? this.erroMeus : this.erro;
  }

  constructor(private cursoService: CursoService, private authService: AuthService) {}

  ngOnInit() {
    this.cursoService.listarTodos().subscribe({
      next: (res) => {
        this.cursos = res.data || [];
        this.carregando = false;
      },
      error: (err) => {
        console.error('Erro ao carregar cursos:', err);
        this.erro = true;
        this.carregando = false;
      }
    });
  }

  get cursosFiltrados(): CursoDTO[] {
    const termo = this.termo.trim().toLowerCase();

    return this.cursosDaAba.filter(curso =>
      (!this.categoriaSelecionada || curso.categoria === this.categoriaSelecionada) &&
      (!termo || curso.titulo.toLowerCase().includes(termo) || curso.canal?.toLowerCase().includes(termo))
    );
  }

  quantidadeNaCategoria(nome: string): number {
    return this.cursosDaAba.filter(c => c.categoria === nome).length;
  }

  selecionarCategoria(nome: string | null) {
    this.categoriaSelecionada = this.categoriaSelecionada === nome ? null : nome;
  }

  limparFiltros() {
    this.termo = '';
    this.categoriaSelecionada = null;
  }

  selecionarAba(aba: 'plataforma' | 'meus' | 'youtube') {
    if (aba !== 'plataforma' && !this.logado) return;
    this.aba = aba;
    this.limparFiltros();
    if (aba === 'meus' && !this.carregandoMeus) {
      this.carregandoMeus = true;
      this.erroMeus = false;
      this.cursoService.listarMeus().subscribe({
        next: res => {
          this.meusCursos = res.data || [];
          this.carregandoMeus = false;
        },
        error: () => {
          this.erroMeus = true;
          this.carregandoMeus = false;
        }
      });
    }
  }

  pesquisar() {
    const termo = this.termoYoutube.trim();
    if (!termo || this.pesquisando || !this.logado) return;
    this.pesquisando = true;
    this.pesquisou = false;
    this.erroPesquisa = '';
    this.resultados = [];
    this.cursoService.pesquisarParaMim(termo).subscribe({
      next: res => {
        this.resultados = res.data || [];
        this.pesquisando = false;
        this.pesquisou = true;
      },
      error: err => {
        this.pesquisando = false;
        this.erroPesquisa = err.error?.message || 'Não foi possível pesquisar no YouTube.';
      }
    });
  }

  adicionarMeu(resultado: ResultadoYoutubeDTO) {
    const categoria = this.categoriaDoResultado[resultado.idExterno];
    if (!categoria || resultado.jaAdicionado || this.adicionando.has(resultado.idExterno)) return;
    this.adicionando.add(resultado.idExterno);
    this.cursoService.adicionarMeu(resultado, categoria).subscribe({
      next: res => {
        resultado.jaAdicionado = true;
        this.meusCursos = [res.data, ...this.meusCursos.filter(c => c.idCurso !== res.data.idCurso)];
        this.adicionando.delete(resultado.idExterno);
        Swal.fire({ toast: true, position: 'bottom-end', icon: 'success', title: 'Adicionado aos meus cursos', showConfirmButton: false, timer: 2000 });
      },
      error: err => {
        this.adicionando.delete(resultado.idExterno);
        Swal.fire('Erro', err.error?.message || 'Não foi possível adicionar o curso.', 'error');
      }
    });
  }

  removerMeu(curso: CursoDTO) {
    if (this.removendo.has(curso.idCurso)) return;
    Swal.fire({
      title: 'Remover dos meus cursos?',
      text: curso.titulo,
      icon: 'question',
      showCancelButton: true,
      confirmButtonText: 'Remover',
      cancelButtonText: 'Cancelar'
    }).then(resposta => {
      if (!resposta.isConfirmed || this.removendo.has(curso.idCurso)) return;
      this.removendo.add(curso.idCurso);
      this.cursoService.removerMeu(curso.idCurso).subscribe({
        next: () => {
          this.meusCursos = this.meusCursos.filter(c => c.idCurso !== curso.idCurso);
          this.resultados.filter(r => r.idExterno === curso.idExterno).forEach(r => r.jaAdicionado = false);
          this.removendo.delete(curso.idCurso);
        },
        error: err => {
          this.removendo.delete(curso.idCurso);
          Swal.fire('Erro', err.error?.message || 'Não foi possível remover o curso.', 'error');
        }
      });
    });
  }
}
