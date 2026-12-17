import { ShoppingCartOutlined } from "@ant-design/icons";
import { Button } from "antd";
import { useTranslation } from "react-i18next";
import { useNavigate } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import { toApiLanguage } from "#/common/toApiLanguage.ts";
import { toShoppingListItems } from "#/common/toShoppingListItems.ts";
import type { RecipeIngredientUiDTO } from "#/generated/interface-api.ts";

type AddToShoppingListButtonProps = {
  ingredients: RecipeIngredientUiDTO[];
};

export const AddToShoppingListButton = ({
  ingredients,
}: AddToShoppingListButtonProps) => {
  const { t, i18n } = useTranslation("shoppingList");
  const api = useApi();
  const notify = useNotification();
  const navigate = useNavigate();

  const [addItems, , adding] = useMutation(() =>
    api.shoppingList.addItems(toShoppingListItems(ingredients), {
      language: toApiLanguage(i18n.resolvedLanguage),
    }),
  );

  const add = () =>
    addItems()
      .then(() =>
        notify.success({
          title: t("fromRecipe.added", { count: ingredients.length }),
          // No <Link>: notifications are rendered outside of the router
          description: (
            <Button type="link" onClick={() => navigate("/shopping-list")}>
              {t("fromRecipe.open")}
            </Button>
          ),
        }),
      )
      .catch((error: Error) =>
        notify.error({
          title: t("fromRecipe.failed"),
          description: error.message,
        }),
      );

  return (
    <Button
      icon={<ShoppingCartOutlined />}
      loading={adding}
      disabled={ingredients.length === 0}
      onClick={add}
    >
      {t("fromRecipe.action")}
    </Button>
  );
};
