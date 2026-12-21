import { useEffect } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { useFetchOnce } from "#/common/hooks/useFetchOnce.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import { toApiLanguage } from "#/common/toApiLanguage.ts";
import {
  type PreferencesFormValues,
  toFormValues,
  toUserUiDTO,
} from "#/page/profile/utils/preferencesFormUtils.ts";

/**
 * Loads the preferences and the selectable ingredients and saves changed preferences.
 * Shared by the profile page and the onboarding wizard.
 */
export const usePreferences = () => {
  const api = useApi();
  const notify = useNotification();
  const { t, i18n } = useTranslation();
  const language = toApiLanguage(i18n.resolvedLanguage);

  const [preferences, loading, loadError] = useFetchOnce(() =>
    api.user.getPreferences({ language }),
  );
  const [ingredients, ingredientsLoading] = useFetchOnce(() =>
    api.ingredient.getAllStandingDataIngredients({ language }),
  );

  const [save, , saving] = useMutation((values: PreferencesFormValues) =>
    api.user.updatePreferences(toUserUiDTO(values, ingredients ?? []), {
      language,
    }),
  );

  useEffect(() => {
    if (loadError) notify.error({ title: t("profile.preferences.loadFailed") });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [loadError]);

  /** Saves and reports the result. Returns whether saving worked. */
  const saveWithFeedback = async (
    values: PreferencesFormValues,
  ): Promise<boolean> => {
    try {
      await save(values);
      notify.success({ title: t("profile.preferences.saved") });
      return true;
    } catch (error) {
      notify.error({
        title: t("profile.preferences.saveFailed"),
        description: (error as Error).message,
      });
      return false;
    }
  };

  return {
    initialValues: preferences ? toFormValues(preferences) : undefined,
    ingredients,
    ingredientsLoading,
    loading,
    ready: !!preferences && !!ingredients,
    save: saveWithFeedback,
    saving,
  };
};
