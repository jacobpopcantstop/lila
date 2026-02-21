import { h, type VNode } from 'snabbdom';
import type OpeningTrainerCtrl from '../ctrl';

export function setupView(ctrl: OpeningTrainerCtrl): VNode {
  return h('div.opening-trainer__setup', [
    h('div.opening-trainer__setup__header', [
      h('h1', 'Opening Trainer'),
      h('p.opening-trainer__setup__desc', 'Practice openings against the most popular Lichess moves'),
    ]),
    h('div.opening-trainer__setup__form', [
      openingSelector(ctrl),
      colorSelector(ctrl),
      depthSelector(ctrl),
      h(
        'button.button.button-fat.opening-trainer__setup__start',
        {
          on: { click: () => ctrl.startDrill() },
          class: { disabled: ctrl.isThinking },
        },
        ctrl.isThinking ? 'Starting...' : 'Start Training',
      ),
    ]),
  ]);
}

function openingSelector(ctrl: OpeningTrainerCtrl): VNode {
  return h('div.opening-trainer__setup__section', [
    h('label', 'Opening'),
    h('div.opening-trainer__setup__openings', [
      ...ctrl.openings.map((op, i) =>
        h(
          'button.opening-trainer__setup__opening',
          {
            class: { active: i === ctrl.selectedOpeningIdx },
            on: { click: () => ctrl.selectOpening(i) },
          },
          [h('span.eco', op.eco), h('span.name', op.name)],
        ),
      ),
    ]),
  ]);
}

function colorSelector(ctrl: OpeningTrainerCtrl): VNode {
  return h('div.opening-trainer__setup__section', [
    h('label', 'Play as'),
    h('div.opening-trainer__setup__colors', [
      colorButton(ctrl, 'white', 'White'),
      colorButton(ctrl, 'black', 'Black'),
    ]),
  ]);
}

function colorButton(ctrl: OpeningTrainerCtrl, color: Color, label: string): VNode {
  return h(
    `button.opening-trainer__setup__color.${color}`,
    {
      class: { active: ctrl.config.playerColor === color },
      on: { click: () => ctrl.setColor(color) },
    },
    label,
  );
}

function depthSelector(ctrl: OpeningTrainerCtrl): VNode {
  return h('div.opening-trainer__setup__section', [
    h('label', `Moves: ${ctrl.config.moveDepth}`),
    h('input.opening-trainer__setup__depth', {
      attrs: { type: 'range', min: 5, max: 20, value: ctrl.config.moveDepth, step: 1 },
      on: {
        input: (e: Event) => {
          const val = parseInt((e.target as HTMLInputElement).value);
          ctrl.setDepth(val);
        },
      },
    }),
  ]);
}
