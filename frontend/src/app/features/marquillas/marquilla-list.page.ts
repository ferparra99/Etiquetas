import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { apiErrorMessage } from '../../core/api/api-error';
import { MarquillaApiService } from '../../core/api/marquilla-api.service';
import { LogFeature } from '../../core/logging/log-feature.decorator';
import { AppRoute, marquillaLink } from '../../core/navigation/app-route';
import { NavigationService } from '../../core/navigation/navigation.service';
import { ImportIssue, ImportReport, MarquillaResumen } from '../../domain/marquilla.model';
import {
  IMPORT_MAX_BYTES,
  IMPORT_TEMPLATE_URL,
  MARQUILLA_PAGE_SIZE,
  SEARCH_DEBOUNCE_MS,
} from '../../shared/constants/app.constants';
import { ActionButtonComponent } from '../../shared/ui/action-button.component';
import { IconButtonComponent } from '../../shared/ui/icon-button.component';

type ImportState = 'idle' | 'uploading' | 'done' | 'error';

/** P06 · Listado de marquillas: búsqueda, alta, edición e importación masiva desde Excel. */
@Component({
  selector: 'app-marquilla-list-page',
  standalone: true,
  imports: [IconButtonComponent, ActionButtonComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './marquilla-list.page.html',
  styleUrl: './marquilla-list.page.scss',
})
export class MarquillaListPage implements OnInit {
  private readonly api = inject(MarquillaApiService);
  private readonly navigation = inject(NavigationService);
  private timer: ReturnType<typeof setTimeout> | undefined;

  protected readonly templateUrl = IMPORT_TEMPLATE_URL;

  protected readonly query = signal('');
  protected readonly items = signal<MarquillaResumen[]>([]);
  protected readonly total = signal(0);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  private page = 0;

  protected readonly importState = signal<ImportState>('idle');
  protected readonly report = signal<ImportReport | null>(null);
  protected readonly importError = signal<string | null>(null);

  protected readonly hasMore = computed(() => this.items().length < this.total());
  protected readonly errors = computed(() => this.report()?.incidencias.filter((i) => !this.isWarning(i)) ?? []);
  protected readonly warnings = computed(() => this.report()?.incidencias.filter((i) => this.isWarning(i)) ?? []);

  ngOnInit(): void {
    void this.load(true);
  }

  protected valueOf(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  protected isWarning(issue: ImportIssue): boolean {
    return issue.mensaje.startsWith('ADVERTENCIA:');
  }

  protected onQuery(text: string): void {
    this.query.set(text);
    clearTimeout(this.timer);
    this.timer = setTimeout(() => void this.load(true), SEARCH_DEBOUNCE_MS);
  }

  protected async load(reset: boolean): Promise<void> {
    if (reset) {
      this.page = 0;
    }
    this.loading.set(true);
    this.error.set(null);
    try {
      const result = await firstValueFrom(this.api.buscarMarquillas(this.query().trim(), this.page, MARQUILLA_PAGE_SIZE));
      this.items.set(reset ? result.items : [...this.items(), ...result.items]);
      this.total.set(result.total);
    } catch (error) {
      this.error.set(apiErrorMessage(error));
    } finally {
      this.loading.set(false);
    }
  }

  protected more(): void {
    this.page += 1;
    void this.load(false);
  }

  protected goBack(): void {
    this.navigation.back(AppRoute.Scan);
  }

  protected capture(): void {
    void this.navigation.go(AppRoute.Scan);
  }

  protected create(): void {
    void this.navigation.go(AppRoute.MarquillaNew);
  }

  protected edit(item: MarquillaResumen): void {
    void this.navigation.open(marquillaLink(item.id));
  }

  protected chooseFile(input: HTMLInputElement): void {
    input.click();
  }

  protected closeReport(): void {
    this.importState.set('idle');
    this.report.set(null);
    this.importError.set(null);
  }

  /** Sube el Excel elegido; el backend lo procesa fila por fila y devuelve el reporte. */
  @LogFeature('importar-excel')
  protected async onFile(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) {
      return;
    }
    if (!file.name.toLowerCase().endsWith('.xlsx')) {
      this.fail('El archivo debe ser un Excel .xlsx');
      return;
    }
    if (file.size > IMPORT_MAX_BYTES) {
      this.fail('El archivo es demasiado grande (máximo 10 MB)');
      return;
    }
    this.importState.set('uploading');
    this.importError.set(null);
    this.report.set(null);
    try {
      this.report.set(await firstValueFrom(this.api.importarExcel(file)));
      this.importState.set('done');
      await this.load(true);
    } catch (error) {
      this.fail(apiErrorMessage(error));
    }
  }

  private fail(message: string): void {
    this.importError.set(message);
    this.importState.set('error');
  }
}
