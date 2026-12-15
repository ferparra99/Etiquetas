import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { designPx } from '../util/design-units';

export type IconName =
  | 'alert' | 'arrow-left' | 'audio-interface' | 'blackbox' | 'cam' | 'camera' | 'camera-off'
  | 'capture-card' | 'check-circle' | 'console' | 'corner-bl' | 'corner-br' | 'corner-tl'
  | 'corner-tr' | 'desk' | 'encoder' | 'ethernet-port' | 'frame' | 'info' | 'list' | 'mic'
  | 'mixer' | 'monitor' | 'nas' | 'network-switch' | 'patch-panel' | 'pc' | 'pencil' | 'plug' | 'plus'
  | 'preamp' | 'refresh-cw' | 'router' | 'scan' | 'scan-text' | 'sdi-converter' | 'search'
  | 'server' | 'stage-box' | 'switcher' | 'upload';

/** Icono SVG exportado de Figma (public/icons). Tamaño en px de diseño, escalado con `--u`. */
@Component({
  selector: 'app-icon',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<img [src]="src()" alt="" draggable="false" [style.width]="w()" [style.height]="h()" />`,
  styles: [':host { display: inline-flex; flex: none; line-height: 0; } img { display: block; max-width: none; }'],
})
export class AppIconComponent {
  readonly name = input.required<IconName>();
  readonly width = input(32);
  readonly height = input<number | undefined>(undefined);

  protected readonly src = computed(() => `icons/${this.name()}.svg`);
  protected readonly w = computed(() => designPx(this.width()));
  protected readonly h = computed(() => designPx(this.height() ?? this.width()));
}
