import { AutoComplete, type AutoCompleteProps } from "antd";
import { useMemo } from "react";

import { useApi } from "#/api/apiContext.ts";
import { toSelectOptions } from "#/common/components/input/SelectOption.ts";
import { useDebouncedValue } from "#/common/hooks/useDebouncedValue.ts";
import { useFetch } from "#/common/hooks/useFetch.ts";
import { normalizeString } from "#/common/normalizeString.ts";

const SUGGESTION_DEBOUNCE_MS = 300;

/**
 * Title input of the recipe search that suggests the titles of the recipes the user can view.
 * Shared by the search page and the feed, so both search the same way.
 * Works as a form field (`value` / `onChange`) or controlled on its own.
 */
export const RecipeTitleAutoComplete = ({
  value,
  ...props
}: Omit<AutoCompleteProps<string>, "options">) => {
  const api = useApi();
  const debouncedTitle = useDebouncedValue(value, SUGGESTION_DEBOUNCE_MS);
  const [recipeTitles] = useFetch(
    () => api.recipe.getRecipeTitles({ titlePrefix: debouncedTitle ?? "" }),
    [debouncedTitle],
  );
  const titleOptions = useMemo(
    () =>
      toSelectOptions(
        recipeTitles ?? [],
        (title) => title,
        (title) => title,
      ),
    [recipeTitles],
  );

  return (
    <AutoComplete
      value={value}
      options={titleOptions}
      showSearch={{
        filterOption: (input, option) =>
          normalizeString(option?.value ?? "").includes(normalizeString(input)),
      }}
      {...props}
    />
  );
};
