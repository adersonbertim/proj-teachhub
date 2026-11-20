import { isPlatformBrowser } from '@angular/common';
import { inject, PLATFORM_ID } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../core/services/auth/auth.service';
import { catchError, map, of } from 'rxjs';
import Swal from 'sweetalert2';

export const adminGuard: CanActivateFn = () => {
  const platformId = inject(PLATFORM_ID);
  const router = inject(Router);

  if (!isPlatformBrowser(platformId)) {
    return true;
  }

  return inject(AuthService).sincronizarPermissao().pipe(
    map(administrador => administrador ? true : router.createUrlTree(['/home'])),
    catchError(erro => {
      if (erro.status === 401) return of(router.createUrlTree(['/login']));
      void Swal.fire('Não foi possível verificar sua permissão',
        'Verifique a conexão com o servidor e tente novamente.', 'error');
      return of(false);
    })
  );
};
