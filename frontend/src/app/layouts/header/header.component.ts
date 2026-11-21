import { isPlatformBrowser } from '@angular/common';
import { Component, DestroyRef, EventEmitter, Input, OnInit, Output, PLATFORM_ID, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import Swal from 'sweetalert2';
import { AuthService } from '../../core/services/auth/auth.service';
import { MaterialModule } from '../../material-module';
import { PerfilService } from '../../services/perfil.service';
import { TutorialService } from '../../services/tutorial.service';



@Component({
  selector: 'app-header',
  imports: [MaterialModule],
  templateUrl: './header.component.html',
  styleUrl: './header.component.scss'
})


export class HeaderComponent implements OnInit {
  private readonly platformId = inject(PLATFORM_ID);
  private readonly destroyRef = inject(DestroyRef);
  private carregandoPerfil = false;
  nomeUsuario = 'Meu perfil';
  imagemPerfil = 'default-avatar.svg';

constructor(
  private router: Router,
  private perfilService: PerfilService,
  private authService: AuthService,
  public tutorialService: TutorialService
) {}

  get logado(): boolean {
    return isPlatformBrowser(this.platformId) && !!localStorage.getItem('teachhub_token');
  }

  ngOnInit(): void {
    this.carregarPerfil();
  }

  carregarPerfil(): void {
    if (!this.logado || this.carregandoPerfil) return;
    const token = localStorage.getItem('teachhub_token');
    this.carregandoPerfil = true;
    this.perfilService.buscarMeuPerfil().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: ({ data }) => {
        if (localStorage.getItem('teachhub_token') !== token) return;
        this.nomeUsuario = data.nome;
        this.imagemPerfil = data.imagemPerfil || 'default-avatar.svg';
      },
      error: () => {
        this.carregandoPerfil = false;
      },
      complete: () => {
        this.carregandoPerfil = false;
      }
    });
  }

  usarAvatarPadrao(): void {
    this.imagemPerfil = 'default-avatar.svg';
  }

  editarPerfil(): void {
    this.router.navigate(['/perfil/config']);
  }

  async sair(): Promise<void> {
    const resultado = await Swal.fire({
      title: 'Tem certeza?',
      text: 'Você será desconectado.',
      icon: 'question',
      showCancelButton: true,
      confirmButtonColor: '#1976d2',
      confirmButtonText: 'Sim, sair',
      cancelButtonText: 'Cancelar'
    });

    if (resultado.isConfirmed) {
      this.authService.logout();
      this.nomeUsuario = 'Meu perfil';
      this.imagemPerfil = 'default-avatar.svg';
      this.router.navigate(['/login']);
      Swal.fire('Desconectado!', 'Você foi desconectado com sucesso.', 'success');
    }
  }

  fontSize= 100; //(16px)
  @Input() isDarkMode: boolean = false;
  @Output() toggleSideBar = new EventEmitter <void>();
  @Output() toggleDark = new EventEmitter<void> ();

  onToggleSidebar(){
    this.toggleSideBar.emit();
  }

  onToggleDark(){
    this.toggleDark.emit();
  }

  changeFontSize(action: 'diminuir' | 'resetar' | 'aumentar'){
    if(action === 'diminuir' && this.fontSize > 50 ) this.fontSize -= 10;
    if(action === 'resetar') this.fontSize = 100;
    if(action === 'aumentar' && this.fontSize < 150 ) this.fontSize += 10;

    document.documentElement.style.fontSize = `${this.fontSize}%`
  }

  goToIA(){
    this.router.navigate(['/ia']);
  }

}


