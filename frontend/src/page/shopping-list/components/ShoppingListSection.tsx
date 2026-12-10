import { Card, Flex, Typography } from "antd";
import type { ReactNode } from "react";
import { useTranslation } from "react-i18next";

import { TitleDivider } from "#/common/components/SectionHeader.tsx";
import {
  IngredientType,
  type ShoppingListItemUiDTO,
} from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

import {
  ShoppingListItem,
  type ShoppingListItemActions,
} from "./ShoppingListItem.tsx";

type ShoppingListSectionProps = ShoppingListItemActions & {
  title: string;
  items: ShoppingListItemUiDTO[];
  /** Shown above the items. */
  extra?: ReactNode;
  groupByCategory?: boolean;
};

const getCategory = (item: ShoppingListItemUiDTO) =>
  item.ingredient?.type ?? IngredientType.OTHER;

/** Card with the unchecked items first and the checked ones at the bottom. */
export const ShoppingListSection = ({
  title,
  items,
  extra,
  groupByCategory = false,
  ...actions
}: ShoppingListSectionProps) => {
  const { t } = useTranslation("enums");

  const uncheckedItems = items.filter((item) => !item.checked);
  const checkedItems = items.filter((item) => item.checked);
  const categories = [...new Set(uncheckedItems.map(getCategory))]
    .map((type) => ({
      type,
      label: t(`ingredientType.${type}`),
      items: uncheckedItems.filter((item) => getCategory(item) === type),
    }))
    .sort((a, b) => a.label.localeCompare(b.label));

  const renderItems = (itemsToRender: ShoppingListItemUiDTO[]) =>
    itemsToRender.map((item) => (
      <ShoppingListItem key={item.id} item={item} {...actions} />
    ));

  return (
    <Card size="small">
      <Flex vertical gap={tokens.gap.small}>
        <TitleDivider title={title} level={5} />
        {extra}
        {groupByCategory
          ? categories.map((category) => (
              <Flex key={category.type} vertical gap={tokens.gap.small}>
                <Typography.Text type="secondary">
                  {category.label}
                </Typography.Text>
                {renderItems(category.items)}
              </Flex>
            ))
          : renderItems(uncheckedItems)}
        {renderItems(checkedItems)}
      </Flex>
    </Card>
  );
};
