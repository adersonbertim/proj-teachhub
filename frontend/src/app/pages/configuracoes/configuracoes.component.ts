import { CommonModule, isPlatformBrowser } from '@angular/common';
import { Component, OnInit, PLATFORM_ID, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { Router, RouterModule } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import Swal from 'sweetalert2';
import { AdminService } from '../../services/admin.service';
import { AuthService } from '../../core/services/auth/auth.service';
import { UsuarioAdmin, ConteudoAdmin } from '../../services/model.service';
@Component({
  selector: 'app-configuracoes',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './configuracoes.component.html',
  styleUrl: './configuracoes.component.scss'
})
export class ConfiguracoesComponent implements OnInit {
  private readonly platformId = inject(PLATFORM_ID);
  usuarios: UsuarioAdmin[] = [];
  conteudos: ConteudoAdmin[] = [];
  selecionado: UsuarioAdmin | null = null;
  usuarioSenha: UsuarioAdmin | null = null;
  senha = '';
  confirmacaoSenha = '';
  busca = '';
  private buscaAplicada = '';
  pagina = 0;
  totalPaginas = 0;
  total = 0;
  ocupado = false;
  carregado = false;
  erro = '';

  constructor(private admin: AdminService, private auth: AuthService, private router: Router) {}

  ngOnInit() {
    if (isPlatformBrowser(this.platformId)) void this.buscar();
  }

  private async executar(acao: () => Promise<void>) {
    if (this.ocupado) return;
    this.ocupado = true;
    this.erro = '';
    try {
      await acao();
    } catch (erro) {
      this.erro = erro instanceof HttpErrorResponse
        ? erro.error?.message || 'Não foi possível concluir a operação. Tente novamente.'
        : 'Não foi possível concluir a operação. Tente novamente.';
    } finally {
      this.ocupado = false;
    }
  }

  async buscar(pagina?: number) {
    await this.executar(async () => {
      const busca = pagina === undefined ? this.busca.trim() : this.buscaAplicada;
      await this.carregarUsuarios(pagina ?? 0, busca);
      this.buscaAplicada = busca;
    });
  }

  private async carregarUsuarios(pagina = this.pagina, busca = this.buscaAplicada) {
    const { data } = await firstValueFrom(this.admin.listar(busca, pagina));
    if (!data.content.length && pagina > 0) {
      await this.carregarUsuarios(Math.max(0, data.totalPages - 1), busca);
      return;
    }
    this.usuarios = data.content;
    this.pagina = data.number;
    this.total = data.totalElements;
    this.totalPaginas = data.totalPages;
    this.carregado = true;
  }

  private async confirmar(titulo: string, texto: string) {
    return (await Swal.fire({ title: titulo, text: texto, icon: 'warning', showCancelButton: true,
      confirmButtonText: 'Confirmar', cancelButtonText: 'Cancelar', confirmButtonColor: '#b42318',
      focusCancel: true })).isConfirmed;
  }

  async promover(usuario: UsuarioAdmin) {
    await this.executar(async () => {
      if (!await this.confirmar('Tornar administrador?', `${usuario.nome} terá acesso à gestão de usuários, senhas e conteúdos.`)) return;
      await firstValueFrom(this.admin.promover(usuario.id));
      await Swal.fire('Permissão atualizada', 'O usuário deverá sair e entrar novamente para atualizar o menu.', 'success');
      await this.carregarUsuarios();
    });
  }

  async removerAdministrador(usuario: UsuarioAdmin) {
    await this.executar(async () => {
      if (!await this.confirmar('Remover acesso de administrador?',
        `${usuario.nome} passará a ser professor e precisará entrar novamente no sistema. A conta e seus conteúdos serão preservados.`)) return;
      const { data } = await firstValueFrom(this.admin.removerAdministrador(usuario.id));
      this.usuarios = this.usuarios.map(item => item.id === data.id ? data : item);
      if (this.selecionado?.id === data.id) this.selecionado = data;
      if (this.usuarioSenha?.id === data.id) this.usuarioSenha = data;
      await Swal.fire('Acesso administrativo removido',
        'O usuário agora é professor. Suas sessões anteriores foram invalidadas.', 'success');
      await this.carregarUsuarios();
    });
  }

  async excluirConta(usuario: UsuarioAdmin) {
    await this.executar(async () => {
      if (!await this.confirmar('Excluir conta definitivamente?',
        `A conta de ${usuario.nome}, suas postagens, comentários e registros vinculados serão excluídos. Respostas e interações de outras pessoas nesses conteúdos também serão removidas. Esta ação não pode ser desfeita.`)) return;
      await firstValueFrom(this.admin.excluir(usuario.id));
      if (this.selecionado?.id === usuario.id) this.selecionado = null;
      if (this.usuarioSenha?.id === usuario.id) this.fecharSenha();
      await Swal.fire('Conta excluída', 'A exclusão foi concluída.', 'success');
      await this.carregarUsuarios();
    });
  }

  async verConteudos(usuario: UsuarioAdmin) {
    await this.executar(async () => {
      this.selecionado = null;
      this.conteudos = [];
      const resposta = await firstValueFrom(this.admin.conteudos(usuario.id));
      this.conteudos = resposta.data;
      this.selecionado = usuario;
    });
  }

  async excluirConteudo(conteudo?: ConteudoAdmin) {
    const usuario = this.selecionado;
    if (!usuario) return;
    await this.executar(async () => {
      const alvo = conteudo ? 'este conteúdo' : `todas as postagens e comentários de ${usuario.nome}`;
      if (!await this.confirmar('Excluir conteúdo definitivamente?',
        `Você excluirá ${alvo}. Respostas e interações vinculadas, inclusive de outras pessoas, também serão removidas. A conta será mantida.`)) return;
      await firstValueFrom(conteudo ? this.admin.excluirConteudo(usuario.id, conteudo) : this.admin.excluirConteudos(usuario.id));
      this.conteudos = [];
      this.selecionado = null;
      await Swal.fire('Conteúdo excluído', 'A exclusão foi concluída.', 'success');
      this.conteudos = (await firstValueFrom(this.admin.conteudos(usuario.id))).data;
      this.selecionado = usuario;
    });
  }

  abrirSenha(usuario: UsuarioAdmin) {
    this.fecharSenha();
    this.usuarioSenha = usuario;
  }

  fecharSenha() {
    this.usuarioSenha = null;
    this.senha = '';
    this.confirmacaoSenha = '';
  }

  async redefinirSenha() {
    const usuario = this.usuarioSenha;
    if (!usuario) return;
    if (this.senha !== this.confirmacaoSenha || this.senha.length < 8 || !this.senha.trim()
      || new TextEncoder().encode(this.senha).length > 72) {
      this.erro = 'As senhas devem ser iguais, com pelo menos 8 caracteres e no máximo 72 bytes UTF-8.';
      return;
    }
    await this.executar(async () => {
      if (!await this.confirmar('Redefinir senha?', `As sessões de ${usuario.nome} serão encerradas. O usuário receberá um aviso por e-mail, sem a nova senha.`)) return;
      const resposta = await firstValueFrom(this.admin.redefinirSenha(usuario.id, this.senha));
      this.fecharSenha();
      await Swal.fire('Senha alterada', resposta.data.emailEnviado
        ? 'A notificação foi enviada ao servidor de e-mail. Comunique a nova senha ao usuário por um canal seguro.'
        : 'A senha foi alterada, mas o envio do e-mail falhou. Avise o usuário e comunique a nova senha por um canal seguro.',
        resposta.data.emailEnviado ? 'success' : 'warning');
      if (usuario.proprioUsuario) {
        this.auth.logout();
        await this.router.navigate(['/login']);
      }
    });
  }
}
