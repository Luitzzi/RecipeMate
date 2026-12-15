import { Flex, Tag, Typography } from "antd";
import { useTranslation } from "react-i18next";

import type { RecipeStepDTOUnion } from "#/generated/interface-api.ts";
import { TimerCard } from "#/page/recipe/cook/components/TimerCard.tsx";
import type { StepTimerState } from "#/page/recipe/cook/hooks/useStepTimer.ts";
import {
  getStepDetails,
  useRecipeFormats,
} from "#/page/recipe/recipeLabels.ts";
import { tokens } from "#/theme/tokens.ts";

type StepContentProps = {
  step: RecipeStepDTOUnion;
  index: number;
  total: number;
  nextStep: RecipeStepDTOUnion | undefined;
  timer: StepTimerState | undefined;
  onTogglePauseTimer: () => void;
  onResetTimer: () => void;
};

export const StepContent = ({
  step,
  index,
  total,
  nextStep,
  timer,
  onTogglePauseTimer,
  onResetTimer,
}: StepContentProps) => {
  const { t } = useTranslation("recipeCook");
  const { t: tEnum } = useTranslation("enums");
  const { formatMinutes } = useRecipeFormats();

  const details = getStepDetails(step, tEnum, formatMinutes, t("preheat"));
  const ovenDuration =
    step.stepMethod === "OVEN" ? step.durationSeconds : undefined;

  return (
    <Flex vertical gap={tokens.gap.large}>
      <Flex vertical gap={tokens.gap.small}>
        <Typography.Text
          strong
          style={{ color: tokens.color.primary, letterSpacing: 0.4 }}
        >
          {t("stepLabel", { current: index + 1, total }).toUpperCase()}
        </Typography.Text>
        <Typography.Title level={3} style={{ margin: 0 }}>
          {step.description}
        </Typography.Title>
        <Flex gap={tokens.gap.small} align="center" wrap>
          <Tag color="blue">{tEnum(`stepMethod.${step.stepMethod}`)}</Tag>
          {details && (
            <Typography.Text type="secondary">{details}</Typography.Text>
          )}
        </Flex>
      </Flex>

      {ovenDuration != null && (
        <TimerCard
          label={t("timer.label")}
          totalSeconds={timer?.totalSeconds ?? ovenDuration}
          remainingSeconds={timer?.remainingSeconds ?? ovenDuration}
          running={timer?.running ?? false}
          done={timer?.done ?? false}
          onTogglePause={onTogglePauseTimer}
          onReset={onResetTimer}
        />
      )}

      {nextStep && (
        <Flex
          vertical
          gap={tokens.gap.xsmall}
          style={{
            padding: tokens.padding.medium,
            borderRadius: tokens.radius.medium,
            border: `${tokens.borderWidth}px solid ${tokens.color.border.subtle}`,
          }}
        >
          <Typography.Text
            type="secondary"
            style={{ fontSize: tokens.fontSize.small }}
          >
            {t("nextStep")}
          </Typography.Text>
          <Typography.Paragraph
            style={{
              margin: 0,
              display: "-webkit-box",
              WebkitLineClamp: 2,
              WebkitBoxOrient: "vertical",
              overflow: "hidden",
            }}
          >
            {nextStep.description}
          </Typography.Paragraph>
        </Flex>
      )}
    </Flex>
  );
};
