import { Injectable, PLATFORM_ID, inject, signal } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, finalize, map, of, shareReplay, tap, throwError } from 'rxjs';
import { ApiResponse } from '../../../services/model.service';
import { TutorialService } from '../../../services/tutorial.service';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
 
  register(userData: any): Observable<any>{
    return this.http.post(`${this.API_URL}/register`, userData);
  }

  esqueciSenha(email: string): Observable<ApiResponse<void>> {
    return this.http.post<ApiResponse<void>>(`${this.API_URL}/esqueci-senha`, { email });
  }

  redefinirSenha(email: string, codigo: string, novaSenha: string): Observable<ApiResponse<void>> {
    return this.http.post<ApiResponse<void>>(`${this.API_URL}/redefinir-senha`, { email, codigo, novaSenha });
  }

  private readonly API_URL = 'http://localhost:8080/auth';

  private platformId = inject(PLATFORM_ID);
  private readonly roleAtual = signal<string | null>(null);
  private tokenVerificado: string | null = null;
  private consultaEmAndamento?: { token: string; resultado: Observable<boolean> };

  constructor(private http: HttpClient, private tutorialService: TutorialService) { }

  isAdmin(): boolean {
    if (!isPlatformBrowser(this.platformId)) return false;
    return this.roleAtual() === 'administrador'
      && this.tokenVerificado === localStorage.getItem('teachhub_token');
  }

  sincronizarPermissao(): Observable<boolean> {
    if (!isPlatformBrowser(this.platformId)) return of(false);
    const token = localStorage.getItem('teachhub_token');
    if (!token) {
      this.roleAtual.set(null);
      this.tokenVerificado = null;
      localStorage.removeItem('teachhub_role');
      return of(false);
    }
    if (this.consultaEmAndamento?.token === token) return this.consultaEmAndamento.resultado;

    const resultado: Observable<boolean> = this.http.get<ApiResponse<{ role: string }>>(`${this.API_URL}/me`).pipe(
      map(res => {
        
        if (localStorage.getItem('teachhub_token') !== token) return false;
        const role = res.data.role.toLowerCase();
        this.tokenVerificado = token;
        this.roleAtual.set(role);
        localStorage.setItem('teachhub_role', role);
        return this.isAdmin();
      }),
      catchError((erro: HttpErrorResponse) => {
        if (localStorage.getItem('teachhub_token') === token) {
          this.roleAtual.set(null);
          this.tokenVerificado = null;
          localStorage.removeItem('teachhub_role');
          if (erro.status === 401) this.logout();
        }
        return throwError(() => erro);
      }),
      finalize(() => {
        if (this.consultaEmAndamento?.resultado === resultado) this.consultaEmAndamento = undefined;
      }),
      shareReplay({ bufferSize: 1, refCount: true })
    );
    this.consultaEmAndamento = { token, resultado };
    return resultado;
  }

  private salvarSessao(res: any) {
    if (res.data && res.data.token) {
      localStorage.setItem('teachhub_token', res.data.token);
      const role = res.data.role.toLowerCase();
      localStorage.setItem('teachhub_role', role);
      this.tokenVerificado = res.data.token;
      this.roleAtual.set(role);
      this.tutorialService.verificarContaNova(res.data.id, res.data.dataCadastro);
    }
  }

  login(loginData: any): Observable<any> {
    return this.http.post(`${this.API_URL}/login`, loginData).pipe(
      tap((res: any) => this.salvarSessao(res))
    );
  }

  logout(): void {
    this.roleAtual.set(null);
    this.tokenVerificado = null;
    this.consultaEmAndamento = undefined;
    localStorage.removeItem('teachhub_token');
    localStorage.removeItem('teachhub_role');
  }

  loginGoogle(credential: string): Observable<any> {
  return this.http.post(`${this.API_URL}/google`, { credential }).pipe(
    tap((res: any) => this.salvarSessao(res))
  );
}

}
