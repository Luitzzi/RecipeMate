import { Alert, Button } from "antd";
import { useTranslation } from "react-i18next";

import { formatCountdown } from "#/page/recipe/cook/hooks/useStepTimer.ts";

type TimerBannerProps = {
  stepNumber: number;
  remainingSeconds: number;
  done: boolean;
  onJump: () => void;
};

/** Shown when a timer is running (or has finished) on a step other than the current one. */
export const TimerBanner = ({
  stepNumber,
  remainingSeconds,
  done,
  onJump,
}: TimerBannerProps) => {
  const { t } = useTranslation("recipeCook");

  return (
    <Alert
      type="warning"
      showIcon
      title={t(done ? "timerBanner.done" : "timerBanner.running", {
        step: stepNumber,
      })}
      action={
        <Button size="small" onClick={onJump}>
          {formatCountdown(remainingSeconds)}
        </Button>
      }
    />
  );
};
