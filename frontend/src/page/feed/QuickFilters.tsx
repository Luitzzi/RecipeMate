import { Button, Flex } from "antd";
import { useTranslation } from "react-i18next";

import {
  Diet,
  type RecipeFilterUiDTO,
  RecipeProperty,
} from "#/generated/interface-api.ts";
import { useOpenRecipeSearch } from "#/page/feed/useOpenRecipeSearch.ts";
import { tokens } from "#/theme/tokens.ts";

const QUICK_FILTERS: {
  key: "quick" | "vegetarian" | "mealPrep" | "lowCarb";
  filter: Partial<RecipeFilterUiDTO>;
}[] = [
  { key: "quick", filter: { maxCookTimeInMinutes: 30 } },
  { key: "vegetarian", filter: { diet: Diet.VEGETARIAN } },
  { key: "mealPrep", filter: { properties: [RecipeProperty.MEAL_PREP] } },
  { key: "lowCarb", filter: { properties: [RecipeProperty.LOW_CARB] } },
];

/** Shortcuts that open the recipe search with a common filter. */
export const QuickFilters = () => {
  const { t } = useTranslation("feed");
  const openRecipeSearch = useOpenRecipeSearch();

  return (
    <Flex gap={tokens.gap.small} style={{ overflowX: "scroll" }}>
      {QUICK_FILTERS.map(({ key, filter }) => (
        <Button key={key} onClick={() => openRecipeSearch(filter)}>
          {t(`filters.${key}`)}
        </Button>
      ))}
    </Flex>
  );
};
