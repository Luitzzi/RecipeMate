import { Form, Pagination } from "antd";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useLocation } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import { useEffectOnce } from "#/common/hooks/useEffectOnce.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type { RecipeFilterUiDTO } from "#/generated/interface-api.ts";
import { ActiveFilters } from "#/page/recipe_search/components/ActiveFilters.tsx";
import { RecipeSearchBox } from "#/page/recipe_search/components/RecipeSearchBox.tsx";
import { RecipeSearchResults } from "#/page/recipe_search/components/RecipeSearchResults.tsx";
import {
  type RecipeSearchPath,
  useRecipeCornerActions,
} from "#/page/recipe_search/hooks/useRecipeCornerActions.tsx";
import {
  type ActiveFilter,
  getActiveFilters,
} from "#/page/recipe_search/utils/activeFilters.ts";
import { toRecipeFilterUiDTO } from "#/page/recipe_search/utils/recipeFilterMapper.ts";
import {
  RECIPE_SEARCH_FORM_VALUES_FIELDS,
  type RecipeSearchFormValues,
} from "#/page/recipe_search/utils/recipeSearchFormUtils.ts";
import { tokens } from "#/theme/tokens.ts";

const RESULTS_PER_PAGE = 20;

// TODO LGE/JPI: Handle passed state. See ./search-state-idea.md for possible implementation.

type SearchedFolder = { id: number; name?: string };

export const RecipeSearchPage = () => {
  const { t } = useTranslation("recipeSearch");
  const api = useApi();
  const notify = useNotification();
  const [form] = Form.useForm<RecipeSearchFormValues>();

  // Navigation state: FeedPage and FolderPage set the path, FolderPage also the folder
  const navigationState = useLocation().state as {
    path?: RecipeSearchPath;
    filter?: { folderId?: number; folderName?: string; title?: string };
  } | null;

  // The folder the search is limited to. Removing its tag removes the limit.
  const [folder, setFolder] = useState<SearchedFolder | undefined>(() => {
    const folderId = navigationState?.filter?.folderId;
    return folderId === undefined
      ? undefined
      : { id: folderId, name: navigationState?.filter?.folderName };
  });
  // Changing the page must keep the searched filter, even if the form was edited since
  const [searchedFilter, setSearchedFilter] = useState<RecipeFilterUiDTO>();
  // The form values of the last search, shown as removable tags
  const [searchedValues, setSearchedValues] =
    useState<RecipeSearchFormValues>();

  const [searchRecipes, resultPage, searching, searchError] = useMutation(
    (filter: RecipeFilterUiDTO, page: number) =>
      api.recipe.filter(filter, { page, size: RESULTS_PER_PAGE }),
  );

  const searchRecipesWithErrorHandling = (
    filter: RecipeFilterUiDTO,
    page: number,
  ) =>
    searchRecipes(filter, page).catch(() =>
      notify.error({ title: "Die Suche ist fehlgeschlagen" }),
    );

  const recipeActions = useRecipeCornerActions(
    navigationState?.path ?? "feed",
    folder?.id,
    // Reload the current page, or the previous one if its last recipe was removed
    () => {
      if (!searchedFilter || !resultPage) return;
      const lastOfPage = resultPage.content.length === 1 && resultPage.page > 0;
      searchRecipesWithErrorHandling(
        searchedFilter,
        lastOfPage ? resultPage.page - 1 : resultPage.page,
      );
    },
  );

  /** Without form values only the folder is searched, e.g. when a folder is opened. */
  const runSearch = (
    values: RecipeSearchFormValues | undefined,
    folderId: number | undefined,
  ) => {
    const filter: RecipeFilterUiDTO = values
      ? { ...toRecipeFilterUiDTO(values), folderId }
      : { folderId, ingredientIds: [], cuisines: [], properties: [] };
    setSearchedFilter(filter);
    setSearchedValues(values);
    return searchRecipesWithErrorHandling(filter, 0);
  };

  // If the search is accessed via a folder, search its recipes right away
  useEffectOnce(() => {
    const title = navigationState?.filter?.title;
    if (title) {
      // E.g. the feed search: the title is set in the form and the search starts with the form's values
      form.setFieldValue(RECIPE_SEARCH_FORM_VALUES_FIELDS.title, title);
      runSearch(form.getFieldsValue(true), folder?.id);
    } else if (folder) {
      runSearch(undefined, folder.id);
    }
  });

  const handleSearch = (values: RecipeSearchFormValues) =>
    runSearch(values, folder?.id);

  // The form is reset to the searched values without the removed filter
  const handleRemoveFilter = (filter: ActiveFilter) => {
    if (!filter.remove || !searchedValues) return;
    const values = filter.remove(searchedValues);
    form.setFieldsValue(values);
    runSearch(values, folder?.id);
  };

  const handleRemoveFolder = () => {
    setFolder(undefined);
    runSearch(searchedValues, undefined);
  };

  return (
    <>
      <RecipeSearchBox
        form={form}
        onSearch={handleSearch}
        searching={searching}
      />
      <ActiveFilters
        filters={searchedValues ? getActiveFilters(searchedValues, t) : []}
        folderLabel={
          folder
            ? folder.name
              ? t("filters.folder", { name: folder.name })
              : t("filters.folderUnknown")
            : undefined
        }
        onRemoveFolder={handleRemoveFolder}
        onRemove={handleRemoveFilter}
      />

      <SectionHeader
        title={
          folder?.name
            ? t("resultsInFolder", { name: folder.name })
            : t("results")
        }
        description={
          resultPage && !searchError
            ? t("found", { count: resultPage.totalElements })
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
