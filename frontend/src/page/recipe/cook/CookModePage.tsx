import { Button, Flex, Grid, Result, Spin } from "antd";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { useNavigate, useParams } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { useFetch } from "#/common/hooks/useFetch.ts";
import { useWakeLock } from "#/common/hooks/useWakeLock.ts";
import { CookModeDesktop } from "#/page/recipe/cook/CookModeDesktop.tsx";
import { CookModeMobile } from "#/page/recipe/cook/CookModeMobile.tsx";
import type { CookModeStage } from "#/page/recipe/cook/cookModeTypes.ts";
import { useStepTimer } from "#/page/recipe/cook/hooks/useStepTimer.ts";

export const CookModePage = () => {
  const { id } = useParams();
  const { t } = useTranslation("recipeCook");
  const navigate = useNavigate();
  const api = useApi();
  const screens = Grid.useBreakpoint();

  const [recipe, loading, error] = useFetch(
    () => api.recipe.get(Number(id)),
    [id],
  );

  const [stepIndex, setStepIndex] = useState(0);
  const [stage, setStage] = useState<CookModeStage>("cooking");
  const [checkedIngredients, setCheckedIngredients] = useState<Set<string>>(
    new Set(),
  );
  const { timer, togglePause, reset } = useStepTimer();

  // Reset progress when navigating to a different recipe's cook mode.
  // Adjusting state while rendering (rather than in an effect) avoids an extra render.
  const [loadedId, setLoadedId] = useState(id);
  if (id !== loadedId) {
    setLoadedId(id);
    setStepIndex(0);
    setStage("cooking");
    setCheckedIngredients(new Set());
  }

  useWakeLock();

  const steps = recipe?.steps ?? [];
  const isLastStep = stepIndex === steps.length - 1;
  const currentStep = steps[stepIndex];
  const currentOvenDuration =
    currentStep?.stepMethod === "OVEN"
      ? currentStep.durationSeconds
      : undefined;

  const goToStep = (index: number) => {
    setStepIndex(Math.max(0, Math.min(steps.length - 1, index)));
    setStage("cooking");
  };
  const goPrev = () => goToStep(stepIndex - 1);
  const goNext = () => {
    if (isLastStep) setStage("done");
    else goToStep(stepIndex + 1);
  };
  const exit = () => navigate(`/recipe/${id}`);
  const restart = () => {
    setStepIndex(0);
    setStage("cooking");
  };

  useEffect(() => {
    if (steps.length === 0 || stage !== "cooking") return;
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "ArrowLeft") goPrev();
      if (event.key === "ArrowRight") goNext();
    };
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [steps.length, stage, stepIndex, isLastStep]);

  const toggleIngredient = (key: string) =>
    setCheckedIngredients((current) => {
      const next = new Set(current);
      if (next.has(key)) next.delete(key);
      else next.add(key);
      return next;
    });

  const togglePauseTimer = () => {
    if (currentOvenDuration == null) return;
    togglePause(stepIndex, currentOvenDuration);
  };
  const resetTimer = () => {
    if (currentOvenDuration == null) return;
    reset(stepIndex, currentOvenDuration);
  };

  if (error) {
    return (
      <Result
        status="404"
        title={t("notFound.title")}
        subTitle={t("notFound.subTitle")}
      />
    );
  }

  if (loading || !recipe) {
    return (
      <Flex align="center" justify="center" style={{ height: "100vh" }}>
        <Spin />
      </Flex>
    );
  }

  if (steps.length === 0) {
    return (
      <Result
        status="info"
        title={t("noSteps")}
        extra={<Button onClick={exit}>{t("exit")}</Button>}
      />
    );
  }

  const View = screens.md ? CookModeDesktop : CookModeMobile;

  return (
    <View
      recipe={recipe}
      stepIndex={stepIndex}
      stage={stage}
      timer={timer}
      checkedIngredients={checkedIngredients}
      onToggleIngredient={toggleIngredient}
      onSelectStep={goToStep}
      onPrev={goPrev}
      onNext={goNext}
      onExit={exit}
      onRestart={restart}
      onTogglePauseTimer={togglePauseTimer}
      onResetTimer={resetTimer}
    />
  );
};
