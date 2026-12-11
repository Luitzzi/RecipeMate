import { Button, Flex, Typography } from "antd";
import { ShoppingCart } from "lucide-react";
import { useTranslation } from "react-i18next";

import { tokens } from "#/theme/tokens.ts";

type WeekSummaryBarProps = {
  week: number;
  recipeCount: number;
  ingredientCount: number;
  onShop: () => void;
};

/** What is planned in a week, with the action to shop for it. */
export const WeekSummaryBar = ({
  week,
  recipeCount,
  ingredientCount,
  onShop,
}: WeekSummaryBarProps) => {
  const { t } = useTranslation("mealPrepping");

  return (
    <Flex align="center" justify="space-between" gap={tokens.gap.medium}>
      <Flex vertical style={{ minWidth: 0 }}>
        <Typography.Text strong ellipsis>
          {t("weekRecipes", { count: recipeCount, week })}
        </Typography.Text>
        <Typography.Text
          type="secondary"
          ellipsis
          style={{ fontSize: tokens.fontSize.small }}
        >
          {t("weekIngredients", { count: ingredientCount })}
        </Typography.Text>
      </Flex>
      <Button
        type="primary"
        size="large"
        icon={<ShoppingCart size={tokens.iconSize.medium} />}
        disabled={recipeCount === 0}
        onClick={onShop}
        style={{ fontSize: tokens.fontSize.medium }}
      >
        {t("toShoppingList")}
      </Button>
    </Flex>
  );
};
