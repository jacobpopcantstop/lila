import { makeConfig as makeCgConfig } from 'lib/game/ground';
import { uciToMove } from '@lichess-org/chessground/util';
import { prop, type Prop } from 'lib';
import { Chess } from 'chessops/chess';
import { chessgroundDests } from 'chessops/compat';
import { parseFen, makeFen } from 'chessops/fen';
import { parseUci, makeUci, makeSquare, opposite } from 'chessops/util';
import type {
  Phase,
  TrainerOpts,
  TrainerConfig,
  TrainerSession,
  MoveEvaluation,
  MoveResponse,
  TrainerResult,
  BotMove,
} from './interfaces';
import * as xhr from './xhr';

const defaultOpenings = [
  { key: 'Sicilian_Defense', name: 'Sicilian Defense', eco: 'B20', uci: 'e2e4 c7c5' },
  { key: 'French_Defense', name: 'French Defense', eco: 'C00', uci: 'e2e4 e7e6' },
  { key: 'Italian_Game', name: 'Italian Game', eco: 'C50', uci: 'e2e4 e7e5 g1f3 b8c6 f1c4' },
  { key: 'Ruy_Lopez', name: 'Ruy Lopez', eco: 'C60', uci: 'e2e4 e7e5 g1f3 b8c6 f1b5' },
  { key: "Queen's_Gambit", name: "Queen's Gambit", eco: 'D06', uci: 'd2d4 d7d5 c2c4' },
  { key: 'Kings_Indian_Defense', name: "King's Indian Defense", eco: 'E60', uci: 'd2d4 g8f6 c2c4 g7g6' },
  { key: 'English_Opening', name: 'English Opening', eco: 'A10', uci: 'c2c4' },
  { key: 'Caro-Kann_Defense', name: 'Caro-Kann Defense', eco: 'B10', uci: 'e2e4 c7c6' },
  {
    key: 'Nimzo-Indian_Defense',
    name: 'Nimzo-Indian Defense',
    eco: 'E20',
    uci: 'd2d4 g8f6 c2c4 e7e6 b1c3 f8b4',
  },
  {
    key: 'Scotch_Game',
    name: 'Scotch Game',
    eco: 'C45',
    uci: 'e2e4 e7e5 g1f3 b8c6 d2d4',
  },
  { key: 'Pirc_Defense', name: 'Pirc Defense', eco: 'B07', uci: 'e2e4 d7d6' },
  { key: 'Scandinavian_Defense', name: 'Scandinavian Defense', eco: 'B01', uci: 'e2e4 d7d5' },
];

export default class OpeningTrainerCtrl {
  phase: Phase = 'setup';
  config: TrainerConfig;
  session?: TrainerSession;
  moves: MoveEvaluation[] = [];
  result?: TrainerResult;
  ground = prop<CgApi | undefined>(undefined) as Prop<CgApi>;
  currentFen: FEN;
  isThinking = false;
  lastFeedback?: MoveEvaluation;
  openings = defaultOpenings;
  selectedOpeningIdx = 0;

  constructor(
    readonly opts: TrainerOpts,
    readonly redraw: Redraw,
  ) {
    this.config = {
      playerColor: 'white',
      moveDepth: 12,
      ratings: [1600, 1800, 2000, 2200],
      speeds: ['blitz', 'rapid', 'classical'],
    };
    this.currentFen = 'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1';
  }

  selectOpening = (idx: number): void => {
    this.selectedOpeningIdx = idx;
    this.config.openingKey = this.openings[idx].key;
    this.redraw();
  };

  setColor = (color: Color): void => {
    this.config.playerColor = color;
    this.redraw();
  };

  setDepth = (depth: number): void => {
    this.config.moveDepth = depth;
    this.redraw();
  };

