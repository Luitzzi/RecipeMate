import type {
  RecipeIngredientUiDTO,
  ShoppingListItemUiDTO,
} from "#/generated/interface-api.ts";

/** Maps ingredients of one or several recipes to items for the shopping list. */
export const toShoppingListItems = (
  ingredients: RecipeIngredientUiDTO[],
): ShoppingListItemUiDTO[] =>
  ingredients.map(({ ingredient, amount, unit }) => ({
    ingredient,
    amount,
    unit,
    checked: false,
  }));
