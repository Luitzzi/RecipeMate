import { Flex, Typography } from "antd";

import type { RecipeStepDTOUnion } from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

type AllStepsListProps = {
  steps: RecipeStepDTOUnion[];
  current: number;
  onSelect: (index: number) => void;
};

export const AllStepsList = ({
  steps,
  current,
  onSelect,
}: AllStepsListProps) => (
  <Flex vertical>
    {steps.map((step, index) => {
      const isCurrent = index === current;
      const isPast = index < current;
      return (
        <button
          key={index}
          type="button"
          onClick={() => onSelect(index)}
          aria-current={isCurrent}
          style={{
            width: "100%",
            boxSizing: "border-box",
            padding: tokens.padding.medium,
            display: "flex",
            alignItems: "flex-start",
            gap: tokens.gap.medium,
            border: "none",
            textAlign: "left",
            cursor: "pointer",
            background: isCurrent
              ? tokens.color.background.subtle
              : "transparent",
          }}
        >
          <span
            style={{
              flexShrink: 0,
              width: tokens.controlHeight.small,
              height: tokens.controlHeight.small,
              borderRadius: tokens.controlHeight.small,
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              fontSize: tokens.fontSize.small,
              fontWeight: tokens.fontWeight.strong,
              boxSizing: "border-box",
              background: isCurrent
                ? tokens.color.primary
                : isPast
                  ? tokens.color.fill
                  : "transparent",
              color: isCurrent
                ? tokens.color.text.onPrimary
                : tokens.color.text.secondary,
              border: isCurrent || isPast ? undefined : tokens.border,
            }}
          >
            {index + 1}
          </span>
          <Typography.Text
            style={{
              fontSize: tokens.fontSize.small,
              color: isPast
                ? tokens.color.text.tertiary
                : tokens.color.text.primary,
              display: "-webkit-box",
              WebkitLineClamp: 2,
              WebkitBoxOrient: "vertical",
              overflow: "hidden",
            }}
          >
            {step.description}
          </Typography.Text>
        </button>
      );
    })}
  </Flex>
);
