export type PerformanceLevel = 'forte' | 'atencao' | 'critico';

export interface AreaPerformance {
  discipline: string;
  label: string;
  shortLabel: string;
  answered: number;
  correct: number;
  accuracy: number;
  level: PerformanceLevel;
}

export interface PracticeSuggestion {
  discipline: string;
  shortLabel: string;
  year: number;
  remaining: number;
  reason: string;
}

export interface StudentSummary {
  firstName: string;
  accuracy: number;
  answered: number;
  weakest: AreaPerformance;
}

export const ARCHIVE = {
  totalQuestions: 2718,
  firstYear: 2009,
  lastYear: 2023,
};

export const AREA_PERFORMANCE: AreaPerformance[] = [
  {
    discipline: 'matematica',
    label: 'Matemática e suas Tecnologias',
    shortLabel: 'Matemática',
    answered: 196,
    correct: 80,
    accuracy: 41,
    level: 'critico',
  },
  {
    discipline: 'ciencias-natureza',
    label: 'Ciências da Natureza e suas Tecnologias',
    shortLabel: 'Ciências da Natureza',
    answered: 224,
    correct: 128,
    accuracy: 57,
    level: 'atencao',
  },
  {
    discipline: 'ciencias-humanas',
    label: 'Ciências Humanas e suas Tecnologias',
    shortLabel: 'Ciências Humanas',
    answered: 268,
    correct: 198,
    accuracy: 74,
    level: 'forte',
  },
  {
    discipline: 'linguagens',
    label: 'Linguagens, Códigos e suas Tecnologias',
    shortLabel: 'Linguagens',
    answered: 312,
    correct: 241,
    accuracy: 77,
    level: 'forte',
  },
];

export const SUGGESTIONS: PracticeSuggestion[] = [
  {
    discipline: 'matematica',
    shortLabel: 'Matemática',
    year: 2023,
    remaining: 45,
    reason: 'Sua área mais fraca',
  },
  {
    discipline: 'matematica',
    shortLabel: 'Matemática',
    year: 2022,
    remaining: 38,
    reason: 'Sua área mais fraca',
  },
  {
    discipline: 'ciencias-natureza',
    shortLabel: 'Ciências da Natureza',
    year: 2023,
    remaining: 32,
    reason: 'Abaixo da sua média',
  },
  {
    discipline: 'ciencias-natureza',
    shortLabel: 'Ciências da Natureza',
    year: 2021,
    remaining: 27,
    reason: 'Abaixo da sua média',
  },
  {
    discipline: 'ciencias-humanas',
    shortLabel: 'Ciências Humanas',
    year: 2023,
    remaining: 19,
    reason: 'Revisão',
  },
];

export const STUDENT: StudentSummary = {
  firstName: 'Guilherme',
  accuracy: 65,
  answered: AREA_PERFORMANCE.reduce((sum, a) => sum + a.answered, 0),
  weakest: AREA_PERFORMANCE[0],
};
