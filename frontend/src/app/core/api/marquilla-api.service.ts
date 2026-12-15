import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CatalogoItem,
  CreateEquipoRequest,
  Equipo,
  ImportReport,
  ImportSummary,
  Marquilla,
  MarquillaRequest,
  MarquillaResumen,
  PageResult,
  Puerto,
  Ubicacion,
} from '../../domain/marquilla.model';

/** Puerto de salida HTTP de la gestión de marquillas (formulario e importación de Excel). */
@Injectable({ providedIn: 'root' })
export class MarquillaApiService {
  private readonly http = inject(HttpClient);

  catalogo(clave: string): Observable<CatalogoItem[]> {
    return this.http.get<CatalogoItem[]>(`/api/catalogos/${clave}`);
  }

  ubicaciones(): Observable<Ubicacion[]> {
    return this.http.get<Ubicacion[]>('/api/ubicaciones');
  }

  buscarEquipos(texto: string): Observable<Equipo[]> {
    return this.http.get<Equipo[]>('/api/equipos', { params: { q: texto } });
  }

  crearEquipo(request: CreateEquipoRequest): Observable<Equipo> {
    return this.http.post<Equipo>('/api/equipos', request);
  }

  puertos(equipoId: number): Observable<Puerto[]> {
    return this.http.get<Puerto[]>(`/api/equipos/${equipoId}/puertos`);
  }

  buscarMarquillas(texto: string, page: number, size: number): Observable<PageResult<MarquillaResumen>> {
    const params = new HttpParams().set('q', texto).set('page', page).set('size', size);
    return this.http.get<PageResult<MarquillaResumen>>('/api/marquillas', { params });
  }

  obtenerMarquilla(id: number): Observable<Marquilla> {
    return this.http.get<Marquilla>(`/api/marquillas/${id}`);
  }

  crearMarquilla(request: MarquillaRequest): Observable<Marquilla> {
    return this.http.post<Marquilla>('/api/marquillas', request);
  }

  actualizarMarquilla(id: number, request: MarquillaRequest): Observable<Marquilla> {
    return this.http.put<Marquilla>(`/api/marquillas/${id}`, request);
  }

  importarExcel(archivo: File): Observable<ImportReport> {
    const form = new FormData();
    form.append('archivo', archivo, archivo.name);
    return this.http.post<ImportReport>('/api/importaciones', form);
  }

  ultimasImportaciones(): Observable<ImportSummary[]> {
    return this.http.get<ImportSummary[]>('/api/importaciones');
  }
}
