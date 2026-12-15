import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { apiErrorMessage } from '../../core/api/api-error';
import { MarquillaApiService } from '../../core/api/marquilla-api.service';
import { LogFeature } from '../../core/logging/log-feature.decorator';
import { CatalogoItem, Equipo, Ubicacion } from '../../domain/marquilla.model';
import { SEARCH_DEBOUNCE_MS } from '../../shared/constants/app.constants';
import { EquipoRef } from './marquilla-form.model';

let nextId = 0;

const toRef = (e: Equipo): EquipoRef => ({
  id: e.id,
  codigo: e.codigo,
  ubicacion: e.ubicacionCodigo,
  tipo: e.tipoNombre,
});

/** Elige un equipo existente (búsqueda) o crea uno nuevo —y su ubicación si hace falta— sin salir del formulario. */
@Component({
  selector: 'app-equipo-picker',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './equipo-picker.component.html',
  styleUrl: './equipo-picker.component.scss',
})
export class EquipoPickerComponent {
  private readonly api = inject(MarquillaApiService);
  private timer: ReturnType<typeof setTimeout> | undefined;

  protected readonly uid = `equipo-picker-${nextId++}`;

  readonly selected = input<EquipoRef | null>(null);
  readonly tiposEquipo = input.required<CatalogoItem[]>();
  readonly tiposUbicacion = input.required<CatalogoItem[]>();
  readonly ubicaciones = input.required<Ubicacion[]>();

  readonly selectedChange = output<EquipoRef | null>();
  /** Avisa que se creó una ubicación nueva para que el formulario recargue la lista. */
  readonly ubicacionCreada = output<void>();

  protected readonly query = signal('');
  protected readonly results = signal<Equipo[]>([]);
  protected readonly open = signal(false);
  protected readonly searching = signal(false);

  protected readonly creating = signal(false);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly newCodigo = signal('');
  protected readonly newTipoId = signal<number | null>(null);
  protected readonly newUbicacionCodigo = signal('');
  protected readonly newUbicacionTipoId = signal<number | null>(null);

  /** Si el código de ubicación escrito no existe, hay que pedir su tipo para crearla. */
  protected readonly needsLocationType = computed(() => {
    const code = this.newUbicacionCodigo().trim().toUpperCase();
    return code !== '' && !this.ubicaciones().some((u) => u.codigo.toUpperCase() === code);
  });

  protected valueOf(event: Event): string {
    return (event.target as HTMLInputElement | HTMLSelectElement).value;
  }

  protected numberOf(event: Event): number | null {
    const value = this.valueOf(event);
    return value === '' ? null : Number(value);
  }

  protected meta(ref: EquipoRef): string {
    return [ref.tipo, ref.ubicacion].filter((part): part is string => !!part).join(' · ');
  }

  protected onQuery(text: string): void {
    this.query.set(text);
    this.open.set(true);
    clearTimeout(this.timer);
    this.timer = setTimeout(() => void this.search(), SEARCH_DEBOUNCE_MS);
  }

  protected onFocus(): void {
    this.open.set(true);
    if (this.results().length === 0) {
      void this.search();
    }
  }

  private async search(): Promise<void> {
    this.searching.set(true);
    try {
      this.results.set(await firstValueFrom(this.api.buscarEquipos(this.query().trim())));
      this.error.set(null);
    } catch (error) {
      this.error.set(apiErrorMessage(error));
    } finally {
      this.searching.set(false);
    }
  }

  protected choose(equipo: Equipo): void {
    this.selectedChange.emit(toRef(equipo));
    this.open.set(false);
    this.query.set('');
  }

  protected clear(): void {
    this.selectedChange.emit(null);
  }

  protected startCreate(): void {
    this.creating.set(true);
    this.open.set(false);
    this.error.set(null);
    this.newCodigo.set(this.query().trim());
  }

  protected cancelCreate(): void {
    this.creating.set(false);
    this.error.set(null);
  }

  @LogFeature('equipo-crear')
  protected async create(): Promise<void> {
    const tipoId = this.newTipoId();
    if (this.newCodigo().trim() === '' || tipoId === null) {
      this.error.set('Escribe el código del equipo y elige su tipo');
      return;
    }
    const locationCode = this.newUbicacionCodigo().trim();
    if (this.needsLocationType() && this.newUbicacionTipoId() === null) {
      this.error.set('Elige el tipo de la ubicación nueva');
      return;
    }
    const existingLocation = this.ubicaciones().find((u) => u.codigo.toUpperCase() === locationCode.toUpperCase());
    this.saving.set(true);
    this.error.set(null);
    try {
      const equipo = await firstValueFrom(
        this.api.crearEquipo({
          tipoId,
          codigo: this.newCodigo().trim(),
          ubicacionId: existingLocation?.id ?? null,
          ubicacionCodigo: existingLocation || locationCode === '' ? null : locationCode,
          ubicacionTipoId: existingLocation ? null : this.newUbicacionTipoId(),
        }),
      );
      if (this.needsLocationType()) {
        this.ubicacionCreada.emit();
      }
      this.selectedChange.emit(toRef(equipo));
      this.resetCreate();
    } catch (error) {
      this.error.set(apiErrorMessage(error));
    } finally {
      this.saving.set(false);
    }
  }

  private resetCreate(): void {
    this.creating.set(false);
    this.newCodigo.set('');
    this.newTipoId.set(null);
    this.newUbicacionCodigo.set('');
    this.newUbicacionTipoId.set(null);
    this.query.set('');
  }
}
