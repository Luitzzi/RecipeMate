import { EyeOutlined, LeftOutlined, RightOutlined } from "@ant-design/icons";
import { Button, Flex, Tabs, Typography } from "antd";
import { useState } from "react";
import { useTranslation } from "react-i18next";

import { AllStepsList } from "#/page/recipe/cook/components/AllStepsList.tsx";
import { DoneView } from "#/page/recipe/cook/components/DoneView.tsx";
import { IngredientChecklist } from "#/page/recipe/cook/components/IngredientChecklist.tsx";
import { StepContent } from "#/page/recipe/cook/components/StepContent.tsx";
import { StepProgressBar } from "#/page/recipe/cook/components/StepProgressBar.tsx";
import { TimerBanner } from "#/page/recipe/cook/components/TimerBanner.tsx";
import type { CookModeViewProps } from "#/page/recipe/cook/cookModeTypes.ts";
import { tokens } from "#/theme/tokens.ts";

type SidebarPanel = "ingredients" | "steps";

export const CookModeDesktop = ({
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
  const [panel, setPanel] = useState<SidebarPanel>("ingredients");

  const steps = recipe.steps;
  const isLastStep = stepIndex === steps.length - 1;
  const headerSub =
    stage === "done"
      ? t("header.done")
      : t("header.stepCounter", {
          current: stepIndex + 1,
          total: steps.length,
        });

  const bannerTimer =
    timer && timer.stepIndex !== stepIndex && (timer.running || timer.done)
      ? timer
      : undefined;

  return (
    <Flex
      vertical
      gap={tokens.gap.medium}
      style={{ height: "100%", minHeight: "70vh" }}
    >
      <Flex vertical gap={tokens.gap.small}>
        <Flex align="center" wrap gap={tokens.gap.medium}>
          <Button icon={<LeftOutlined />} onClick={onExit}>
            {t("exit")}
          </Button>
          <Flex vertical style={{ flex: 1, minWidth: 0 }}>
            <Typography.Text
              strong
              ellipsis
              style={{ fontSize: tokens.fontSize.large }}
            >
              {recipe.title}
            </Typography.Text>
            <Typography.Text
              type="secondary"
              style={{ fontSize: tokens.fontSize.small }}
            >
              {headerSub}
            </Typography.Text>
          </Flex>
          <Typography.Text
            type="secondary"
            style={{
              fontSize: tokens.fontSize.small,
              display: "flex",
              alignItems: "center",
              gap: tokens.gap.xsmall,
            }}
          >
            <EyeOutlined /> {t("wakeLockActive")}
          </Typography.Text>
        </Flex>

        <StepProgressBar
          total={steps.length}
          current={stage === "done" ? steps.length - 1 : stepIndex}
          onSelect={onSelectStep}
        />
      </Flex>

      <Flex gap={tokens.gap.large} align="flex-start" wrap style={{ flex: 1 }}>
        <Flex
          vertical
          style={{
            flex: "1 1 300px",
            background: tokens.color.background.container,
            border: tokens.border,
            borderRadius: tokens.radius.large,
          }}
        >
          <Tabs
            activeKey={panel}
            onChange={(key) => setPanel(key as SidebarPanel)}
            style={{ padding: `0 ${tokens.padding.medium}px` }}
            items={[
              {
                key: "ingredients",
                label: t("sections.ingredients"),
                children: (
                  <div
                    style={{
                      padding: `0 ${tokens.padding.medium}px ${tokens.padding.medium}px`,
                    }}
                  >
                    <IngredientChecklist
                      ingredients={recipe.ingredients}
                      checked={checkedIngredients}
                      onToggle={onToggleIngredient}
                    />
                  </div>
                ),
              },
              {
                key: "steps",
                label: t("allSteps"),
                children: (
                  <AllStepsList
                    steps={steps}
                    current={stage === "done" ? steps.length : stepIndex}
                    onSelect={onSelectStep}
                  />
                ),
              },
            ]}
          />
        </Flex>

        <Flex
          vertical
          gap={tokens.gap.medium}
          style={{ flex: "999 1 560px", minWidth: 0 }}
        >
          {bannerTimer && (
            <TimerBanner
              stepNumber={bannerTimer.stepIndex + 1}
              remainingSeconds={bannerTimer.remainingSeconds}
              done={bannerTimer.done}
              onJump={() => onSelectStep(bannerTimer.stepIndex)}
            />
          )}

          <Flex
            vertical
            gap={tokens.gap.large}
            style={{
              background: tokens.color.background.container,
              border: tokens.border,
              borderRadius: tokens.radius.large,
              padding: tokens.padding.large,
            }}
          >
            {stage === "done" ? (
              <DoneView
                recipeTitle={recipe.title}
                onRestart={onRestart}
                onBackToRecipe={onExit}
              />
            ) : (
              <>
                <StepContent
                  step={steps[stepIndex]}
                  index={stepIndex}
                  total={steps.length}
                  nextStep={isLastStep ? undefined : steps[stepIndex + 1]}
                  timer={timer?.stepIndex === stepIndex ? timer : undefined}
                  onTogglePauseTimer={onTogglePauseTimer}
                  onResetTimer={onResetTimer}
                />
                <Flex
                  align="center"
                  wrap
                  gap={tokens.gap.medium}
                  style={{
                    paddingTop: tokens.padding.medium,
                    borderTop: tokens.border,
                  }}
                >
                  <Button
                    icon={<LeftOutlined />}
                    onClick={onPrev}
                    disabled={stepIndex === 0}
                  >
                    {t("previous")}
                  </Button>
                  <Button
                    type="primary"
                    onClick={onNext}
                    icon={<RightOutlined />}
                    iconPlacement="end"
                    style={{ marginLeft: "auto" }}
                  >
                    {isLastStep ? t("finish") : t("next")}
                  </Button>
                </Flex>
              </>
            )}
          </Flex>
        </Flex>
      </Flex>
    </Flex>
  );
};
