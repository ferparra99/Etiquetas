/**
 * Cable del inventario tal como lo devuelve el backend.
 * Los campos opcionales son los que no todo cable tiene (medio, tipo de equipo): si no llegan, la pantalla no los muestra.
 */
export interface Cable {
  code: string;
  cableType: string | null;
  originLocation: string;
  originDetail: string | null;
  /** Tipo de equipo del extremo (catálogo): ayuda a elegir su ilustración. */
  originType?: string | null;
  destinationLocation: string;
  destinationDetail: string | null;
  destinationType?: string | null;
  medium?: string | null;
}

export interface CableCandidate {
  cable: Cable;
  similarity: number;
}

export interface CableSearchResponse {
  query: string;
  normalizedQuery: string;
  exact: Cable | null;
  candidates: CableCandidate[];
}

export interface OcrLine {
  text: string;
  score: number;
}

export interface ScanResponse {
  text: string;
  lines: OcrLine[];
  elapsedMs: number;
}
