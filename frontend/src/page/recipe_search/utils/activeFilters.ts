import type { TFunction } from "i18next";

import type { SelectOption } from "#/common/components/input/SelectOption.ts";
import {
  CUISINE_OPTIONS,
  DIET_OPTIONS,
  LANGUAGE_OPTIONS,
  RECIPE_PROPERTY_OPTIONS,
} from "#/common/enumOptions.ts";
import { DIFFICULTY_OPTIONS } from "#/page/recipe_creation/utils/recipeMapper.ts";
import type { RecipeSearchFormValues } from "#/page/recipe_search/utils/recipeSearchFormUtils.ts";

/** A filter option of a search, shown as a tag below the search box. */
export type ActiveFilter = {
  key: string;
  label: string;
  /** Returns the values without this filter. Filters without it can not be removed. */
  remove?: (values: RecipeSearchFormValues) => RecipeSearchFormValues;
};

const labelOf = <T extends string | number>(
  options: SelectOption<T>[],
  value: T,
): string => {
  const label = options.find((option) => option.value === value)?.label;
  return typeof label === "string" ? label : String(value);
};

/** The filters of the searched form values, one entry per selected option. */
export const getActiveFilters = (
  values: RecipeSearchFormValues,
  t: TFunction<"recipeSearch">,
): ActiveFilter[] => {
  const filters: ActiveFilter[] = [];

  if (values.title)
    filters.push({
      key: "title",
      label: t("filters.title", { title: values.title }),
      remove: (current) => ({ ...current, title: undefined }),
    });

  // The language is always set, so it can not be removed
  filters.push({
    key: "language",
    label: t("filters.language", {
      language: labelOf(LANGUAGE_OPTIONS, values.language),
    }),
  });

  values.ingredients.forEach((ingredient) =>
    filters.push({
      key: `ingredient-${ingredient.name}`,
      label: ingredient.name,
      remove: (current) => ({
        ...current,
        ingredients: current.ingredients.filter(
          (candidate) => candidate.name !== ingredient.name,
        ),
      }),
    }),
  );

  if (values.diet)
    filters.push({
      key: "diet",
      label: labelOf(DIET_OPTIONS, values.diet),
      remove: (current) => ({ ...current, diet: undefined }),
    });

  // A cleared InputNumber holds null instead of undefined
  if (typeof values.cookingTime === "number")
    filters.push({
      key: "cookingTime",
      label: t("filters.maxCookTime", { minutes: values.cookingTime }),
      remove: (current) => ({ ...current, cookingTime: undefined }),
    });

  if (values.difficulty)
    filters.push({
      key: "difficulty",
      label: labelOf(DIFFICULTY_OPTIONS, values.difficulty as 1 | 2 | 3 | 4),
      remove: (current) => ({ ...current, difficulty: undefined }),
    });

  (values.cuisines ?? []).forEach((cuisine) =>
    filters.push({
      key: `cuisine-${cuisine}`,
      label: labelOf(CUISINE_OPTIONS, cuisine),
      remove: (current) => ({
        ...current,
        cuisines: (current.cuisines ?? []).filter(
          (candidate) => candidate !== cuisine,
        ),
      }),
    }),
  );

  (values.properties ?? []).forEach((property) =>
    filters.push({
      key: `property-${property}`,
      label: labelOf(RECIPE_PROPERTY_OPTIONS, property),
      remove: (current) => ({
        ...current,
        properties: (current.properties ?? []).filter(
          (candidate) => candidate !== property,
        ),
      }),
    }),
  );

  return filters;
};
