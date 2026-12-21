import { Button, Card, Divider, Flex, Form, Skeleton } from "antd";
import { SlidersHorizontal } from "lucide-react";
import { useTranslation } from "react-i18next";

import {
  AllergensField,
  CookingSkillField,
  CuisinesField,
  DietField,
  DislikedIngredientsField,
  NewsletterField,
} from "#/page/profile/components/PreferenceFields.tsx";
import { usePreferences } from "#/page/profile/hooks/usePreferences.ts";
import type { PreferencesFormValues } from "#/page/profile/utils/preferencesFormUtils.ts";
import { tokens } from "#/theme/tokens.ts";

export const PreferencesForm = () => {
  const [form] = Form.useForm<PreferencesFormValues>();
  const { t } = useTranslation();
  const {
    initialValues,
    ingredients,
    ingredientsLoading,
    loading,
    ready,
    save,
    saving,
  } = usePreferences();

  return (
    <Card
      title={
        <Flex align="center" gap={tokens.gap.small}>
          <SlidersHorizontal size={tokens.iconSize.medium} />
          {t("profile.preferences.title")}
        </Flex>
      }
    >
      {loading || !initialValues ? (
        <Skeleton active paragraph={{ rows: 6 }} />
      ) : (
        <Form
          form={form}
          layout={"vertical"}
          // Mounted only with loaded preferences, so the initial values are complete
          initialValues={initialValues}
          onFinish={(values) => void save(values)}
          disabled={!ready}
        >
          <DietField />
          <CookingSkillField />
          <Divider />
          <CuisinesField />
          <AllergensField />
          <Divider />
          <DislikedIngredientsField
            ingredients={ingredients}
            loading={ingredientsLoading}
          />
          <Divider />
          <NewsletterField />
          <Flex justify="end">
            <Button type={"primary"} htmlType={"submit"} loading={saving}>
              {t("buttons.save")}
            </Button>
          </Flex>
        </Form>
      )}
    </Card>
  );
};
