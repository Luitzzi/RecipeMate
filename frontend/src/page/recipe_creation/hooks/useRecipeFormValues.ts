import { useApi } from "#/api/apiContext.ts";
import { useFetch } from "#/common/hooks/useFetch.ts";
import { getEmptyRecipeForm } from "#/page/recipe_creation/utils/recipeCreationFormUtils.ts";
import { toRecipeCreationFormValues } from "#/page/recipe_creation/utils/recipeMapper.ts";

/**
 * Initial values of the recipe form: empty to create a recipe, the loaded recipe with the
 * download urls of its images (in the order of the recipe) to edit one.
 * Undefined until loaded.
 */
export const useRecipeFormValues = (recipeId: number | undefined) => {
  const { recipeApi, imageApi } = useApi();

  return useFetch(async () => {
    if (recipeId === undefined) return getEmptyRecipeForm();

    const recipe = await recipeApi.get(recipeId);
    const imageUrls =
      recipe.imageKeys.length > 0
        ? await imageApi.getSortedDownloadUrls(recipe.imageKeys)
        : [];
    return toRecipeCreationFormValues(recipe, imageUrls);
  }, [recipeId]);
};
