import { Injectable, PLATFORM_ID, inject } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { Router } from '@angular/router';
import { driver, DriveStep } from 'driver.js';

export interface TelaTutorial {
  chave: string;
  nome: string;
  icone: string;
  rota: string;
}

@Injectable({
  providedIn: 'root'
})
export class TutorialService {
  private platformId = inject(PLATFORM_ID);


  telas: TelaTutorial[] = [
    { chave: 'inicio', nome: 'Visão geral', icone: 'home', rota: '/home' },
    { chave: 'explorar', nome: 'Explorar', icone: 'explore', rota: '/postagens' },
    { chave: 'criarPostagem', nome: 'Criar postagem', icone: 'edit_square', rota: '/criar-postagem' },
    { chave: 'cursos', nome: 'Cursos', icone: 'school', rota: '/cursos' },
    { chave: 'ia', nome: 'Assistente IA', icone: 'smart_toy', rota: '/ia' },
    { chave: 'perfil', nome: 'Meu perfil', icone: 'account_circle', rota: '/perfil' },
  ];

 
  private passos: Record<string, DriveStep[]> = {
    inicio: [
      { popover: { title: 'Bem-vindo ao TeachHub!', description: 'Vamos fazer um tour rápido pelas principais telas. Você pode fechar a qualquer momento no X.' } },
      { element: '.sidebar-container mat-nav-list', popover: { title: 'Menu', description: 'Por aqui você acessa todas as áreas: Explorar, Criar postagem, Cursos, Assistente IA e o seu perfil.', side: 'right' } },
      { element: '.card-grid', popover: { title: 'Atalhos', description: 'Os mesmos caminhos do menu, em cartões, para começar mais rápido.', side: 'top' } },
      { element: '.ia-btn', popover: { title: 'Assistente IA', description: 'Tire dúvidas sobre conteúdos ou sobre como usar a plataforma.', side: 'bottom' } },
      { element: '.font-controls', popover: { title: 'Tamanho da letra', description: 'Diminua, volte ao normal ou aumente o texto de todas as telas.', side: 'bottom' } },
      { element: '.theme-toggle', popover: { title: 'Modo escuro', description: 'Alterna entre o tema claro e o escuro.', side: 'bottom' } },
      { element: '.profile-trigger', popover: { title: 'Seu perfil', description: 'Aqui você edita o perfil, sai da conta e pode refazer este tutorial quando quiser, escolhendo a tela.', side: 'bottom', align: 'end' } },
    ],
    explorar: [
      { element: '.filter-header mat-chip-listbox', popover: { title: 'Filtros', description: 'Veja as postagens mais recentes, as mais curtidas (Em alta) ou só as suas.', side: 'bottom' } },
      { element: '.filtro-tipo', popover: { title: 'Conteúdo ou tarefa', description: 'Mostre só conteúdos, só tarefas ou todos. Funciona junto com os filtros de cima e com a busca.', side: 'bottom' } },
      { element: '.busca', popover: { title: 'Busca', description: 'Digite parte do título ou uma #tag. A lista vai filtrando enquanto você digita.', side: 'bottom' } },
      { element: '.post-card', popover: { title: 'Postagem', description: 'Clique no título para abrir a postagem completa, com comentários e postagens relacionadas.', side: 'top' } },
      { element: '.star-button', popover: { title: 'Favoritar', description: 'Salve a postagem para encontrar depois na aba Favoritos do seu perfil.', side: 'left' } },
      { element: 'mat-paginator', popover: { title: 'Páginas', description: 'Escolha quantas postagens ver por vez e navegue entre as páginas.', side: 'top' } },
    ],
    criarPostagem: [
      { element: '.campo-titulo', popover: { title: 'Título', description: 'Um título curto e claro ajuda outros professores a encontrar sua postagem.', side: 'bottom' } },
      { element: '.linha-campos', popover: { title: 'Categoria e tipo', description: 'Escolha a matéria e se é um conteúdo ou uma tarefa.', side: 'bottom' } },
      { element: '.editor-wrapper', popover: { title: 'Texto', description: 'Escreva com negrito, listas, links e imagens. Clique numa imagem para mudar o tamanho dela.', side: 'top' } },
      { element: '.campo-tags', popover: { title: 'Tags', description: 'De 1 a 10 tags começando com #, por exemplo: #fracoes #6ano. Elas ajudam na busca.', side: 'top' } },
      { element: '.post-footer', popover: { title: 'Publicar', description: 'Quando estiver pronto, clique em Publicar.', side: 'top', align: 'end' } },
    ],
    cursos: [
      { element: '.busca', popover: { title: 'Busca', description: 'Procure cursos pelo nome ou pelo canal.', side: 'bottom' } },
      { element: '.categorias', popover: { title: 'Categorias', description: 'Filtre os cursos por matéria.', side: 'bottom' } },
      { element: '.grid', popover: { title: 'Cursos', description: 'Clique num curso para assistir as aulas.', side: 'top' } },
    ],
    ia: [
      { element: '.messages-container', popover: { title: 'Conversa', description: 'As respostas do assistente aparecem aqui. O histórico fica salvo.', side: 'top' } },
      { element: '.input-area', popover: { title: 'Pergunte', description: 'Escreva sua dúvida e envie. Pode perguntar sobre conteúdos ou sobre como usar o TeachHub. Ou apagar o histórico da conversa.', side: 'top' } },
      { element: '.chat-header', popover: { title: 'Limpar conversa', description: 'No topo você volta para o início.', side: 'bottom' } },
    ],
    perfil: [
      { element: '.perfil-info', popover: { title: 'Seu perfil', description: 'É assim que outros professores veem você.', side: 'bottom' } },
      { element: '.acoes-topo', popover: { title: 'Editar e compartilhar', description: 'Edite seus dados e sua foto, ou copie o link do seu perfil para compartilhar.', side: 'bottom' } },
      { element: '.busca-perfil', popover: { title: 'Buscar', description: 'Encontre seus conteúdos e tarefas pelo título ou pela #tag. Nos favoritos, busque pelo título.', side: 'bottom' } },
      { element: 'mat-tab-group', popover: { title: 'Conteúdos, tarefas e favoritos', description: 'Suas publicações ficam separadas nas abas Conteúdos e Tarefas. Em Favoritos, veja as postagens que você salvou. Nas suas publicações, o lápis edita e a lixeira exclui.', side: 'top' } },
    ],
  };

