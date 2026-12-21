// TODO: LGE, OSA Difficulties als enum aus dem Backend
export const isKnownDifficulty = (
  difficulty: number,
): difficulty is 1 | 2 | 3 =>
  difficulty === 1 || difficulty === 2 || difficulty === 3;
