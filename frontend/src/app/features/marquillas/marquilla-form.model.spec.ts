import { Marquilla } from '../../domain/marquilla.model';
import {
  emptyExtremo,
  emptyExtremos,
  emptyForm,
  estadoDeExtremo,
  fromMarquilla,
  nextOrden,
  parseLongitud,
  toRequest,
  validate,
} from './marquilla-form.model';

describe('marquilla-form.model', () => {
  it('prellena el texto y deja dos extremos vacíos al empezar', () => {
    expect(emptyForm('ABC 1').textoCompleto).toBe('ABC 1');
    expect(emptyExtremos().map((e) => e.orden)).toEqual([1, 2]);
  });

  it('pide el texto impreso y no deja pasar un puerto sin equipo', () => {
    const extremo = { ...emptyExtremo(1), puertoCodigo: '06' };
    const errors = validate(emptyForm(''), [extremo]);
    expect(errors).toContain('El texto impreso es obligatorio');
    expect(errors).toContain('Extremo 1: para indicar un puerto hay que elegir primero el equipo');
  });

  it('valida la longitud aceptando coma decimal', () => {
    expect(parseLongitud('12,5')).toBe(12.5);
    expect(parseLongitud('')).toBeNull();
    expect(parseLongitud('abc')).toBe('invalid');
    expect(validate({ ...emptyForm('T'), longitud: '10000' }, emptyExtremos()).length).toBe(1);
    expect(validate({ ...emptyForm('T'), longitud: '12,5' }, emptyExtremos())).toEqual([]);
  });

  it('arma la solicitud: recorta, convierte vacíos en null y envía el equipo elegido', () => {
    const extremo = {
      ...emptyExtremo(1),
      textoOriginal: ' PP A 01 ',
      equipo: { id: 5, codigo: 'PP A', ubicacion: null, tipo: null },
      puertoCodigo: '06',
      direccion: 'OUT' as const,
    };
    const request = toRequest({ ...emptyForm(' X12345 ABC '), longitud: '3,5', medio: ' UTP ' }, [extremo, emptyExtremo(2)]);
    expect(request.textoCompleto).toBe('X12345 ABC');
    expect(request.codigo).toBeNull();
    expect(request.medio).toBe('UTP');
    expect(request.longitudM).toBe(3.5);
    expect(request.extremos[0]).toEqual({
      orden: 1,
      textoOriginal: 'PP A 01',
      detalle: null,
      equipoId: 5,
      puertoCodigo: '06',
      puertoAlias: null,
      direccion: 'OUT',
    });
    expect(request.extremos[1].equipoId).toBeNull();
  });

  it('calcula el siguiente orden libre y el estado del extremo', () => {
    expect(nextOrden(emptyExtremos())).toBe(3);
    expect(nextOrden([...emptyExtremos(), emptyExtremo(3)])).toBeNull();
    expect(estadoDeExtremo(emptyExtremo(1))).toBe('PENDIENTE');
    expect(estadoDeExtremo({ ...emptyExtremo(1), puertoAlias: 'ALIAS' })).toBe('RESUELTO');
  });

  it('carga una marquilla existente en el formulario', () => {
    const marquilla: Marquilla = {
      id: 1,
      codigo: 'X12345',
      textoCompleto: 'X12345 ABC',
      formatoId: null,
      formatoNombre: null,
      tipoCableId: 10,
      tipoCableNombre: 'Datos',
      medio: null,
      longitudM: 12.5,
      activo: false,
      extremos: [
        {
          orden: 1,
          textoOriginal: 'PP A 01',
          estadoResolucion: 'RESUELTO',
          detalle: null,
          equipoId: 5,
          equipoCodigo: 'PP A',
          puertoId: 9,
          puertoCodigo: '06',
          puertoAlias: null,
          direccion: 'IN',
        },
      ],
    };
    const { form, extremos } = fromMarquilla(marquilla);
    expect(form.longitud).toBe('12.5');
    expect(form.activo).toBeFalse();
    expect(extremos[0].equipo?.codigo).toBe('PP A');
    expect(extremos[0].direccion).toBe('IN');
  });
});
