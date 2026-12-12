import { Form, InputNumber, Modal, Select } from "antd";
import { useTranslation } from "react-i18next";

import { useRecipeFormats } from "#/common/hooks/useRecipeFormats.ts";
import type { ShoppingListItemUiDTO, Unit } from "#/generated/interface-api.ts";
import { getItemName } from "#/page/shopping-list/utils/getItemName.ts";

type EditItemFormValues = {
  amount?: number | null;
  unit?: Unit;
};

type EditItemModalProps = {
  open: boolean;
  item?: ShoppingListItemUiDTO;
  onSubmit: (item: ShoppingListItemUiDTO) => void;
  onCancel: () => void;
};

export const EditItemModal = ({
  open,
  item,
  onSubmit,
  onCancel,
}: EditItemModalProps) => {
  const { t } = useTranslation(["shoppingList", "common"]);
  const { unitOptions } = useRecipeFormats();
  const [form] = Form.useForm<EditItemFormValues>();

  return (
    <Modal
      title={item && t("edit.title", { name: getItemName(item) })}
      open={open}
      okText={t("common:buttons.save")}
      cancelText={t("common:buttons.cancel")}
      onOk={() => form.submit()}
      onCancel={onCancel}
      destroyOnHidden
    >
      <Form
        form={form}
        layout="vertical"
        preserve={false}
        initialValues={{ amount: item?.amount, unit: item?.unit }}
        onFinish={({ amount, unit }) =>
          item && onSubmit({ ...item, amount: amount ?? undefined, unit })
        }
      >
        <Form.Item name="amount" label={t("add.amount")}>
          <InputNumber min={0} autoFocus style={{ width: "100%" }} />
        </Form.Item>
        <Form.Item name="unit" label={t("add.unit")}>
          <Select allowClear options={unitOptions} />
        </Form.Item>
      </Form>
    </Modal>
  );
};
