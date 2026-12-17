import { Location } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { apiErrorMessage } from '../../core/api/api-error';
import { MarquillaApiService } from '../../core/api/marquilla-api.service';
import { LogFeature } from '../../core/logging/log-feature.decorator';
import { AppRoute, marquillaLink } from '../../core/navigation/app-route';
import { NavigationService } from '../../core/navigation/navigation.service';
import { CATALOGO, CatalogoItem, Marquilla, Puerto, Ubicacion } from '../../domain/marquilla.model';
import { MARQUILLA_LIMITS as LIMITS } from '../../shared/constants/app.constants';
import { ActionButtonComponent } from '../../shared/ui/action-button.component';
import { IconButtonComponent } from '../../shared/ui/icon-button.component';
import { EquipoPickerComponent } from './equipo-picker.component';
import {
  Direccion,
  EquipoRef,
  ExtremoFormValue,
  MarquillaFormValue,
  emptyExtremo,
  emptyExtremos,
  emptyForm,
  estadoDeExtremo,
  extremoTitle,
  fromMarquilla,
  invalidFields,
  nextOrden,
  toRequest,
  validate,
} from './marquilla-form.model';

/** P07 · Alta y edición de una marquilla (ruta `marquillas/nueva` o `marquillas/:id`). */
@Component({
  selector: 'app-marquilla-form-page',
  standalone: true,
  imports: [IconButtonComponent, ActionButtonComponent, EquipoPickerComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './marquilla-form.page.html',
  styleUrl: './marquilla-form.page.scss',
})
export class MarquillaFormPage implements OnInit {
  private readonly api = inject(MarquillaApiService);
  private readonly navigation = inject(NavigationService);
  private readonly route = inject(ActivatedRoute);
  private readonly location = inject(Location);

  protected readonly limits = LIMITS;
  protected readonly extremoTitle = extremoTitle;
  protected readonly estadoDeExtremo = estadoDeExtremo;

  protected readonly id = signal<number | null>(null);
  protected readonly formato = signal<string | null>(null);
  protected readonly form = signal<MarquillaFormValue>(emptyForm());
  protected readonly extremos = signal<ExtremoFormValue[]>(emptyExtremos());

  protected readonly tiposCable = signal<CatalogoItem[]>([]);
  protected readonly tiposEquipo = signal<CatalogoItem[]>([]);
  protected readonly tiposUbicacion = signal<CatalogoItem[]>([]);
  protected readonly ubicaciones = signal<Ubicacion[]>([]);
  private readonly puertos = signal<Record<number, Puerto[]>>({});

  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly saving = signal(false);
  protected readonly errors = signal<string[]>([]);
  protected readonly saved = signal(false);
  private readonly showFieldErrors = signal(false);

  protected readonly invalidFields = computed(() =>
    this.showFieldErrors() ? invalidFields(this.form(), this.extremos()) : new Set<string>(),
  );

  protected readonly isEdit = computed(() => this.id() !== null);
  protected readonly title = computed(() => (this.isEdit() ? 'Editar marquilla' : 'Nueva marquilla'));
  protected readonly canAddExtremo = computed(() => nextOrden(this.extremos()) !== null);

  ngOnInit(): void {
    void this.init();
  }

  protected valueOf(event: Event): string {
    return (event.target as HTMLInputElement | HTMLSelectElement).value;
  }

  protected isInvalid(field: string): boolean {
    return this.invalidFields().has(field);
  }

  protected extremoInvalid(orden: number, field: string): boolean {
    return this.invalidFields().has(`extremo:${orden}:${field}`);
  }

  protected capture(): void {
    void this.navigation.go(AppRoute.Scan);
  }

  protected checkedOf(event: Event): boolean {
    return (event.target as HTMLInputElement).checked;
  }

  protected puertosDe(extremo: ExtremoFormValue): Puerto[] {
    return extremo.equipo ? (this.puertos()[extremo.equipo.id] ?? []) : [];
  }

  private async init(): Promise<void> {
    try {
      const [cables, equipos, ubicacionesTipos, ubicaciones] = await Promise.all([
        firstValueFrom(this.api.catalogo(CATALOGO.tipoCable)),
        firstValueFrom(this.api.catalogo(CATALOGO.tipoEquipo)),
        firstValueFrom(this.api.catalogo(CATALOGO.tipoUbicacion)),
        firstValueFrom(this.api.ubicaciones()),
      ]);
      this.tiposCable.set(cables);
      this.tiposEquipo.set(equipos);
      this.tiposUbicacion.set(ubicacionesTipos);
      this.ubicaciones.set(ubicaciones);

      const idParam = this.route.snapshot.paramMap.get('id');
      if (idParam !== null) {
        const id = Number(idParam);
        if (!Number.isInteger(id) || id <= 0) {
          throw new Error('Marquilla no válida');
        }
        await this.loadMarquilla(await firstValueFrom(this.api.obtenerMarquilla(id)));
      } else {
        const texto = this.route.snapshot.queryParamMap.get('texto');
        if (texto) {
          this.form.set(emptyForm(texto.trim().slice(0, LIMITS.texto)));
        }
      }
    } catch (error) {
      this.loadError.set(apiErrorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  private async loadMarquilla(marquilla: Marquilla): Promise<void> {
    const { form, extremos } = fromMarquilla(marquilla);
    this.id.set(marquilla.id);
    this.formato.set(marquilla.formatoNombre);
    this.form.set(form);
    this.extremos.set(extremos);
    await Promise.all(extremos.filter((e) => e.equipo !== null).map((e) => this.loadPuertos(e.equipo as EquipoRef)));
  }

  private async loadPuertos(equipo: EquipoRef): Promise<void> {
    try {
      const list = await firstValueFrom(this.api.puertos(equipo.id));
      this.puertos.update((current) => ({ ...current, [equipo.id]: list }));
    } catch {
      // Las sugerencias de puertos son opcionales: si fallan, se puede escribir el código a mano.
    }
  }

  protected patchForm<K extends keyof MarquillaFormValue>(key: K, value: MarquillaFormValue[K]): void {
    this.form.update((current) => ({ ...current, [key]: value }));
    this.saved.set(false);
  }

  protected setTipoCable(value: string): void {
    this.patchForm('tipoCableId', value === '' ? null : Number(value));
  }

  protected patchExtremo<K extends keyof ExtremoFormValue>(orden: number, key: K, value: ExtremoFormValue[K]): void {
    this.extremos.update((list) => list.map((e) => (e.orden === orden ? { ...e, [key]: value } : e)));
    this.saved.set(false);
  }

  protected setDireccion(orden: number, value: string): void {
    this.patchExtremo(orden, 'direccion', (value === 'IN' || value === 'OUT' ? value : '') as Direccion);
  }

  protected setEquipo(orden: number, equipo: EquipoRef | null): void {
    this.extremos.update((list) =>
      list.map((e) => (e.orden === orden ? { ...e, equipo, puertoCodigo: equipo ? e.puertoCodigo : '' } : e)),
    );
    this.saved.set(false);
    if (equipo) {
      void this.loadPuertos(equipo);
    }
  }

  /** Si el código escrito ya existe en ese equipo, completa su alias y dirección. */
  protected setPuertoCodigo(extremo: ExtremoFormValue, value: string): void {
    this.patchExtremo(extremo.orden, 'puertoCodigo', value);
    const known = this.puertosDe(extremo).find((p) => p.codigo.toUpperCase() === value.trim().toUpperCase());
    if (known) {
      if (extremo.puertoAlias.trim() === '' && known.alias) {
        this.patchExtremo(extremo.orden, 'puertoAlias', known.alias);
      }
      if (extremo.direccion === '' && (known.direccion === 'IN' || known.direccion === 'OUT')) {
        this.patchExtremo(extremo.orden, 'direccion', known.direccion);
      }
    }
  }

  protected addExtremo(): void {
    const orden = nextOrden(this.extremos());
    if (orden !== null) {
      this.extremos.update((list) => [...list, emptyExtremo(orden)].sort((a, b) => a.orden - b.orden));
    }
  }

  protected removeExtremo(orden: number): void {
    if (this.extremos().length > 1) {
      this.extremos.update((list) => list.filter((e) => e.orden !== orden));
      this.saved.set(false);
    }
  }

  protected async reloadUbicaciones(): Promise<void> {
    try {
      this.ubicaciones.set(await firstValueFrom(this.api.ubicaciones()));
    } catch {
      // Si falla, el selector sigue funcionando con la lista anterior.
    }
  }

  protected goBack(): void {
    this.navigation.back(AppRoute.Marquillas);
  }

  @LogFeature('marquilla-guardar')
  protected async save(): Promise<void> {
    const problems = validate(this.form(), this.extremos());
    this.saved.set(false);
    if (problems.length > 0) {
      this.errors.set(problems);
      this.showFieldErrors.set(true);
      return;
    }
    this.showFieldErrors.set(false);
    this.saving.set(true);
    this.errors.set([]);
    try {
      const request = toRequest(this.form(), this.extremos());
      const currentId = this.id();
      const result =
        currentId === null
          ? await firstValueFrom(this.api.crearMarquilla(request))
          : await firstValueFrom(this.api.actualizarMarquilla(currentId, request));
      await this.loadMarquilla(result);
      if (currentId === null) {
        this.location.replaceState(marquillaLink(result.id));
      }
      this.saved.set(true);
    } catch (error) {
      this.errors.set([apiErrorMessage(error)]);
    } finally {
      this.saving.set(false);
    }
  }
}
