import * as xhr from 'lib/xhr';
import type { TrainerConfig, TrainerSession, MoveResponse, TrainerResult } from './interfaces';

export async function startDrill(config: TrainerConfig): Promise<TrainerSession> {
  const form = new FormData();
  if (config.openingKey) form.set('opening', config.openingKey);
  if (config.fen) form.set('fen', config.fen);
  form.set('playerColor', config.playerColor);
  form.set('moveDepth', String(config.moveDepth));
  form.set('ratings', config.ratings.join(','));
  form.set('speeds', config.speeds.join(','));
  return xhr.json('/opening-trainer/start', { method: 'POST', body: form });
}

export async function playMove(sessionId: string, uci: string): Promise<MoveResponse> {
  const form = new FormData();
  form.set('uci', uci);
  return xhr.json(`/opening-trainer/move/${sessionId}`, { method: 'POST', body: form });
}

export async function getResult(sessionId: string): Promise<TrainerResult> {
  return xhr.json(`/opening-trainer/result/${sessionId}`);
}
