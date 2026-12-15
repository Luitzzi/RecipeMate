import { CloseOutlined, UnorderedListOutlined } from "@ant-design/icons";
import { Button, Flex, Typography } from "antd";
import { useState } from "react";
import { useTranslation } from "react-i18next";

import { DoneView } from "#/page/recipe/cook/components/DoneView.tsx";
import { IngredientChecklist } from "#/page/recipe/cook/components/IngredientChecklist.tsx";
import { StepContent } from "#/page/recipe/cook/components/StepContent.tsx";
import { StepProgressBar } from "#/page/recipe/cook/components/StepProgressBar.tsx";
import { TimerBanner } from "#/page/recipe/cook/components/TimerBanner.tsx";
import type { CookModeViewProps } from "#/page/recipe/cook/cookModeTypes.ts";
import { tokens } from "#/theme/tokens.ts";

type MobileView = "step" | "ingredients";

export const CookModeMobile = ({
  recipe,
  stepIndex,
  stage,
  timer,
  checkedIngredients,
  onToggleIngredient,
  onSelectStep,
  onPrev,
  onNext,
  onExit,
  onRestart,
  onTogglePauseTimer,
  onResetTimer,
}: CookModeViewProps) => {
  const { t } = useTranslation("recipeCook");
  const [view, setView] = useState<MobileView>("step");

  const steps = recipe.steps;
  const isLastStep = stepIndex === steps.length - 1;
  const headerSub =
    stage === "done"
      ? t("header.done")
      : view === "ingredients"
        ? t("sections.ingredients")
        : t("header.stepCounter", {
            current: stepIndex + 1,
            total: steps.length,
          });

  const bannerTimer =
    timer && timer.stepIndex !== stepIndex && (timer.running || timer.done)
      ? timer
      : undefined;

  const handlePrev = () =>
    view === "ingredients" ? setView("step") : onPrev();
  const handleNext = () =>
    view === "ingredients" ? setView("step") : onNext();

  return (
    <Flex vertical style={{ height: "100%", minHeight: "70vh" }}>
      <Flex
        align="center"
        gap={tokens.gap.xsmall}
        style={{ padding: `0 ${tokens.padding.xsmall}px` }}
      >
        <Button
          type="text"
          icon={<CloseOutlined />}
          aria-label={t("exit")}
          onClick={onExit}
        />
        <Flex vertical align="center" style={{ flex: 1, minWidth: 0 }}>
          <Typography.Text strong ellipsis style={{ maxWidth: "100%" }}>
            {recipe.title}
          </Typography.Text>
          <Typography.Text
            type="secondary"
            style={{ fontSize: tokens.fontSize.small }}
          >
            {headerSub}
          </Typography.Text>
        </Flex>
        {stage === "cooking" && (
          <Button
            type={view === "ingredients" ? "primary" : "text"}
            icon={<UnorderedListOutlined />}
            aria-label={t("ingredients")}
            onClick={() =>
              setView(view === "ingredients" ? "step" : "ingredients")
            }
          />
        )}
      </Flex>

      <div
        style={{
          padding: `${tokens.padding.xsmall}px ${tokens.padding.medium}px`,
        }}
      >
        <StepProgressBar
          total={steps.length}
          current={stage === "done" ? steps.length - 1 : stepIndex}
        />
      </div>

      {bannerTimer && (
        <div
          style={{
            padding: `0 ${tokens.padding.medium}px ${tokens.padding.small}px`,
          }}
        >
          <TimerBanner
            stepNumber={bannerTimer.stepIndex + 1}
            remainingSeconds={bannerTimer.remainingSeconds}
            done={bannerTimer.done}
            onJump={() => onSelectStep(bannerTimer.stepIndex)}
          />
        </div>
      )}

      <div
        style={{
          flex: 1,
          minHeight: 0,
          overflowY: "auto",
          padding: tokens.padding.medium,
        }}
      >
        {stage === "done" ? (
          <DoneView
            recipeTitle={recipe.title}
            onRestart={onRestart}
            onBackToRecipe={onExit}
          />
        ) : view === "ingredients" ? (
          <Flex vertical gap={tokens.gap.medium}>
            <IngredientChecklist
              ingredients={recipe.ingredients}
              checked={checkedIngredients}
              onToggle={onToggleIngredient}
            />
            <Typography.Text
              type="secondary"
              style={{ fontSize: tokens.fontSize.small }}
            >
              {t("checklistHint")}
            </Typography.Text>
          </Flex>
        ) : (
          <StepContent
            step={steps[stepIndex]}
            index={stepIndex}
            total={steps.length}
            nextStep={isLastStep ? undefined : steps[stepIndex + 1]}
            timer={timer?.stepIndex === stepIndex ? timer : undefined}
            onTogglePauseTimer={onTogglePauseTimer}
            onResetTimer={onResetTimer}
          />
        )}
      </div>

      {stage === "cooking" && (
        <Flex
          gap={tokens.gap.small}
          style={{
            flex: "none",
            padding: tokens.padding.medium,
            borderTop: tokens.border,
          }}
        >
          <Button
            onClick={handlePrev}
            disabled={view === "step" && stepIndex === 0}
            style={{ flex: 1 }}
          >
            {t("previous")}
          </Button>
          <Button type="primary" onClick={handleNext} style={{ flex: 2 }}>
            {view === "ingredients"
              ? t("backToStep")
              : isLastStep
                ? t("finish")
                : t("next")}
          </Button>
        </Flex>
      )}
    </Flex>
  );
};
