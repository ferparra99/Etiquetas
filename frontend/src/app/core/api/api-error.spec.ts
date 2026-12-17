import { HttpErrorResponse } from '@angular/common/http';
import { apiErrorMessage } from './api-error';

describe('apiErrorMessage', () => {
  it('usa el detalle que envía el backend', () => {
    const error = new HttpErrorResponse({ status: 409, error: { detail: 'Ya existe una marquilla con el código X' } });
    expect(apiErrorMessage(error)).toBe('Ya existe una marquilla con el código X');
  });

  it('avisa cuando no hay conexión o el archivo es muy grande', () => {
    expect(apiErrorMessage(new HttpErrorResponse({ status: 0 }))).toContain('conexión');
    expect(apiErrorMessage(new HttpErrorResponse({ status: 413 }))).toContain('10 MB');
  });

  it('usa un mensaje genérico para cualquier otro error', () => {
    expect(apiErrorMessage(new Error('x'))).toContain('Inténtalo de nuevo');
  });
});
