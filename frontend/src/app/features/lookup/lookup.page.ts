import {
  AfterViewInit, ChangeDetectionStrategy, Component, ElementRef, computed, inject, signal, viewChild,
} from '@angular/core';
import { toUserMessage } from '../../core/api/error-message';
import { CableLookupFacade } from '../../core/lookup/cable-lookup.facade';
import { LookupSessionStore, LookupSource } from '../../core/lookup/lookup-session.store';
import { AppRoute } from '../../core/navigation/app-route';
import { NavigationService } from '../../core/navigation/navigation.service';
import { ActionButtonComponent } from '../../shared/ui/action-button.component';
import { IconButtonComponent } from '../../shared/ui/icon-button.component';
import { designFont, fitFontSize } from '../../shared/util/design-units';

/** P03/P04 · Consulta por código: entrada manual y "marquilla no registrada" en una sola pantalla. */
@Component({
  selector: 'app-lookup-page',
  standalone: true,
  imports: [IconButtonComponent, ActionButtonComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './lookup.page.html',
  styleUrl: './lookup.page.scss',
})
export class LookupPage implements AfterViewInit {
  private readonly lookup = inject(CableLookupFacade);
  private readonly store = inject(LookupSessionStore);
  private readonly navigation = inject(NavigationService);
  private readonly input = viewChild.required<ElementRef<HTMLInputElement>>('codeInput');

  /** Sesión sin coincidencia exacta: la pantalla muestra el estado "no registrada". */
  protected readonly notFound = computed(() => {
    const current = this.store.session();
    return current && !current.response.exact ? current : null;
  });
  protected readonly suggestion = computed(() => this.notFound()?.response.candidates[0] ?? null);
  protected readonly readingLabel = computed(() =>
    this.notFound()?.source === 'manual' ? 'Código ingresado' : 'Lectura de la cámara',
  );

  protected readonly code = signal(this.initialCode());
  private readonly source = signal<LookupSource>(this.initialSource());
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly canConsult = computed(() => this.code().trim().length > 0 && !this.busy());
  protected readonly codeFont = computed(() => designFont(fitFontSize(50, this.code().length, 21, 26)));
  protected readonly suggestionFont = computed(() =>
    designFont(fitFontSize(42, this.suggestion()?.cable.code.length ?? 0, 22, 22)),
  );

  ngAfterViewInit(): void {
    if (!this.notFound()) {
      this.store.setManualDraft('');
      this.input().nativeElement.focus();
    }
  }

  protected openMarquillas(): void {
    void this.navigation.go(AppRoute.Marquillas);
  }

  protected capture(): void {
    void this.navigation.go(AppRoute.Scan);
  }

  protected onInput(event: Event): void {
    this.code.set((event.target as HTMLInputElement).value);
    this.source.set('manual');
    this.error.set(null);
  }

  protected async consult(): Promise<void> {
    if (!this.canConsult()) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    try {
      await this.lookup.lookup(this.code(), this.source());
    } catch (error) {
      this.error.set(toUserMessage(error, 'No se pudo consultar la marquilla. Intenta de nuevo.'));
    } finally {
      this.busy.set(false);
    }
  }

  protected useSuggestion(): void {
    const suggestion = this.suggestion();
    if (!suggestion) {
      return;
    }
    this.code.set(suggestion.cable.code);
    this.source.set('manual');
    this.error.set(null);
    this.input().nativeElement.focus();
  }

  protected registerLabel(): void {
    const text = this.code().trim();
    void this.navigation.goWithQuery(AppRoute.MarquillaNew, text ? { texto: text } : {});
  }

  protected scanAgain(): void {
    this.store.clear();
    void this.navigation.go(AppRoute.Scan);
  }

  private initialCode(): string {
    const current = this.store.session();
    if (current && !current.response.exact) {
      return current.query;
    }
    return this.store.manualDraft();
  }

  private initialSource(): LookupSource {
    const current = this.store.session();
    if (current && !current.response.exact) {
      return current.source;
    }
    return 'manual';
  }
}
