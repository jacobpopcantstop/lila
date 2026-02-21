import { h, type VNode } from 'snabbdom';
import type OpeningTrainerCtrl from '../ctrl';
import { letterGrade, classificationColor } from '../scoring';

export function resultView(ctrl: OpeningTrainerCtrl): VNode {
  const result = ctrl.result;
  if (!result) return h('div.opening-trainer__result', 'Loading...');

  const grade = letterGrade(result.score);

  return h('div.opening-trainer__result', [
    h('div.opening-trainer__result__header', [
      h('h2', 'Training Complete!'),
    ]),
    h('div.opening-trainer__result__score-section', [
      h('div.opening-trainer__result__score', [
        h('div.opening-trainer__result__grade', { class: { [`grade-${grade.replace('+', 'plus')}`]: true } }, grade),
        h('div.opening-trainer__result__number', `${result.score}/100`),
      ]),
    ]),
    h('div.opening-trainer__result__stats', [
      statBox('Accuracy', `${Math.round(result.accuracyPercent)}%`),
      statBox('Book Moves', `${Math.round(result.bookMoveRate)}%`),
      statBox('Top 3 Rate', `${Math.round(result.topThreeRate)}%`),
      statBox('Avg CP Loss', `${Math.round(result.averageCpLoss)}`),
    ]),
    result.weaknesses.length > 0
      ? h('div.opening-trainer__result__weaknesses', [
          h('h3', 'Areas to Improve'),
          ...result.weaknesses.map(w =>
            h('div.opening-trainer__result__weakness', [
              h('div.opening-trainer__result__weakness-desc', w.description),
              h('div.opening-trainer__result__weakness-suggestion', w.suggestion),
            ]),
          ),
        ])
      : h('div.opening-trainer__result__perfect', 'Excellent opening play! No major weaknesses found.'),
    h('div.opening-trainer__result__chart', [
      h('h3', 'Move Accuracy'),
      h(
        'div.opening-trainer__result__bars',
        result.moves.map((m, i) =>
          h('div.opening-trainer__result__bar-container', [
            h('div.opening-trainer__result__bar', {
              style: {
                height: `${m.accuracyPercent ?? 50}%`,
                backgroundColor: classificationColor(m.classification),
              },
              attrs: { title: `Move ${i + 1}: ${m.playerMoveSan} (${m.classification})` },
            }),
            h('span.opening-trainer__result__bar-label', `${i + 1}`),
          ]),
        ),
      ),
    ]),
    h('div.opening-trainer__result__actions', [
      h('button.button.button-green', { on: { click: () => ctrl.retryDrill() } }, 'Try Again'),
      h('button.button.button-empty', { on: { click: () => ctrl.newDrill() } }, 'New Opening'),
    ]),
  ]);
}

function statBox(label: string, value: string): VNode {
  return h('div.opening-trainer__result__stat', [
    h('div.opening-trainer__result__stat-value', value),
    h('div.opening-trainer__result__stat-label', label),
  ]);
}
