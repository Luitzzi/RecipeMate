import { Form, Select } from "antd";

import { HEAT_LEVEL_OPTIONS } from "#/common/enumOptions.ts";
import type { StoveStepDTO } from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

export type StoveStepInputsProps = {
  index: number;
  isRequired: boolean;
};

export const StoveStepInputs = ({
  index,
  isRequired,
}: StoveStepInputsProps) => {
  return (
    <>
      <Form.Item
        name={[index, "heatLevel" satisfies keyof StoveStepDTO]}
        rules={[
          {
            required: isRequired,
            message: "Select the heat level",
          },
        ]}
        style={{
          flex: `1 1 ${tokens.width.selectField}px`,
          marginBottom: 0,
        }}
      >
        <Select
          placeholder={"Heat level"}
          options={HEAT_LEVEL_OPTIONS}
          style={{ width: "100%" }}
        />
      </Form.Item>
    </>
  );
};
