import { Routes } from '@angular/router';
import { resultGuard } from './core/lookup/lookup.guards';
import { AppRoute } from './core/navigation/app-route';

/** Una ruta por pantalla (P01–P05 del diseño de Figma; P06–P07 gestión de marquillas), cargadas bajo demanda. */
export const routes: Routes = [
  {
    path: AppRoute.Scan,
    pathMatch: 'full',
    loadComponent: () => import('./features/scan/scan.page').then((m) => m.ScanPage),
  },
  {
    path: AppRoute.Result,
    canActivate: [resultGuard],
    loadComponent: () => import('./features/result/result.page').then((m) => m.ResultPage),
  },
  {
    path: AppRoute.Manual,
    loadComponent: () => import('./features/lookup/lookup.page').then((m) => m.LookupPage),
  },
  { path: AppRoute.LegacyUnregistered, redirectTo: AppRoute.Manual },
  {
    path: AppRoute.CameraPermission,
    loadComponent: () =>
      import('./features/camera-permission/camera-permission.page').then((m) => m.CameraPermissionPage),
  },
  {
    path: AppRoute.Marquillas,
    pathMatch: 'full',
    loadComponent: () => import('./features/marquillas/marquilla-list.page').then((m) => m.MarquillaListPage),
  },
  {
    path: AppRoute.MarquillaNew,
    loadComponent: () => import('./features/marquillas/marquilla-form.page').then((m) => m.MarquillaFormPage),
  },
  {
    path: AppRoute.MarquillaEdit,
    loadComponent: () => import('./features/marquillas/marquilla-form.page').then((m) => m.MarquillaFormPage),
  },
  { path: '**', redirectTo: AppRoute.Scan },
];
