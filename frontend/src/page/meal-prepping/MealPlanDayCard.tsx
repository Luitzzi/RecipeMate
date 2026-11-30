import { PlusOutlined } from "@ant-design/icons";
import { Button, Empty, Flex } from "antd";
import type { Dayjs } from "dayjs";
import { useTranslation } from "react-i18next";

import type {
  MealPlanDayUiDTO,
  RecipeUiDTO,
} from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

import { MealPlanRecipeCard } from "./MealPlanRecipeCard.tsx";
import { RecipePickerPopover } from "./RecipePickerPopover.tsx";

type MealPlanDayCardProps = {
  date: Dayjs;
  day: MealPlanDayUiDTO;
  recipes: RecipeUiDTO[];
  recipesById: Map<number, RecipeUiDTO>;
  onChange: (day: MealPlanDayUiDTO) => void;
};

/** The recipes planned for one day, one card each, with add and remove. */
export const MealPlanDayCard = (props: MealPlanDayCardProps) => {
  const { day, recipes, recipesById, onChange } = props;

  const { t } = useTranslation("mealPrepping");

  const removeRecipe = (index: number) =>
    onChange({
      ...day,
      recipeIds: day.recipeIds.filter((_, i) => i !== index),
    });

  return (
    <Flex vertical gap={tokens.gap.medium}>
      {day.recipeIds.length === 0 ? (
        <Empty
          image={Empty.PRESENTED_IMAGE_SIMPLE}
          description={t("noRecipesPlannedDay")}
        />
      ) : (
        day.recipeIds.map((recipeId, index) => (
          <MealPlanRecipeCard
            // The same recipe can be planned multiple times a day
            key={`${recipeId}-${index}`}
            recipe={recipesById.get(recipeId)}
            onRemove={() => removeRecipe(index)}
          />
        ))
      )}

      <RecipePickerPopover
        recipes={recipes}
        onPick={(recipe) =>
          onChange({
            ...day,
            recipeIds: [...day.recipeIds, recipe.id as number],
          })
        }
      >
        <Button type="dashed" size="large" block icon={<PlusOutlined />}>
          {t("addRecipe")}
        </Button>
      </RecipePickerPopover>
    </Flex>
  );
};
