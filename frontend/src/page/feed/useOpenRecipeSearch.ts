import { useNavigate } from "react-router";

import type { RecipeFilterUiDTO } from "#/generated/interface-api.ts";

/**
 * Opens the recipe search with a prefilled filter, passed as navigation state
 * (same shape as the FolderPage uses).
 * The search page applies the title and starts the search. The other fields are not applied yet,
 * see recipe_search/search-state-idea.md.
 */
export const useOpenRecipeSearch = () => {
  const navigate = useNavigate();

  return (filter: Partial<RecipeFilterUiDTO>) =>
    navigate("/recipe-search", { state: { filter } });
};
