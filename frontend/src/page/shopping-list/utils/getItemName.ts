import type { ShoppingListItemUiDTO } from "#/generated/interface-api.ts";

/** Items are either an ingredient or free text. */
export const getItemName = ({ ingredient, name }: ShoppingListItemUiDTO) =>
  ingredient?.name ?? name ?? "";