  constructor(private router: Router) {}

   verificarContaNova(idUsuario: number, dataCadastro?: string) {
    if (!isPlatformBrowser(this.platformId) || !dataCadastro) return;
    const umDia = 24 * 60 * 60 * 1000;
    const contaNova = Date.now() - new Date(dataCadastro).getTime() < umDia;
    if (contaNova && !localStorage.getItem(`teachhub_tutorial_visto_${idUsuario}`)) {
      localStorage.setItem('teachhub_tutorial_pendente', String(idUsuario));
    }
  }


  iniciarSePendente() {
    if (!isPlatformBrowser(this.platformId)) return;
    const idUsuario = localStorage.getItem('teachhub_tutorial_pendente');
    if (!idUsuario) return;
    localStorage.removeItem('teachhub_tutorial_pendente');
    localStorage.setItem(`teachhub_tutorial_visto_${idUsuario}`, 'sim');
    setTimeout(() => this.iniciar('inicio', true), 800);
  }


  abrir(tela: TelaTutorial, tourCompleto = false) {
       if (this.router.url === tela.rota) {
      this.iniciar(tela.chave, tourCompleto);
      return;
    }
    this.router.navigate([tela.rota]).then((navegou) => {

      if (navegou !== false) setTimeout(() => this.iniciar(tela.chave, tourCompleto), 800);
    });
  }

  private iniciar(chave: string, tourCompleto = false) {

    const indice = this.telas.findIndex(tela => tela.chave === chave);
    const proxima = tourCompleto ? this.telas[indice + 1] : undefined;
    const passos = (this.passos[chave] || [])
      .filter(passo => !passo.element || document.querySelector(passo.element as string));
    if (!passos.length) {
      if (proxima) this.abrir(proxima, true);
      return;
    }

    const tour = driver({
      showProgress: true,
      progressText: '{{current}} de {{total}}',
      nextBtnText: 'Próximo',
      prevBtnText: 'Anterior',
      doneBtnText: proxima ? `Ir para ${proxima.nome}` : 'Concluir',
      popoverClass: 'teachhub-tour',
      steps: passos,
      onNextClick: () => {
        if (!tour.isLastStep()) {
          tour.moveNext();
          return;
        }
        tour.destroy();
        if (proxima) this.abrir(proxima, true);
      },
    });
    tour.drive();
  }
}

