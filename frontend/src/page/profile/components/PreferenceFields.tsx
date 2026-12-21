import { Form, Select, Switch, Tag } from "antd";
import { useTranslation } from "react-i18next";

import type { IngredientUiDTO } from "#/generated/interface-api.ts";
import {
  ALLERGENS,
  COOKING_SKILLS,
  CUISINES,
  DIETS,
  PREFERENCES_FORM_FIELDS,
} from "#/page/profile/utils/preferencesFormUtils.ts";

/*
 * Form fields of the preferences, used by the profile page and the onboarding wizard.
 * Short value lists are clickable tags (one click instead of opening a dropdown),
 * the long ingredient list stays a searchable select.
 */

export const DietField = () => {
  const { t } = useTranslation();
  return (
    <Form.Item
      name={PREFERENCES_FORM_FIELDS.diet}
      label={t("profile.preferences.diet")}
      rules={[
        { required: true, message: t("profile.preferences.dietRequired") },
      ]}
    >
      <Tag.CheckableTagGroup
        options={DIETS.map((diet) => ({
          value: diet,
          label: t(`enums.diet.${diet}`),
        }))}
      />
    </Form.Item>
  );
};

export const CookingSkillField = () => {
  const { t } = useTranslation();
  return (
    <Form.Item
      name={PREFERENCES_FORM_FIELDS.cookingSkill}
      label={t("profile.preferences.cookingSkill")}
      // The group returns null when the selected tag is clicked again, the DTO expects undefined
      normalize={(value: unknown) => value ?? undefined}
    >
      <Tag.CheckableTagGroup
        options={COOKING_SKILLS.map((skill) => ({
          value: skill,
          label: t(`enums.cookingSkill.${skill}`),
        }))}
      />
    </Form.Item>
  );
};

export const CuisinesField = () => {
  const { t } = useTranslation();
  return (
    <Form.Item
      name={PREFERENCES_FORM_FIELDS.preferredCuisines}
      label={t("profile.preferences.preferredCuisines")}
      extra={t("profile.preferences.multipleHint")}
    >
      <Tag.CheckableTagGroup
        multiple
        options={CUISINES.map((cuisine) => ({
          value: cuisine,
          label: t(`enums.cuisine.${cuisine}`),
        }))}
      />
    </Form.Item>
  );
};

export const AllergensField = () => {
  const { t } = useTranslation();
  return (
    <Form.Item
      name={PREFERENCES_FORM_FIELDS.allergens}
      label={t("profile.preferences.allergens")}
      extra={t("profile.preferences.multipleHint")}
    >
      <Tag.CheckableTagGroup
        multiple
        options={ALLERGENS.map((allergen) => ({
          value: allergen,
          label: t(`enums.allergen.${allergen}`),
        }))}
      />
    </Form.Item>
  );
};

type DislikedIngredientsFieldProps = {
  ingredients?: IngredientUiDTO[];
  loading: boolean;
};

export const DislikedIngredientsField = ({
  ingredients,
  loading,
}: DislikedIngredientsFieldProps) => {
  const { t } = useTranslation();
  return (
    <Form.Item
      name={PREFERENCES_FORM_FIELDS.dislikedIngredientIds}
      label={t("profile.preferences.dislikedIngredients")}
      extra={t("profile.preferences.dislikedIngredientsHint")}
    >
      <Select
        mode={"multiple"}
        showSearch
        allowClear
        optionFilterProp={"label"}
        placeholder={t("profile.preferences.dislikedIngredientsPlaceholder")}
        loading={loading}
        options={ingredients?.map((ingredient) => ({
          value: ingredient.id,
          label: ingredient.name,
        }))}
      />
    </Form.Item>
  );
};

export const NewsletterField = () => {
  const { t } = useTranslation();
  return (
    <Form.Item
      name={PREFERENCES_FORM_FIELDS.newsletterEnabled}
      label={t("profile.preferences.newsletterEnabled")}
      extra={t("profile.preferences.newsletterEnabledHelp")}
      valuePropName={"checked"}
    >
      <Switch />
    </Form.Item>
  );
};
