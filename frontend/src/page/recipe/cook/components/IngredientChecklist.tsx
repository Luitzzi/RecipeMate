import { Checkbox, Flex, Typography } from "antd";

import type { RecipeIngredientUiDTO } from "#/generated/interface-api.ts";
import { useRecipeFormats } from "#/page/recipe/recipeLabels.ts";
import { tokens } from "#/theme/tokens.ts";

type IngredientChecklistProps = {
  ingredients: RecipeIngredientUiDTO[];
  checked: ReadonlySet<string>;
  onToggle: (key: string) => void;
};

const keyOf = (ingredient: RecipeIngredientUiDTO) =>
  String(ingredient.ingredient.id ?? ingredient.ingredient.name);

export const IngredientChecklist = ({
  ingredients,
  checked,
  onToggle,
}: IngredientChecklistProps) => {
  const { formatAmount } = useRecipeFormats();

  return (
    <Flex
      vertical
      style={{
        border: `${tokens.borderWidth}px solid ${tokens.color.border.subtle}`,
        borderRadius: tokens.radius.large,
        overflow: "hidden",
      }}
    >
      {ingredients.map((recipeIngredient, index) => {
        const key = keyOf(recipeIngredient);
        const isChecked = checked.has(key);
        return (
          <label
            key={key}
            style={{
              display: "flex",
              alignItems: "center",
              gap: tokens.gap.medium,
              minHeight: tokens.controlHeight.large,
              padding: `0 ${tokens.padding.medium}px`,
              cursor: "pointer",
              borderTop:
                index > 0
                  ? `${tokens.borderWidth}px solid ${tokens.color.border.subtle}`
                  : undefined,
            }}
          >
            <Checkbox checked={isChecked} onChange={() => onToggle(key)} />
            <Typography.Text
              style={{
                flex: 1,
                color: isChecked ? tokens.color.text.tertiary : undefined,
                textDecoration: isChecked ? "line-through" : undefined,
              }}
            >
              {recipeIngredient.ingredient.name}
            </Typography.Text>
            <Typography.Text
              strong
              style={{
                flexShrink: 0,
                color: isChecked ? tokens.color.text.tertiary : undefined,
              }}
            >
              {formatAmount(recipeIngredient.amount, recipeIngredient.unit)}
            </Typography.Text>
          </label>
        );
      })}
    </Flex>
  );
};
