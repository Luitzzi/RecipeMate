import { useCallback, useRef, useState } from "react";

import { useApi } from "#/api/apiContext.ts";
import type { RecipeProperty, RecipeUiDTO } from "#/generated/interface-api.ts";

const PAGE_SIZE = 10;

/**
 * Loads the recipes with the given property page by page.
 * `loadNext` appends the next page; it is ignored while loading or when everything is loaded.
 */
export const useRecipesByProperty = (property: RecipeProperty) => {
  const api = useApi();
  const [recipes, setRecipes] = useState<RecipeUiDTO[]>([]);
  const [nextPage, setNextPage] = useState(0);
  const [totalPages, setTotalPages] = useState<number>();
  const [totalElements, setTotalElements] = useState<number>();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<Error>();
  // Guards against parallel requests before the loading state is rendered
  const loadingRef = useRef(false);

  const hasMore = totalPages === undefined || nextPage < totalPages;

  const loadNext = useCallback(async () => {
    if (loadingRef.current || !hasMore) return;
    loadingRef.current = true;
    setLoading(true);
    setError(undefined);
    try {
      const page = await api.recipeApi.filter(
        { properties: [property], ingredientIds: [], cuisines: [] },
        { page: nextPage, size: PAGE_SIZE },
      );
      setRecipes((loaded) => [...loaded, ...page.content]);
      setNextPage(page.page + 1);
      setTotalPages(page.totalPages);
      setTotalElements(page.totalElements);
    } catch (err) {
      setError(err as Error);
    } finally {
      loadingRef.current = false;
      setLoading(false);
    }
  }, [api, property, nextPage, hasMore]);

  return { recipes, totalElements, loading, error, hasMore, loadNext };
};
