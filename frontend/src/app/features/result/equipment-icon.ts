import { Injectable, InjectionToken, inject } from '@angular/core';
import { IconName } from '../../shared/ui/app-icon.component';

/** Ilustración de un extremo y su posición dentro de la tarjeta (medidas del mock, px de diseño). */
export interface EquipmentIcon {
  readonly name: IconName;
  readonly width: number;
  readonly height: number;
  /** Espacio sobre la ilustración. */
  readonly padTop: number;
  /** Espacio entre la ilustración y el rol (Origen/Destino). */
  readonly gapAfter: number;
  readonly align: 'center' | 'start';
}

export const EQUIPMENT_ICONS = {
  desk: { name: 'desk', width: 131, height: 104, padTop: 44, gapAfter: 31, align: 'center' },
  patchPanel: { name: 'patch-panel', width: 161, height: 41, padTop: 74, gapAfter: 34, align: 'start' },
  generic: { name: 'ethernet-port', width: 52, height: 52, padTop: 70, gapAfter: 34, align: 'center' },
  router: { name: 'router', width: 150, height: 94, padTop: 44, gapAfter: 31, align: 'center' },
  networkSwitch: { name: 'network-switch', width: 160, height: 80, padTop: 52, gapAfter: 31, align: 'start' },
  encoder: { name: 'encoder', width: 150, height: 94, padTop: 44, gapAfter: 31, align: 'center' },
  pc: { name: 'pc', width: 120, height: 103, padTop: 40, gapAfter: 31, align: 'center' },
  frame: { name: 'frame', width: 118, height: 110, padTop: 34, gapAfter: 31, align: 'center' },
  server: { name: 'server', width: 92, height: 109, padTop: 36, gapAfter: 31, align: 'center' },
  nas: { name: 'nas', width: 110, height: 102, padTop: 40, gapAfter: 31, align: 'center' },
  console: { name: 'console', width: 150, height: 84, padTop: 48, gapAfter: 31, align: 'start' },
  mixer: { name: 'mixer', width: 140, height: 93, padTop: 44, gapAfter: 31, align: 'center' },
  audioInterface: { name: 'audio-interface', width: 140, height: 75, padTop: 54, gapAfter: 31, align: 'center' },
  preamp: { name: 'preamp', width: 140, height: 75, padTop: 54, gapAfter: 31, align: 'center' },
  mic: { name: 'mic', width: 80, height: 116, padTop: 30, gapAfter: 31, align: 'center' },
  monitor: { name: 'monitor', width: 140, height: 103, padTop: 40, gapAfter: 31, align: 'center' },
  switcher: { name: 'switcher', width: 150, height: 94, padTop: 44, gapAfter: 31, align: 'center' },
  camera: { name: 'camera', width: 140, height: 84, padTop: 50, gapAfter: 31, align: 'center' },
  captureCard: { name: 'capture-card', width: 140, height: 75, padTop: 54, gapAfter: 31, align: 'center' },
  sdiConverter: { name: 'sdi-converter', width: 130, height: 74, padTop: 54, gapAfter: 31, align: 'center' },
  blackbox: { name: 'blackbox', width: 130, height: 84, padTop: 50, gapAfter: 31, align: 'center' },
  stageBox: { name: 'stage-box', width: 130, height: 93, padTop: 46, gapAfter: 31, align: 'center' },
} as const satisfies Record<string, EquipmentIcon>;

/** Patrón Strategy: cada estrategia sabe reconocer un tipo de ubicación y qué ilustración le toca. */
export interface EquipmentIconStrategy {
  readonly icon: EquipmentIcon;
  supports(location: string): boolean;
}

/** Estrategia genérica por palabra clave; el orden de la lista decide la prioridad. */
class KeywordStrategy implements EquipmentIconStrategy {
  constructor(
    readonly icon: EquipmentIcon,
    private readonly pattern: RegExp,
  ) {}

  supports(location: string): boolean {
    return this.pattern.test(location);
  }
}

const byKeyword = (icon: EquipmentIcon, pattern: RegExp): EquipmentIconStrategy =>
  new KeywordStrategy(icon, pattern);

export const EQUIPMENT_ICON_STRATEGIES = new InjectionToken<readonly EquipmentIconStrategy[]>(
  'EQUIPMENT_ICON_STRATEGIES',
  {
    providedIn: 'root',
    factory: () => [
      // Equipos específicos primero: evita que palabras genéricas ("mesa", "pantalla") ganen.
      byKeyword(EQUIPMENT_ICONS.encoder, /encoder|codificador|router de v[ií]deo|video router/i),
      byKeyword(EQUIPMENT_ICONS.switcher, /switcher|conmutador de v[ií]deo/i),
      byKeyword(EQUIPMENT_ICONS.networkSwitch, /\bswitch\b|conmutador|switch de red/i),
      byKeyword(EQUIPMENT_ICONS.router, /router|enrutador|ruteador/i),
      byKeyword(EQUIPMENT_ICONS.server, /servidor|\bserver\b/i),
      byKeyword(EQUIPMENT_ICONS.nas, /\bnas\b|almacenamiento en red/i),
      byKeyword(EQUIPMENT_ICONS.pc, /\bpc\b|computador|ordenador|workstation/i),
      byKeyword(EQUIPMENT_ICONS.console, /consola|\bconsole\b|mesa de control/i),
      byKeyword(EQUIPMENT_ICONS.mixer, /mezclador|\bmixer\b|mesa de mezcla/i),
      byKeyword(EQUIPMENT_ICONS.audioInterface, /interfaz de audio|audio interface|\binterfaz\b/i),
      byKeyword(EQUIPMENT_ICONS.preamp, /preamplificador|\bpreamp\b/i),
      byKeyword(EQUIPMENT_ICONS.mic, /micr[oó]fono|\bmic\b/i),
      byKeyword(EQUIPMENT_ICONS.monitor, /monitor|pantalla/i),
      byKeyword(EQUIPMENT_ICONS.camera, /c[aá]mara|\bcamera\b/i),
      byKeyword(EQUIPMENT_ICONS.captureCard, /capturadora|capture card/i),
      byKeyword(EQUIPMENT_ICONS.sdiConverter, /\bsdi\b|hdmi|convertidor/i),
      byKeyword(EQUIPMENT_ICONS.blackbox, /blackbox|black box/i),
      byKeyword(EQUIPMENT_ICONS.stageBox, /stage ?box|caja de escenario/i),
      byKeyword(EQUIPMENT_ICONS.frame, /frame|bastidor/i),
      byKeyword(EQUIPMENT_ICONS.patchPanel, /rack|patch|gabinete/i),
      byKeyword(EQUIPMENT_ICONS.desk, /mesa|puesto|escritorio|estudio|wallbox/i),
    ],
  },
);

/** Elige la ilustración de un extremo sin `if/else` por tipo; si ninguna aplica, usa la genérica. */
@Injectable({ providedIn: 'root' })
export class EquipmentIconResolver {
  private readonly strategies = inject(EQUIPMENT_ICON_STRATEGIES);

  resolve(location: string): EquipmentIcon {
    return this.strategies.find((strategy) => strategy.supports(location))?.icon ?? EQUIPMENT_ICONS.generic;
  }
}
