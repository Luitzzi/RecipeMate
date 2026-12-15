import { CaretRightOutlined, PauseOutlined } from "@ant-design/icons";
import { Button, Flex, Typography } from "antd";
import { useTranslation } from "react-i18next";

import { formatCountdown } from "#/page/recipe/cook/hooks/useStepTimer.ts";
import { useRecipeFormats } from "#/page/recipe/recipeLabels.ts";
import { tokens } from "#/theme/tokens.ts";

type TimerCardProps = {
  label: string;
  totalSeconds: number;
  remainingSeconds: number;
  running: boolean;
  done: boolean;
  onTogglePause: () => void;
  onReset: () => void;
};

export const TimerCard = ({
  label,
  totalSeconds,
  remainingSeconds,
  running,
  done,
  onTogglePause,
  onReset,
}: TimerCardProps) => {
  const { t } = useTranslation("recipeCook");
  const { formatMinutes } = useRecipeFormats();

  const state = done
    ? t("timer.done")
    : running
      ? t("timer.running")
      : remainingSeconds < totalSeconds
        ? t("timer.paused")
        : formatMinutes(Math.round(totalSeconds / 60));

  return (
    <Flex
      vertical
      gap={tokens.gap.medium}
      style={{
        padding: tokens.padding.medium,
        borderRadius: tokens.radius.large,
        background: done
          ? tokens.color.background.container
          : tokens.color.background.subtle,
        border: `${tokens.borderWidth}px solid ${done ? tokens.color.success : tokens.color.border.subtle}`,
        minWidth: 220,
      }}
    >
      <Flex align="center" justify="space-between" gap={tokens.gap.small}>
        <Typography.Text strong>{label}</Typography.Text>
        <Typography.Text
          type="secondary"
          style={{ fontSize: tokens.fontSize.small }}
        >
          {state}
        </Typography.Text>
      </Flex>

      <Typography.Title
        level={2}
        style={{
          margin: 0,
          textAlign: "center",
          fontVariantNumeric: "tabular-nums",
          color: done ? tokens.color.success : tokens.color.text.primary,
        }}
      >
        {formatCountdown(remainingSeconds)}
      </Typography.Title>

      <div
        style={{
          height: 4,
          borderRadius: tokens.radius.small,
          background: tokens.color.border.subtle,
          overflow: "hidden",
        }}
      >
        <div
          style={{
            height: "100%",
            borderRadius: tokens.radius.small,
            background: done ? tokens.color.success : tokens.color.primary,
            width: `${Math.round((1 - remainingSeconds / totalSeconds) * 100)}%`,
            transition: "width 1s linear",
          }}
        />
      </div>

      <Flex gap={tokens.gap.small}>
        <Button onClick={onReset} style={{ flex: 1 }}>
          {t("timer.reset")}
        </Button>
        <Button
          type="primary"
          onClick={onTogglePause}
          icon={running ? <PauseOutlined /> : <CaretRightOutlined />}
          style={{ flex: 1.4 }}
        >
          {done
            ? t("timer.restart")
            : running
              ? t("timer.pause")
              : t("timer.start")}
        </Button>
      </Flex>
    </Flex>
  );
};