  startDrill = async (): Promise<void> => {
    this.isThinking = true;
    this.redraw();
    try {
      const session = await xhr.startDrill(this.config);
      this.session = session;
      this.currentFen = session.currentFen;
      this.moves = [];
      this.lastFeedback = undefined;
      this.phase = 'play';
      this.isThinking = false;
      this.initBoard();
      this.redraw();
    } catch (e) {
      this.isThinking = false;
      console.error('Failed to start drill', e);
      this.redraw();
    }
  };

  initBoard = (): void => {
    const ground = this.ground();
    if (!ground) return;
    const fen = this.currentFen;
    const setup = parseFen(fen);
    if (!setup.isOk) return;
    const pos = Chess.fromSetup(setup.unwrap());
    if (!pos.isOk) return;
    const chess = pos.unwrap();
    const dests = chessgroundDests(chess);
    const turnColor = chess.turn === 'white' ? 'white' : 'black';
    const playerColor = this.config.playerColor;
    ground.set({
      fen,
      orientation: playerColor,
      turnColor,
      movable: {
        free: false,
        color: playerColor,
        dests: turnColor === playerColor ? dests : new Map(),
      },
      events: {
        move: (orig: Key, dest: Key) => this.onUserMove(orig, dest),
      },
    });
  };

  onUserMove = async (orig: Key, dest: Key): Promise<void> => {
    if (!this.session || this.isThinking) return;
    const uci = `${orig}${dest}`;
    this.isThinking = true;
    this.redraw();
    try {
      const resp: MoveResponse = await xhr.playMove(this.session.id, uci);
      this.lastFeedback = resp.evaluation;
      this.moves.push(resp.evaluation);
      if (resp.botMove) {
        await this.animateBotMove(resp.botMove);
      }
      this.currentFen = resp.currentFen;
      this.session.currentFen = resp.currentFen;
      this.session.isComplete = resp.isComplete;
      this.isThinking = false;
      if (resp.isComplete) {
        await this.loadResults();
      } else {
        this.updateBoard();
      }
      this.redraw();
    } catch (e) {
      this.isThinking = false;
      console.error('Failed to play move', e);
      this.redraw();
    }
  };

  animateBotMove = (botMove: BotMove): Promise<void> => {
    return new Promise(resolve => {
      const ground = this.ground();
      if (!ground) {
        resolve();
        return;
      }
      const move = uciToMove(botMove.uci);
      if (move) {
        ground.move(move[0], move[1]);
      }
      setTimeout(resolve, this.opts.pref.animation.duration + 50);
    });
  };

  updateBoard = (): void => {
    const ground = this.ground();
    if (!ground) return;
    const fen = this.currentFen;
    const setup = parseFen(fen);
    if (!setup.isOk) return;
    const pos = Chess.fromSetup(setup.unwrap());
    if (!pos.isOk) return;
    const chess = pos.unwrap();
    const dests = chessgroundDests(chess);
    const turnColor = chess.turn === 'white' ? 'white' : 'black';
    const playerColor = this.config.playerColor;
    ground.set({
      fen,
      turnColor,
      movable: {
        dests: turnColor === playerColor ? dests : new Map(),
      },
      lastMove: undefined,
    });
  };

  loadResults = async (): Promise<void> => {
    if (!this.session) return;
    try {
      this.result = await xhr.getResult(this.session.id);
      this.phase = 'result';
    } catch (e) {
      console.error('Failed to load results', e);
    }
  };

  retryDrill = (): void => {
    this.phase = 'setup';
    this.result = undefined;
    this.moves = [];
    this.lastFeedback = undefined;
    this.session = undefined;
    this.redraw();
  };

  newDrill = (): void => {
    this.phase = 'setup';
    this.result = undefined;
    this.moves = [];
    this.lastFeedback = undefined;
    this.session = undefined;
    this.config.openingKey = undefined;
    this.redraw();
  };

  progressPercent = (): number => {
    if (!this.session) return 0;
    return Math.round((this.moves.length / this.config.moveDepth) * 100);
  };
}
