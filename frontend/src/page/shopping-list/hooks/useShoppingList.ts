import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import { toApiLanguage } from "#/common/toApiLanguage.ts";
import type { ShoppingListItemUiDTO } from "#/generated/interface-api.ts";

/**
 * The user's shopping list. Changes of existing items are shown immediately,
 * if saving fails the list is loaded again.
 */
export const useShoppingList = () => {
  const { t, i18n } = useTranslation("shoppingList");
  const { shoppingList } = useApi();
  const notify = useNotification();
  const language = toApiLanguage(i18n.resolvedLanguage);

  const [items, setItems] = useState<ShoppingListItemUiDTO[]>();

  const [fetchList, , , loadError] = useMutation(() =>
    shoppingList.get({ language }),
  );
  const [postItems, , adding] = useMutation(
    (newItems: ShoppingListItemUiDTO[]) =>
      shoppingList.addItems(newItems, { language }),
  );

  const reload = () =>
    fetchList()
      .then((list) => setItems(list.items))
      .catch((error: Error) =>
        notify.error({ title: t("loadFailed"), description: error.message }),
      );

  useEffect(() => {
    reload();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [language]);

  /** @returns whether the item was added */
  const addItem = (item: ShoppingListItemUiDTO) =>
    postItems([item])
      .then((list) => {
        setItems(list.items);
        return true;
      })
      .catch((error: Error) => {
        notify.error({ title: t("addFailed"), description: error.message });
        return false;
      });

  const changeOptimistically = (
    change: (items: ShoppingListItemUiDTO[]) => ShoppingListItemUiDTO[],
    save: () => Promise<void>,
  ) => {
    setItems((previous) => previous && change(previous));
    save().catch((error: Error) => {
      notify.error({ title: t("saveFailed"), description: error.message });
      reload();
    });
  };

  const updateItem = (item: ShoppingListItemUiDTO) =>
    changeOptimistically(
      (previous) =>
        previous.map((other) => (other.id === item.id ? item : other)),
      () => shoppingList.updateItem(item.id!, item),
    );

  const removeItem = (item: ShoppingListItemUiDTO) =>
    changeOptimistically(
      (previous) => previous.filter((other) => other.id !== item.id),
      () => shoppingList.removeItem(item.id!),
    );

  const removeCheckedItems = () =>
    changeOptimistically(
      (previous) => previous.filter((item) => !item.checked),
      () => shoppingList.removeCheckedItems(),
    );

  return {
    items,
    loadError,
    adding,
    reload,
    addItem,
    updateItem,
    removeItem,
    removeCheckedItems,
  };
};
