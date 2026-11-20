import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { MaterialModule } from '../../material-module';
import { AuthService } from '../../core/services/auth/auth.service';

@Component({
  selector: 'app-home',
  imports: [CommonModule, MaterialModule],
  templateUrl: './home.component.html',
  styleUrl: './home.component.scss'
})
export class HomeComponent implements OnInit {
  title= 'Pagina Inicial';
  constructor(private router : Router, private authService: AuthService){}

  get administrador(): boolean {
    return this.authService.isAdmin();
  }

  ngOnInit(): void {
    this.authService.sincronizarPermissao().subscribe({ error: () => {
      // Não exibe o card administrativo quando a permissão não pode ser confirmada.
    } });
  }


  navegarPara(route: string){
    this.router.navigate([route]);
  }
}
