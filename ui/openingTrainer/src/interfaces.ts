export type Phase = 'setup' | 'play' | 'result';

export interface TrainerOpts {
  pref: TrainerPrefs;
  explorerEndpoint: string;
}

export interface TrainerPrefs {
  coords: number;
  destination: boolean;
  highlight: boolean;
  moveEvent: number;
  animation: { duration: number };
}

export interface TrainerConfig {
  openingKey?: string;
  fen?: FEN;
  playerColor: Color;
  moveDepth: number;
  ratings: number[];
  speeds: string[];
}

export interface TrainerSession {
  id: string;
  currentFen: FEN;
  currentPly: number;
  isComplete: boolean;
  moveDepth: number;
  playerColor: Color;
  moves: MoveEvaluation[];
}

export interface MoveEvaluation {
  ply: number;
  playerMove: Uci;
  playerMoveSan: string;
  bookMove: Uci;
  bookMoveSan: string;
  bookMovePopularity: number;
  cpLoss?: number;
  accuracyPercent?: number;
  isBookMove: boolean;
  bookRank?: number;
  classification: MoveClassification;
}

export type MoveClassification = 'book' | 'good' | 'inaccuracy' | 'mistake' | 'blunder' | 'novel';

export interface BotMove {
  uci: Uci;
  san: string;
  popularity: number;
  games: number;
}

export interface MoveResponse {
  evaluation: MoveEvaluation;
  botMove?: BotMove;
  currentFen: FEN;
  isComplete: boolean;
}

export interface TrainerResult {
  moves: MoveEvaluation[];
  totalCpLoss: number;
  averageCpLoss: number;
  accuracyPercent: number;
  bookMoveRate: number;
  topThreeRate: number;
  score: number;
  weaknesses: Weakness[];
}

export interface Weakness {
  description: string;
  ply: number;
  severity: string;
  suggestion: string;
}

export interface OpeningChoice {
  key: string;
  name: string;
  eco: string;
  fen: FEN;
  uci: string;
}
