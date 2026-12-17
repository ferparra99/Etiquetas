/** Modelos de la gestión de marquillas: reflejan las respuestas del backend (esquema V1). */

export interface CatalogoItem {
  id: number;
  codigo: string;
  nombre: string;
}

export interface Ubicacion {
  id: number;
  codigo: string;
  nombre: string | null;
  alias: string | null;
  tipoId: number;
  tipoNombre: string;
}

export interface Equipo {
  id: number;
  codigo: string;
  tipoId: number;
  tipoNombre: string;
  ubicacionId: number | null;
  ubicacionCodigo: string | null;
}

export interface Puerto {
  id: number;
  codigo: string;
  direccion: string | null;
  alias: string | null;
}

export type EstadoResolucion = 'RESUELTO' | 'PENDIENTE';

export interface Extremo {
  orden: number;
  textoOriginal: string | null;
  estadoResolucion: EstadoResolucion;
  detalle: string | null;
  equipoId: number | null;
  equipoCodigo: string | null;
  puertoId: number | null;
  puertoCodigo: string | null;
  puertoAlias: string | null;
  direccion: string | null;
}

export interface Marquilla {
  id: number;
  codigo: string;
  textoCompleto: string;
  formatoId: number | null;
  formatoNombre: string | null;
  tipoCableId: number | null;
  tipoCableNombre: string | null;
  medio: string | null;
  longitudM: number | null;
  activo: boolean;
  extremos: Extremo[];
}

export interface MarquillaResumen {
  id: number;
  codigo: string;
  textoCompleto: string;
  tipoCable: string | null;
  activo: boolean;
  origen: string | null;
  destino: string | null;
}

export interface PageResult<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
}

export interface ExtremoRequest {
  orden: number;
  textoOriginal: string | null;
  detalle: string | null;
  equipoId: number | null;
  puertoCodigo: string | null;
  puertoAlias: string | null;
  direccion: string | null;
}

export interface MarquillaRequest {
  codigo: string | null;
  textoCompleto: string;
  tipoCableId: number | null;
  medio: string | null;
  longitudM: number | null;
  activo: boolean;
  extremos: ExtremoRequest[];
}

export interface CreateEquipoRequest {
  tipoId: number;
  codigo: string;
  ubicacionId: number | null;
  ubicacionCodigo: string | null;
  ubicacionTipoId: number | null;
}

export interface ImportIssue {
  fila: number;
  columna: string | null;
  datoCrudo: string | null;
  mensaje: string;
}

export interface ImportSummary {
  id: number;
  archivoNombre: string;
  estado: string;
  totalFilas: number;
  filasOk: number;
  filasError: number;
  creado: string;
  finalizado: string | null;
}

export interface ImportReport {
  resumen: ImportSummary;
  creadas: number;
  actualizadas: number;
  incidencias: ImportIssue[];
}

export const CATALOGO = {
  tipoCable: 'TIPO_CABLE',
  tipoUbicacion: 'TIPO_UBICACION',
  tipoEquipo: 'TIPO_EQUIPO',
} as const;
