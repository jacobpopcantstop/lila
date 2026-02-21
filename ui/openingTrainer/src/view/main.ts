import { h, type VNode } from 'snabbdom';
import type OpeningTrainerCtrl from '../ctrl';
import { setupView } from './setup';
import { playView } from './play';
import { resultView } from './result';

export function view(ctrl: OpeningTrainerCtrl): VNode {
  switch (ctrl.phase) {
    case 'setup':
      return setupView(ctrl);
    case 'play':
      return playView(ctrl);
    case 'result':
      return resultView(ctrl);
  }
}
