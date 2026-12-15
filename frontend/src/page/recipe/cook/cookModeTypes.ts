import type { RecipeUiDTO } from "#/generated/interface-api.ts";
import type { StepTimerState } from "#/page/recipe/cook/hooks/useStepTimer.ts";

export type CookModeStage = "cooking" | "done";

/** Props shared by the mobile and desktop cook mode layouts. */
export type CookModeViewProps = {
  recipe: RecipeUiDTO;
  stepIndex: number;
  stage: CookModeStage;
  timer: StepTimerState | null;
  checkedIngredients: ReadonlySet<string>;
  onToggleIngredient: (key: string) => void;
  onSelectStep: (index: number) => void;
  onPrev: () => void;
  onNext: () => void;
  onExit: () => void;
  onRestart: () => void;
  onTogglePauseTimer: () => void;
  onResetTimer: () => void;
};
