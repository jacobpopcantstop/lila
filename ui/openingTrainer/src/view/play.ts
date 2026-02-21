import { h, type VNode } from 'snabbdom';
import type OpeningTrainerCtrl from '../ctrl';
import { feedbackView } from './feedback';
import { moveListView } from './moveList';

export function playView(ctrl: OpeningTrainerCtrl): VNode {
  return h('div.opening-trainer__play', [
    h('div.opening-trainer__play__side', [
      h('div.opening-trainer__play__header', [
        h('h2', 'Opening Trainer'),
        h('div.opening-trainer__play__progress', [
          h('div.opening-trainer__play__progress-bar', [
            h('div.opening-trainer__play__progress-fill', {
              attrs: { style: `width:${ctrl.progressPercent()}%` },
            }),
          ]),
          h(
            'span.opening-trainer__play__progress-text',
            `Move ${ctrl.moves.length} of ${ctrl.config.moveDepth}`,
          ),
        ]),
      ]),
      feedbackView(ctrl),
      moveListView(ctrl),
      ctrl.isThinking
        ? h('div.opening-trainer__play__thinking', [h('div.spinner'), h('span', 'Thinking...')])
        : null,
    ]),
  ]);
}
