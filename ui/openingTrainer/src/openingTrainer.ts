import {
  init,
  attributesModule,
  eventListenersModule,
  classModule,
  propsModule,
  styleModule,
} from 'snabbdom';
import type { VNode } from 'snabbdom';
import { Chessground } from '@lichess-org/chessground';
import menuHover from 'lib/menuHover';
import { view } from './view/main';
import type { TrainerOpts } from './interfaces';
import OpeningTrainerCtrl from './ctrl';

const patch = init([classModule, attributesModule, propsModule, eventListenersModule, styleModule]);

export function initModule(opts: TrainerOpts) {
  let vnode: VNode;
  const sideEl = document.querySelector('.opening-trainer__side') as HTMLElement;

  function redraw() {
    if (sideEl) vnode = patch(vnode, view(ctrl));
  }

  const ctrl = new OpeningTrainerCtrl(opts, redraw);

  // initialize chessground on the board element
  const boardEl = document.querySelector('.opening-trainer__board .cg-wrap') as HTMLElement;
  if (boardEl) {
    const ground = Chessground(boardEl, {
      orientation: 'white',
      movable: { free: false },
      animation: { duration: opts.pref.animation.duration },
      premovable: { enabled: false },
      highlight: {
        lastMove: opts.pref.highlight,
        check: true,
      },
      draggable: { showGhost: true },
    });
    ctrl.ground(ground);
  }

  // mount the side panel
  if (sideEl) {
    sideEl.innerHTML = '';
    const inner = document.createElement('div');
    sideEl.appendChild(inner);
    vnode = patch(inner, view(ctrl));
  }

  menuHover();
}
