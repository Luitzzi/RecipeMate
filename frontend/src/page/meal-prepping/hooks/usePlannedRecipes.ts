import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type { RecipeUiDTO } from "#/generated/interface-api.ts";

/**
 * Recipes of the meal plan by ID. Picked recipes are added directly, the other planned ones are loaded
 * once.
 */
export const usePlannedRecipes = (recipeIds: number[]) => {
  const { t } = useTranslation("mealPrepping");
  const { recipeApi } = useApi();
  const notification = useNotification();

  const [recipesById, setRecipesById] = useState<Map<number, RecipeUiDTO>>(
    new Map(),
  );
  const requestedIds = useRef(new Set<number>());

  const addRecipe = (added: RecipeUiDTO) => {
    const id = added.id as number;
    requestedIds.current.add(id);
    setRecipesById((previous) => new Map(previous).set(id, added));
  };

  useEffect(() => {
    recipeIds
      .filter((id) => !requestedIds.current.has(id))
      .forEach((id) => {
        requestedIds.current.add(id);
        recipeApi
          .get(id)
          .then(addRecipe)
          .catch(() => notification.error({ title: t("loadFailed") }));
      });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [recipeIds]);

  return { recipesById, addRecipe };
};
