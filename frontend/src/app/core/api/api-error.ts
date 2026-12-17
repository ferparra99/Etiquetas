import { HttpErrorResponse } from '@angular/common/http';

const FALLBACK = 'No se pudo completar la operación. Inténtalo de nuevo.';
const OFFLINE = 'No hay conexión con el servidor.';

/** Mensaje legible para el usuario a partir de un error HTTP (el backend responde con `ProblemDetail.detail`). */
export function apiErrorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return OFFLINE;
    }
    const body = error.error as { detail?: unknown } | null;
    if (body && typeof body.detail === 'string' && body.detail.trim()) {
      return body.detail;
    }
    if (error.status === 413) {
      return 'El archivo es demasiado grande (máximo 10 MB).';
    }
  }
  return FALLBACK;
}
