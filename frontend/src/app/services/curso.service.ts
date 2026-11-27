import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApiResponse, CursoDTO, ResultadoYoutubeDTO } from './model.service';

@Injectable({
  providedIn: 'root'
})
export class CursoService {

  private readonly baseUrl = 'http://localhost:8080/curso';

  constructor(private http: HttpClient) {}

  listarTodos(): Observable<ApiResponse<CursoDTO[]>> {
    return this.http.get<ApiResponse<CursoDTO[]>>(`${this.baseUrl}/listar-todos`);
  }

  buscarPorId(id: number): Observable<ApiResponse<CursoDTO>> {
    return this.http.get<ApiResponse<CursoDTO>>(`${this.baseUrl}/${id}`);
  }

  listarMeus(): Observable<ApiResponse<CursoDTO[]>> {
    return this.http.get<ApiResponse<CursoDTO[]>>(`${this.baseUrl}/meus`);
  }

  buscarMeuPorId(id: number): Observable<ApiResponse<CursoDTO>> {
    return this.http.get<ApiResponse<CursoDTO>>(`${this.baseUrl}/meus/${id}`);
  }

  pesquisarParaMim(termo: string): Observable<ApiResponse<ResultadoYoutubeDTO[]>> {
    return this.http.get<ApiResponse<ResultadoYoutubeDTO[]>>(`${this.baseUrl}/meus/youtube`, { params: { termo } });
  }

  adicionarMeu(resultado: ResultadoYoutubeDTO, categoria: string): Observable<ApiResponse<CursoDTO>> {
    const id = encodeURIComponent(resultado.idExterno);
    const link = resultado.tipo === 'PLAYLIST'
      ? `https://www.youtube.com/playlist?list=${id}`
      : `https://www.youtube.com/watch?v=${id}`;
    return this.http.post<ApiResponse<CursoDTO>>(`${this.baseUrl}/meus`, { link, categoria });
  }

  removerMeu(id: number): Observable<ApiResponse<string>> {
    return this.http.delete<ApiResponse<string>>(`${this.baseUrl}/meus/${id}`);
  }

  listarParaGerenciar(): Observable<ApiResponse<CursoDTO[]>> {
    return this.http.get<ApiResponse<CursoDTO[]>>(`${this.baseUrl}/admin/todos`);
  }

  pesquisarNoYoutube(termo: string): Observable<ApiResponse<ResultadoYoutubeDTO[]>> {
    return this.http.get<ApiResponse<ResultadoYoutubeDTO[]>>(`${this.baseUrl}/admin/youtube`, { params: { termo } });
  }

  adicionar(resultado: ResultadoYoutubeDTO, categoria: string): Observable<ApiResponse<CursoDTO>> {
    return this.http.post<ApiResponse<CursoDTO>>(`${this.baseUrl}/admin`, { ...resultado, categoria });
  }

  adicionarPorLink(link: string, categoria: string): Observable<ApiResponse<CursoDTO>> {
    return this.http.post<ApiResponse<CursoDTO>>(`${this.baseUrl}/admin/link`, { link, categoria });
  }

  alterarAtivo(id: number, valor: boolean): Observable<ApiResponse<CursoDTO>> {
    return this.http.put<ApiResponse<CursoDTO>>(`${this.baseUrl}/admin/${id}/ativo`, null, { params: { valor } });
  }

  remover(id: number): Observable<ApiResponse<string>> {
    return this.http.delete<ApiResponse<string>>(`${this.baseUrl}/${id}`);
  }
}
