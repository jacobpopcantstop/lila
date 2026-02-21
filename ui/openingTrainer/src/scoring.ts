import type { MoveClassification } from './interfaces';

export function letterGrade(score: number): string {
  if (score >= 95) return 'A+';
  if (score >= 85) return 'A';
  if (score >= 70) return 'B';
  if (score >= 55) return 'C';
  if (score >= 40) return 'D';
  return 'F';
}

export function classificationColor(c: MoveClassification): string {
  switch (c) {
    case 'book':
      return '#629924';
    case 'good':
      return '#96bc4b';
    case 'inaccuracy':
      return '#e6a711';
    case 'mistake':
      return '#e69f00';
    case 'blunder':
      return '#ca3431';
    case 'novel':
      return '#999';
  }
}

export function classificationLabel(c: MoveClassification): string {
  switch (c) {
    case 'book':
      return 'Book move';
    case 'good':
      return 'Good';
    case 'inaccuracy':
      return 'Inaccuracy';
    case 'mistake':
      return 'Mistake';
    case 'blunder':
      return 'Blunder';
    case 'novel':
      return 'Out of book';
  }
}

export function classificationIcon(c: MoveClassification): string {
  switch (c) {
    case 'book':
      return '\ue00a'; // checkmark
    case 'good':
      return '\ue00a';
    case 'inaccuracy':
      return '?!';
    case 'mistake':
      return '?';
    case 'blunder':
      return '??';
    case 'novel':
      return 'N';
  }
}
