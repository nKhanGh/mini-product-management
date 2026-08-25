import { Routes } from '@angular/router';

import { authGuard } from './core/auth/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    title: 'Login | Mini Product Management',
    loadComponent: () => import('./features/auth/login-page').then((module) => module.LoginPage),
  },
  {
    path: 'products',
    title: 'Products | Mini Product Management',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/products/product-list-page').then((module) => module.ProductListPage),
  },
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'products',
  },
  {
    path: '**',
    title: 'Page not found | Mini Product Management',
    loadComponent: () => import('./shared/not-found-page').then((module) => module.NotFoundPage),
  },
];
