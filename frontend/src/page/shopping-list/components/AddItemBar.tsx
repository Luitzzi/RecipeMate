import { PlusOutlined } from "@ant-design/icons";
import { AutoComplete, Button, Flex, Form, InputNumber, Select } from "antd";
import { useMemo } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { useFetch } from "#/common/hooks/useFetch.ts";
import { useRecipeFormats } from "#/common/hooks/useRecipeFormats.ts";
import { normalizeString } from "#/common/normalizeString.ts";
import { toApiLanguage } from "#/common/toApiLanguage.ts";
import type { ShoppingListItemUiDTO, Unit } from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

type AddItemFormValues = {
  name: string;
  amount?: number | null;
  unit?: Unit;
};

type AddItemBarProps = {
  adding: boolean;
  /** @returns whether the item was added */
  onAdd: (item: ShoppingListItemUiDTO) => Promise<boolean>;
};

/** Adds a known ingredient, or any other text as free text. */
export const AddItemBar = ({ adding, onAdd }: AddItemBarProps) => {
  const { t, i18n } = useTranslation("shoppingList");
  const { ingredient: ingredientApi } = useApi();
  const { unitOptions } = useRecipeFormats();
  const [form] = Form.useForm<AddItemFormValues>();
  const language = toApiLanguage(i18n.resolvedLanguage);

  const [ingredients] = useFetch(
    () => ingredientApi.getAllStandingDataAndCustomIngredients({ language }),
    [language],
  );
  const ingredientsByName = useMemo(
    () =>
      new Map(
        ingredients?.map((ingredient) => [
          normalizeString(ingredient.name),
          ingredient,
        ]),
      ),
    [ingredients],
  );
  const options = useMemo(
    () => [...ingredientsByName.values()].map(({ name }) => ({ value: name })),
    [ingredientsByName],
  );

  const submit = async ({ name, amount, unit }: AddItemFormValues) => {
    if (adding) return;
    const ingredient = ingredientsByName.get(normalizeString(name));
    const added = await onAdd({
      ...(ingredient ? { ingredient } : { name: name.trim() }),
      amount: amount ?? undefined,
      unit,
      checked: false,
    });
    if (added) form.resetFields();
  };

  return (
    <Form form={form} onFinish={submit}>
      <Flex vertical gap={tokens.gap.small}>
        <Form.Item
          name="name"
          rules={[
            {
              required: true,
              whitespace: true,
              message: t("add.nameRequired"),
            },
            { max: 255 },
          ]}
          validateTrigger="onSubmit"
          style={{ marginBottom: 0 }}
        >
          <AutoComplete
            options={options}
            placeholder={t("add.placeholder")}
            aria-label={t("add.placeholder")}
            // Otherwise Enter would replace the typed text by the first option
            defaultActiveFirstOption={false}
            // The virtual list scrolls via JS, on touch devices the page would
            // scroll instead of the dropdown. Downsides of the native scrolling:
            // - Swiping on at the end of the list scrolls the page
            //   (avoidable with `overscroll-behavior: contain`).
            // - All matches are rendered. If typing gets slow, limit their number.
            virtual={false}
            size="large"
            showSearch={{
              filterOption: (input, option) =>
                input.trim() !== "" &&
                normalizeString(option?.value ?? "").includes(
                  normalizeString(input),
                ),
            }}
            // Submitted here, because an open dropdown blocks the form submit.
            // A highlighted option is already applied at this point.
            onKeyDown={(event) => {
              if (event.key !== "Enter" || event.nativeEvent.isComposing)
                return;
              event.preventDefault();
              form.submit();
            }}
          />
        </Form.Item>
        <Flex gap={tokens.gap.small}>
          <Form.Item name="amount" style={{ marginBottom: 0 }}>
            <InputNumber
              min={0}
              size="large"
              placeholder={t("add.amount")}
              aria-label={t("add.amount")}
              style={{ width: tokens.width.numberField }}
            />
          </Form.Item>
          <Form.Item
            name="unit"
            style={{ flex: 1, minWidth: 0, marginBottom: 0 }}
          >
            <Select
              size="large"
              allowClear
              options={unitOptions}
              placeholder={t("add.unit")}
              aria-label={t("add.unit")}
            />
          </Form.Item>
          <Button
            type="primary"
            htmlType="submit"
            icon={<PlusOutlined />}
            loading={adding}
            size="large"
          >
            {t("add.submit")}
          </Button>
        </Flex>
      </Flex>
    </Form>
  );
};
