import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiResponse } from './model.service';

export interface UsuarioAdmin {
  id: number;
  nome: string;
  email: string;
  role: string;
  dataCadastro: string;
  proprioUsuario: boolean;
}

export interface ConteudoAdmin {
  id: number;
  tipo: 'postagem' | 'comentario';
  texto: string;
  data: string;
  postagemId: number;
}

interface PaginaUsuarios {
  content: UsuarioAdmin[];
  totalElements: number;
  totalPages: number;
  number: number;
}

@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly url = 'http://localhost:8080/admin/usuarios';

  constructor(private http: HttpClient) {}

  listar(busca: string, pagina: number) {
    return this.http.get<ApiResponse<PaginaUsuarios>>(this.url, { params: { busca, pagina, tamanho: 20 } });
  }

  excluir(id: number) {
    return this.http.delete<ApiResponse<null>>(`${this.url}/${id}`);
  }

  promover(id: number) {
    return this.http.put<ApiResponse<UsuarioAdmin>>(`${this.url}/${id}/administrador`, {});
  }

  redefinirSenha(id: number, novaSenha: string) {
    return this.http.put<ApiResponse<{ emailEnviado: boolean }>>(`${this.url}/${id}/senha`, { novaSenha });
  }

  conteudos(id: number) {
    return this.http.get<ApiResponse<ConteudoAdmin[]>>(`${this.url}/${id}/conteudos`);
  }

  excluirConteudos(id: number) {
    return this.http.delete<ApiResponse<null>>(`${this.url}/${id}/conteudos`);
  }

  excluirConteudo(id: number, conteudo: ConteudoAdmin) {
    return this.http.delete<ApiResponse<null>>(`${this.url}/${id}/conteudos/${conteudo.tipo}/${conteudo.id}`);
  }
}
