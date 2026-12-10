import { ClearOutlined } from "@ant-design/icons";
import {
  Button,
  Checkbox,
  Empty,
  Flex,
  Input,
  Popconfirm,
  Result,
  Spin,
} from "antd";
import { useState } from "react";
import { useTranslation } from "react-i18next";

import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import { useSessionStorage } from "#/common/hooks/useSessionStorage.ts";
import type { ShoppingListItemUiDTO } from "#/generated/interface-api.ts";
import { AddItemBar } from "#/page/shopping-list/components/AddItemBar.tsx";
import { EditItemModal } from "#/page/shopping-list/components/EditItemModal.tsx";
import { ShoppingListSection } from "#/page/shopping-list/components/ShoppingListSection.tsx";
import { useShoppingList } from "#/page/shopping-list/hooks/useShoppingList.ts";
import { tokens } from "#/theme/tokens.ts";
import { Plus } from "lucide-react";

export const ShoppingListPage = () => {
  const { t } = useTranslation(["shoppingList", "common"]);
  const {
    items,
    loadError,
    adding,
    reload,
    addItem,
    updateItem,
    removeItem,
    removeCheckedItems,
  } = useShoppingList();

  const [groupByCategory, setGroupByCategory] = useSessionStorage(
    "shoppingList.groupByCategory",
    false,
  );
  // Kept while the modal closes to avoid text flicker
  const [editedItem, setEditedItem] = useState<ShoppingListItemUiDTO>();
  const [editOpen, setEditOpen] = useState(false);

  const itemActions = {
    onUpdate: updateItem,
    onRemove: removeItem,
    onEdit: (item: ShoppingListItemUiDTO) => {
      setEditedItem(item);
      setEditOpen(true);
    },
  };

  if (!items) {
    return loadError ? (
      <Result
        status="error"
        title={t("loadFailed")}
        extra={<Button onClick={reload}>{t("retry")}</Button>}
      />
    ) : (
      <Flex justify="center">
        <Spin />
      </Flex>
    );
  }

  const ingredientItems = items.filter((item) => item.ingredient);
  const otherItems = items.filter((item) => !item.ingredient);

  return (
    <Flex vertical gap={tokens.gap.medium}>
      {/* Search Bar */}
      <Flex gap={tokens.gap.small}>
        <Input.Search size="large" placeholder="Artikel suchen..." />
        <Button
          type="primary"
          size="large"
          shape="square"
          style={{ aspectRatio: "1/1" }}
          icon={<Plus size={tokens.iconSize.medium} />}
        ></Button>
      </Flex>

      <AddItemBar adding={adding} onAdd={addItem} />

      {items.length === 0 && <Empty description={t("empty")} />}

      {ingredientItems.length > 0 && (
        <ShoppingListSection
          title={t("sections.ingredients")}
          items={ingredientItems}
          groupByCategory={groupByCategory}
          extra={
            <Checkbox
              checked={groupByCategory}
              onChange={({ target }) => setGroupByCategory(target.checked)}
            >
              {t("groupByCategory")}
            </Checkbox>
          }
          {...itemActions}
        />
      )}

      {otherItems.length > 0 && (
        <ShoppingListSection
          title={t("sections.other")}
          items={otherItems}
          {...itemActions}
        />
      )}

      {items.some((item) => item.checked) && (
        <Popconfirm
          title={t("removeCheckedConfirm")}
          okText={t("common:buttons.delete")}
          cancelText={t("common:buttons.cancel")}
          onConfirm={removeCheckedItems}
        >
          <Button danger block icon={<ClearOutlined />}>
            {t("removeChecked")}
          </Button>
        </Popconfirm>
      )}

      <EditItemModal
        open={editOpen}
        item={editedItem}
        onSubmit={(item) => {
          updateItem(item);
          setEditOpen(false);
        }}
        onCancel={() => setEditOpen(false)}
      />
    </Flex>
  );
};
