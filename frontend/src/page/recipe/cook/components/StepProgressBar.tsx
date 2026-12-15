import { Flex } from "antd";
import { useTranslation } from "react-i18next";

import { tokens } from "#/theme/tokens.ts";

type StepProgressBarProps = {
  total: number;
  current: number;
  /** Desktop: segments are clickable to jump to a step. Mobile: purely decorative. */
  onSelect?: (index: number) => void;
};

const segmentHeight = 4;

export const StepProgressBar = ({
  total,
  current,
  onSelect,
}: StepProgressBarProps) => {
  const { t } = useTranslation("recipeCook");

  return (
    <Flex gap={tokens.gap.xsmall}>
      {Array.from({ length: total }, (_, index) => {
        const past = index <= current;
        const segment = (
          <span
            style={{
              display: "block",
              width: "100%",
              height: segmentHeight,
              borderRadius: tokens.radius.small,
              background: past
                ? tokens.color.primary
                : tokens.color.border.subtle,
              opacity: index < current ? 0.45 : 1,
            }}
          />
        );

        if (!onSelect) {
          return (
            <div key={index} style={{ flex: 1 }}>
              {segment}
            </div>
          );
        }

        return (
          <button
            key={index}
            type="button"
            onClick={() => onSelect(index)}
            aria-label={t("stepAriaLabel", { step: index + 1 })}
            style={{
              flex: 1,
              padding: 0,
              border: "none",
              background: "transparent",
              cursor: "pointer",
            }}
          >
            {segment}
          </button>
        );
      })}
    </Flex>
  );
};
