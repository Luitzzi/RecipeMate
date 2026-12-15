import { Checkbox, Flex, Tag, Typography } from "antd";
import { useTranslation } from "react-i18next";

import type { RecipeStepDTOUnion } from "#/generated/interface-api.ts";
import {
  getStepDetails,
  useRecipeFormats,
} from "#/page/recipe/recipeLabels.ts";
import { tokens } from "#/theme/tokens.ts";

type StepViewProps = {
  step: RecipeStepDTOUnion;
  index: number;
  total: number;
  done: boolean;
  onToggleDone: () => void;
};

export const StepView = ({
  step,
  index,
  total,
  done,
  onToggleDone,
}: StepViewProps) => {
  const { formatMinutes } = useRecipeFormats();
  const { t: tCook } = useTranslation("recipeCook");
  const { t: tEnum } = useTranslation("enums");

  const details = getStepDetails(step, tEnum, formatMinutes, tCook("preheat"));

  return (
    <Flex
      vertical
      gap={tokens.gap.large}
      style={{
        flex: 1,
        justifyContent: "center",
        padding: tokens.padding.large,
      }}
    >
      <Flex vertical align="center" gap={tokens.gap.small}>
        <Typography.Text type="secondary">
          {tCook("stepCounter", { current: index + 1, total })}
        </Typography.Text>
        <Flex gap={tokens.gap.small} wrap justify="center">
          <Tag color={tokens.color.primary}>
            {tEnum(`stepMethod.${step.stepMethod}`)}
          </Tag>
          {details && (
            <Typography.Text type="secondary">{details}</Typography.Text>
          )}
        </Flex>
      </Flex>

      <Typography.Paragraph
        style={{
          margin: 0,
          textAlign: "center",
          whiteSpace: "pre-line",
          fontSize: tokens.fontSize.large * 1.5,
        }}
      >
        {step.description}
      </Typography.Paragraph>

      <Flex justify="center">
        <Checkbox checked={done} onChange={onToggleDone}>
          {tCook("markDone")}
        </Checkbox>
      </Flex>
    </Flex>
  );
};
