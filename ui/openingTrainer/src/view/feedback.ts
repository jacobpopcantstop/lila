import { h, type VNode } from 'snabbdom';
import type OpeningTrainerCtrl from '../ctrl';
import { classificationColor, classificationLabel } from '../scoring';

export function feedbackView(ctrl: OpeningTrainerCtrl): VNode | null {
  const fb = ctrl.lastFeedback;
  if (!fb) return h('div.opening-trainer__feedback.empty', 'Make your move!');

  const color = classificationColor(fb.classification);
  const label = classificationLabel(fb.classification);

  let detail: string;
  switch (fb.classification) {
    case 'book':
      detail = `Main line! Played in ${Math.round(fb.bookMovePopularity)}% of games`;
      break;
    case 'good':
      detail = fb.bookRank
        ? `Good move. #${fb.bookRank} most popular (${Math.round(fb.bookMovePopularity)}% play ${fb.bookMoveSan})`
        : 'Good move';
      break;
    case 'inaccuracy':
      detail = `${fb.cpLoss ? `-${fb.cpLoss}cp` : ''}. Book move: ${fb.bookMoveSan}`;
      break;
    case 'mistake':
      detail = `${fb.cpLoss ? `-${fb.cpLoss}cp` : ''}. Most play ${fb.bookMoveSan} here`;
      break;
    case 'blunder':
      detail = `${fb.cpLoss ? `-${fb.cpLoss}cp` : ''}! Standard: ${fb.bookMoveSan}`;
      break;
    case 'novel':
      detail = `Not in the database. Main line: ${fb.bookMoveSan}`;
      break;
  }

  return h('div.opening-trainer__feedback', { style: { borderLeftColor: color } }, [
    h('div.opening-trainer__feedback__header', [
      h('span.opening-trainer__feedback__label', { style: { color } }, label),
      h('span.opening-trainer__feedback__san', fb.playerMoveSan),
    ]),
    h('div.opening-trainer__feedback__detail', detail),
    fb.accuracyPercent !== undefined
      ? h('div.opening-trainer__feedback__accuracy', `Accuracy: ${Math.round(fb.accuracyPercent)}%`)
      : null,
  ]);
}
