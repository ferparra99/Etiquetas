import { MARQUILLA_LIMITS as LIMITS } from '../../shared/constants/app.constants';
import { EstadoResolucion, ExtremoRequest, Marquilla, MarquillaRequest } from '../../domain/marquilla.model';

/** Equipo elegido en un extremo (solo lo necesario para mostrarlo y enviarlo). */
export interface EquipoRef {
  id: number;
  codigo: string;
  ubicacion: string | null;
  tipo: string | null;
}

export type Direccion = '' | 'IN' | 'OUT';

export interface MarquillaFormValue {
  codigo: string;
  textoCompleto: string;
  tipoCableId: number | null;
  medio: string;
  /** Texto tal como lo escribió el usuario (admite coma decimal). */
  longitud: string;
  activo: boolean;
}

export interface ExtremoFormValue {
  orden: number;
  textoOriginal: string;
  detalle: string;
  equipo: EquipoRef | null;
  puertoCodigo: string;
  puertoAlias: string;
  direccion: Direccion;
}

/** Etiqueta del extremo según su orden (1 = origen, 2 = destino). */
export const extremoTitle = (orden: number): string =>
  orden === 1 ? 'Extremo 1 · Origen' : orden === 2 ? 'Extremo 2 · Destino' : `Extremo ${orden}`;

export const emptyExtremo = (orden: number): ExtremoFormValue => ({
  orden,
  textoOriginal: '',
  detalle: '',
  equipo: null,
  puertoCodigo: '',
  puertoAlias: '',
  direccion: '',
});

export const emptyForm = (texto = ''): MarquillaFormValue => ({
  codigo: '',
  textoCompleto: texto,
  tipoCableId: null,
  medio: '',
  longitud: '',
  activo: true,
});

export const emptyExtremos = (): ExtremoFormValue[] => [emptyExtremo(1), emptyExtremo(2)];

/** Siguiente orden libre (1–3) o `null` si ya están los tres extremos. */
export function nextOrden(extremos: readonly ExtremoFormValue[]): number | null {
  for (let orden = 1; orden <= LIMITS.maxExtremos; orden++) {
    if (!extremos.some((e) => e.orden === orden)) {
      return orden;
    }
  }
  return null;
}

const blankToNull = (text: string): string | null => (text.trim() === '' ? null : text.trim());

/** `null` = vacío; `'invalid'` = no es un número. Acepta coma o punto decimal. */
export function parseLongitud(text: string): number | null | 'invalid' {
  const clean = text.trim().replace(',', '.');
  if (clean === '') {
    return null;
  }
  const value = Number(clean);
  return Number.isFinite(value) ? value : 'invalid';
}

/** Estado con el que el backend guardará el extremo: resuelto si hay equipo o un alias que pueda encontrarse. */
export function estadoDeExtremo(extremo: ExtremoFormValue): EstadoResolucion {
  return extremo.equipo !== null || extremo.puertoAlias.trim() !== '' ? 'RESUELTO' : 'PENDIENTE';
}

const tooLong = (label: string, text: string, max: number): string | null =>
  text.trim().length > max ? `${label} no puede pasar de ${max} caracteres` : null;

/** Mismas reglas que el backend (`MarquillaValidator`) para avisar antes de enviar. */
export function validate(form: MarquillaFormValue, extremos: readonly ExtremoFormValue[]): string[] {
  const errors: (string | null)[] = [];
  errors.push(form.textoCompleto.trim() === '' ? 'El texto impreso es obligatorio' : null);
  errors.push(tooLong('El texto impreso', form.textoCompleto, LIMITS.texto));
  errors.push(tooLong('El código', form.codigo, LIMITS.codigo));
  errors.push(tooLong('El medio', form.medio, LIMITS.medio));

  const longitud = parseLongitud(form.longitud);
  if (longitud === 'invalid' || (longitud !== null && (longitud < 0 || longitud > LIMITS.longitudMax))) {
    errors.push('La longitud debe ser un número entre 0 y 9999,99 metros');
  }
  if (extremos.length === 0) {
    errors.push('La marquilla necesita al menos un extremo');
  }
  for (const e of extremos) {
    const name = `Extremo ${e.orden}: `;
    errors.push(tooLong(`${name}el texto impreso`, e.textoOriginal, LIMITS.textoExtremo));
    errors.push(tooLong(`${name}el detalle`, e.detalle, LIMITS.detalle));
    errors.push(tooLong(`${name}el puerto`, e.puertoCodigo, LIMITS.puerto));
    errors.push(tooLong(`${name}el alias del puerto`, e.puertoAlias, LIMITS.puerto));
    if (e.puertoCodigo.trim() !== '' && e.equipo === null) {
      errors.push(`${name}para indicar un puerto hay que elegir primero el equipo`);
    }
  }
  return errors.filter((message): message is string => message !== null);
}

/** Arma lo que se envía al backend. Debe llamarse solo si `validate` no devolvió errores. */
export function toRequest(form: MarquillaFormValue, extremos: readonly ExtremoFormValue[]): MarquillaRequest {
  const longitud = parseLongitud(form.longitud);
  return {
    codigo: blankToNull(form.codigo),
    textoCompleto: form.textoCompleto.trim(),
    tipoCableId: form.tipoCableId,
    medio: blankToNull(form.medio),
    longitudM: longitud === 'invalid' ? null : longitud,
    activo: form.activo,
    extremos: extremos.map(toExtremoRequest),
  };
}

function toExtremoRequest(e: ExtremoFormValue): ExtremoRequest {
  return {
    orden: e.orden,
    textoOriginal: blankToNull(e.textoOriginal),
    detalle: blankToNull(e.detalle),
    equipoId: e.equipo?.id ?? null,
    puertoCodigo: blankToNull(e.puertoCodigo),
    puertoAlias: blankToNull(e.puertoAlias),
    direccion: e.direccion === '' ? null : e.direccion,
  };
}

/** Carga una marquilla existente en el formulario. */
export function fromMarquilla(m: Marquilla): { form: MarquillaFormValue; extremos: ExtremoFormValue[] } {
  const form: MarquillaFormValue = {
    codigo: m.codigo,
    textoCompleto: m.textoCompleto,
    tipoCableId: m.tipoCableId,
    medio: m.medio ?? '',
    longitud: m.longitudM === null ? '' : String(m.longitudM),
    activo: m.activo,
  };
  const extremos = m.extremos.map(
    (e): ExtremoFormValue => ({
      orden: e.orden,
      textoOriginal: e.textoOriginal ?? '',
      detalle: e.detalle ?? '',
      equipo: e.equipoId === null ? null : { id: e.equipoId, codigo: e.equipoCodigo ?? '', ubicacion: null, tipo: null },
      puertoCodigo: e.puertoCodigo ?? '',
      puertoAlias: e.puertoAlias ?? '',
      direccion: e.direccion === 'IN' || e.direccion === 'OUT' ? e.direccion : '',
    }),
  );
  return { form, extremos: extremos.length > 0 ? extremos : emptyExtremos() };
}
