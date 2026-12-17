import { DeleteOutlined, EditOutlined } from "@ant-design/icons";
import { Button, Checkbox, Flex, Typography } from "antd";
import { useTranslation } from "react-i18next";

import { useRecipeFormats } from "#/common/hooks/useRecipeFormats.ts";
import type { ShoppingListItemUiDTO } from "#/generated/interface-api.ts";
import { getItemName } from "#/page/shopping-list/utils/getItemName.ts";
import { tokens } from "#/theme/tokens.ts";

export type ShoppingListItemActions = {
  onUpdate: (item: ShoppingListItemUiDTO) => void;
  onEdit: (item: ShoppingListItemUiDTO) => void;
  onRemove: (item: ShoppingListItemUiDTO) => void;
};

type ShoppingListItemProps = ShoppingListItemActions & {
  item: ShoppingListItemUiDTO;
};

export const ShoppingListItem = ({
  item,
  onUpdate,
  onEdit,
  onRemove,
}: ShoppingListItemProps) => {
  const { t } = useTranslation("shoppingList");
  const { formatAmount } = useRecipeFormats();
  const name = getItemName(item);
  const amount = formatAmount(item.amount, item.unit);

  return (
    <Flex
      align="center"
      gap={tokens.gap.small}
      style={{
        paddingInlineEnd: tokens.padding.medium,
        borderBottom: `${tokens.borderWidth}px solid ${tokens.color.border.default}`,
      }}
    >
      <Checkbox
        checked={item.checked}
        onChange={({ target }) =>
          onUpdate({ ...item, checked: target.checked })
        }
        style={{
          flex: 1,
          minWidth: 0,
          minHeight: tokens.controlHeight.large,
          paddingInlineStart: tokens.padding.medium,
          paddingBlock: tokens.padding.medium,
        }}
      >
        <Typography.Text
          delete={item.checked}
          type={item.checked ? "secondary" : undefined}
          style={{ overflowWrap: "anywhere" }}
        >
          {name}
        </Typography.Text>
      </Checkbox>
      <Button
        type="text"
        icon={amount ? undefined : <EditOutlined />}
        aria-label={t("edit.action", { name })}
        onClick={() => onEdit(item)}
      >
        {amount}
      </Button>
      <Button
        type="dashed"
        icon={<DeleteOutlined />}
        aria-label={t("delete", { name })}
        onClick={() => onRemove(item)}
      />
    </Flex>
  );
};
