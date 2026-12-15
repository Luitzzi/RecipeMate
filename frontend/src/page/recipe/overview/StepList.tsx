import { Card, Flex, Typography } from "antd";
import { useTranslation } from "react-i18next";

import type { RecipeStepDTOUnion } from "#/generated/interface-api.ts";
import {
  getStepDetails,
  useRecipeFormats,
} from "#/page/recipe/recipeLabels.ts";
import { tokens } from "#/theme/tokens.ts";

type StepListProps = {
  steps: RecipeStepDTOUnion[];
};

export const StepList = ({ steps }: StepListProps) => {
  const { formatMinutes } = useRecipeFormats();
  const { t: tOverview } = useTranslation("recipeOverview");
  const { t: tEnum } = useTranslation("enums");

  if (steps.length === 0) {
    return (
      <Typography.Text type="secondary">{tOverview("noSteps")}</Typography.Text>
    );
  }

  return (
    <Flex vertical gap={tokens.gap.medium}>
      {steps.map((step, index) => (
        <Card
          key={index}
          size="small"
          title={`${index + 1}. ${tEnum(`stepMethod.${step.stepMethod}`)}`}
          extra={
            <Typography.Text type="secondary">
              {getStepDetails(step, tEnum, formatMinutes, tOverview("preheat"))}
            </Typography.Text>
          }
        >
          <Typography.Paragraph style={{ margin: 0, whiteSpace: "pre-line" }}>
            {step.description}
          </Typography.Paragraph>
        </Card>
      ))}
    </Flex>
  );
};
