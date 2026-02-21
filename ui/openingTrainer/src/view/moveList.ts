import { h, type VNode } from 'snabbdom';
import type OpeningTrainerCtrl from '../ctrl';
import { classificationColor } from '../scoring';

export function moveListView(ctrl: OpeningTrainerCtrl): VNode {
  if (ctrl.moves.length === 0) return h('div.opening-trainer__moves.empty');

  return h(
    'div.opening-trainer__moves',
    ctrl.moves.map(m => {
      const color = classificationColor(m.classification);
      const moveNum = Math.ceil(m.ply / 2);
      const isWhite = m.ply % 2 === 1;
      return h('div.opening-trainer__moves__move', { style: { borderLeftColor: color } }, [
        h('span.opening-trainer__moves__num', `${moveNum}${isWhite ? '.' : '...'}`),
        h('span.opening-trainer__moves__san', m.playerMoveSan),
        m.cpLoss !== undefined && m.cpLoss > 0
          ? h('span.opening-trainer__moves__cp', { style: { color } }, `-${m.cpLoss}`)
          : null,
      ]);
    }),
  );
}
