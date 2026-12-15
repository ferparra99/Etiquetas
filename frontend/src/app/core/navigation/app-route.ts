/** Rutas de la app y su pantalla en Figma. Fuente única: nadie escribe paths a mano. */
export const AppRoute = {
  /** P01 · Escaneo cable (pantalla principal) */
  Scan: '',
  /** P02 · Resultado de consulta */
  Result: 'resultado',
  /** P03 · Ingreso manual */
  Manual: 'manual',
  /** P04 · Marquilla no registrada */
  Unregistered: 'no-registrada',
  /** P05 · Cámara sin permiso */
  CameraPermission: 'permiso-camara',
  /** P06 · Listado de marquillas (alta, edición e importación de Excel) */
  Marquillas: 'marquillas',
  /** P07 · Alta de marquilla */
  MarquillaNew: 'marquillas/nueva',
  /** P07 · Edición de marquilla (patrón de ruta; el enlace real sale de `marquillaLink`) */
  MarquillaEdit: 'marquillas/:id',
} as const;

export type AppRouteValue = (typeof AppRoute)[keyof typeof AppRoute];

export const routeLink = (route: AppRouteValue): string => `/${route}`;

/** Enlace a la edición de una marquilla concreta. */
export const marquillaLink = (id: number): string => `/${AppRoute.Marquillas}/${id}`;
