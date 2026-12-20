import { Pagination } from "antd";
import { useState } from "react";
import { useLocation } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type { RecipeFilterUiDTO } from "#/generated/interface-api.ts";
import { RecipeSearchBox } from "#/page/recipe_search/components/RecipeSearchBox.tsx";
import { RecipeSearchResults } from "#/page/recipe_search/components/RecipeSearchResults.tsx";
import {
  type RecipeSearchPath,
  useRecipeCornerActions,
} from "#/page/recipe_search/hooks/useRecipeCornerActions.tsx";
import { toRecipeFilterUiDTO } from "#/page/recipe_search/utils/recipeFilterMapper.ts";
import type { RecipeSearchFormValues } from "#/page/recipe_search/utils/recipeSearchFormUtils.ts";
import { tokens } from "#/theme/tokens.ts";
import { useEffectOnce } from "#/common/hooks/useEffectOnce.ts";

const RESULTS_PER_PAGE = 20;

// TODO LGE/JPI: Handle passed state. See ./search-state-idea.md for possible implementation.

export const RecipeSearchPage = () => {
  const { recipeApi } = useApi();
  const notify = useNotification();

  // Navigation state: FeedPage and FolderPage set the path, FolderPage also the folder id
  const navigationState = useLocation().state as {
    path?: RecipeSearchPath;
    filter?: { folderId?: number };
  } | null;
  const folderId = navigationState?.filter?.folderId;
  const recipeActions = useRecipeCornerActions(navigationState?.path ?? "feed");
  // Changing the page must keep the searched filter, even if the form was edited since
  const [searchedFilter, setSearchedFilter] = useState<RecipeFilterUiDTO>();

  const [searchRecipes, resultPage, searching, searchError] = useMutation(
    (filter: RecipeFilterUiDTO, page: number) =>
      recipeApi.filter(filter, { page, size: RESULTS_PER_PAGE }),
  );

  const searchRecipesWithErrorHandling = (
    filter: RecipeFilterUiDTO,
    page: number,
  ) =>
    searchRecipes(filter, page).catch(() =>
      notify.error({ title: "Die Suche ist fehlgeschlagen" }),
    );

  // If the search is accessed via a folder
  // set the folderId in the filters and search
  useEffectOnce(() => {
    if (folderId === undefined) return;
    const filter: RecipeFilterUiDTO = {
      folderId: folderId,
      ingredientIds: [],
      cuisines: [],
      properties: [],
    };
    setSearchedFilter(filter);
    searchRecipesWithErrorHandling(filter, 0);
  });

  const handleSearch = (values: RecipeSearchFormValues) => {
    const filter = { ...toRecipeFilterUiDTO(values), folderId };
    setSearchedFilter(filter);
    searchRecipesWithErrorHandling(filter, 0);
  };

  return (
    <>
      <RecipeSearchBox onSearch={handleSearch} searching={searching} />

      <SectionHeader
        title={"Ergebnisse"}
        description={
          resultPage && !searchError
            ? `${resultPage.totalElements} Rezepte gefunden`
            : undefined
        }
      />
      {resultPage && !searchError && (
        <>
          <RecipeSearchResults
            recipes={resultPage.content}
            getAction={recipeActions.getAction}
          />
          <Pagination
            align={"center"}
            current={resultPage.page + 1}
            pageSize={resultPage.size}
            total={resultPage.totalElements}
            showSizeChanger={false}
            hideOnSinglePage
            disabled={searching}
            onChange={(page) => {
              if (searchedFilter)
                searchRecipesWithErrorHandling(searchedFilter, page - 1);
            }}
            style={{ marginTop: tokens.margin.medium }}
          />
        </>
      )}
      {recipeActions.Modal}
    </>
  );
};
