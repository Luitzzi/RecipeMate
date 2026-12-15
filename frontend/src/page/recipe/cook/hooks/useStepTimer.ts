import { useEffect, useState } from "react";

export type StepTimerState = {
  stepIndex: number;
  totalSeconds: number;
  remainingSeconds: number;
  running: boolean;
  done: boolean;
};

export const formatCountdown = (seconds: number) => {
  const minutes = Math.floor(seconds / 60);
  const rest = seconds % 60;
  return `${minutes.toString().padStart(2, "0")}:${rest.toString().padStart(2, "0")}`;
};

/**
 * A single countdown timer, at most one of which is active at a time, tied to the recipe
 * step it was started on. Kept running (and shown via a banner) while the user navigates
 * to other steps, same as a kitchen timer would.
 */
export const useStepTimer = () => {
  const [timer, setTimer] = useState<StepTimerState | null>(null);

  useEffect(() => {
    if (!timer?.running) return;
    const interval = setInterval(() => {
      setTimer((current) => {
        if (!current?.running) return current;
        const remainingSeconds = current.remainingSeconds - 1;
        return remainingSeconds <= 0
          ? { ...current, remainingSeconds: 0, running: false, done: true }
          : { ...current, remainingSeconds };
      });
    }, 1000);
    return () => clearInterval(interval);
  }, [timer?.running]);

  const togglePause = (stepIndex: number, totalSeconds: number) =>
    setTimer((current) =>
      current?.stepIndex === stepIndex && !current.done
        ? { ...current, running: !current.running }
        : {
            stepIndex,
            totalSeconds,
            remainingSeconds: totalSeconds,
            running: true,
            done: false,
          },
    );

  const reset = (stepIndex: number, totalSeconds: number) =>
    setTimer({
      stepIndex,
      totalSeconds,
      remainingSeconds: totalSeconds,
      running: false,
      done: false,
    });

  return { timer, togglePause, reset };
};
