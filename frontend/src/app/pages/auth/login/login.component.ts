import { CommonModule, isPlatformBrowser } from '@angular/common';
import { AfterViewInit, Component, ElementRef, inject, NgZone, PLATFORM_ID, ViewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../../core/services/auth/auth.service';
import { Router, RouterLink } from '@angular/router';
import { MaterialModule } from '../../../material-module';
import { firstValueFrom } from 'rxjs';
import Swal from 'sweetalert2';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, MaterialModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
})
export class LoginComponent implements AfterViewInit {
  private authService = inject(AuthService);
  private router = inject(Router);
  private zone = inject(NgZone);
  private platformId = inject(PLATFORM_ID);

  @ViewChild('botaoGoogle') botaoGoogle!: ElementRef<HTMLDivElement>;


  private readonly GOOGLE_CLIENT_ID = '457772450392-o25t5dqki80bc3fhji9dcc8k8ofj4d5b.apps.googleusercontent.com';

  loginData = {
    email: '',
    senha: '',
  };


errorMessage: string = '';
carregando = false;

login() {
  this.errorMessage = '';
  this.carregando = true;

  this.authService.login(this.loginData).subscribe({
    next: () => {
      this.carregando = false;
      this.router.navigate(['/home']);
    },
    error: (err) => {
      this.carregando = false;
      if (err.status === 401) {
        this.errorMessage = 'E-mail ou senha incorretos.';
      } else if (err.status === 0) {
        this.errorMessage = 'Não foi possível conectar ao servidor.';
      } else {
        this.errorMessage = 'Não foi possível entrar. Tente novamente.';
      }
    },
  });
}
  
  esqueciSenha() {
    Swal.fire({
      title: 'Esqueci minha senha',
      text: 'Digite o e-mail da sua conta. Vamos enviar um código para você criar uma nova senha.',
      input: 'email',
      inputValue: this.loginData.email,
      inputPlaceholder: 'exemplo@email.com',
      validationMessage: 'Informe um e-mail válido',
      showCancelButton: true,
      confirmButtonText: 'Enviar código',
      confirmButtonColor: '#1976d2',
      cancelButtonText: 'Cancelar',
      showLoaderOnConfirm: true,
      preConfirm: (email: string) => firstValueFrom(this.authService.esqueciSenha(email))
        .then(() => email.trim())
        .catch((err) => Swal.showValidationMessage(err.error?.message || 'Não foi possível enviar o código.')),
    }).then((resultado) => {
      if (resultado.isConfirmed) this.informarCodigo(resultado.value);
    });
  }

  private informarCodigo(email: string) {
    Swal.fire({
      title: 'Verifique seu e-mail',
      html: 'Se o e-mail estiver cadastrado, você vai receber um código de 6 números (ele vale por 15 minutos).'
        + '<input id="codigo" class="swal2-input" placeholder="Código" maxlength="6" inputmode="numeric">'
        + '<input id="novaSenha" class="swal2-input" type="password" placeholder="Nova senha">',
      showCancelButton: true,
      confirmButtonText: 'Salvar nova senha',
      confirmButtonColor: '#1976d2',
      cancelButtonText: 'Cancelar',
      showLoaderOnConfirm: true,
      preConfirm: () => {
        const codigo = (document.getElementById('codigo') as HTMLInputElement).value.trim();
        const novaSenha = (document.getElementById('novaSenha') as HTMLInputElement).value;
        if (!codigo || novaSenha.length < 6) {
          Swal.showValidationMessage('Informe o código e uma senha com pelo menos 6 caracteres.');
          return false;
        }
        return firstValueFrom(this.authService.redefinirSenha(email, codigo, novaSenha))
          .catch((err) => Swal.showValidationMessage(err.error?.message || 'Não foi possível alterar a senha.'));
      },
    }).then((resultado) => {
      if (!resultado.isConfirmed) return;
      this.loginData.email = email;
      this.loginData.senha = '';
      Swal.fire('Senha alterada!', 'Agora entre com a sua nova senha.', 'success');
    });
  }

   ngAfterViewInit() {
    if (!isPlatformBrowser(this.platformId)) return;

    const script = document.createElement('script');
    script.src = 'https://accounts.google.com/gsi/client';
    script.async = true;
    script.onload = () => this.renderizarBotaoGoogle();
    document.body.appendChild(script);
  }

  private renderizarBotaoGoogle() {
    const google = (window as any).google;

    google.accounts.id.initialize({
      client_id: this.GOOGLE_CLIENT_ID,
      callback: (resposta: any) => this.zone.run(() => this.loginGoogle(resposta.credential))
    });

    google.accounts.id.renderButton(this.botaoGoogle.nativeElement, {
      theme: 'outline',
      size: 'large',
      text: 'continue_with',
      shape: 'pill',
      locale: 'pt-BR',
      width: 320
    });
  }

 loginGoogle(credential: string) {
    this.authService.loginGoogle(credential).subscribe({
      next: () => this.router.navigate(['/home']),
      error: () => {
        this.errorMessage = 'Não foi possível entrar com o Google.';
      },
    });
  }
}
