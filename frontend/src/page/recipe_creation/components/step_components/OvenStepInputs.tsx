import { Form, InputNumber, Select, Switch } from "antd";

import { OVEN_MODE_OPTIONS } from "#/common/enumOptions.ts";
import type { OvenStepDTO } from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

export type OvenStepInputsProps = {
  index: number;
  isRequired: boolean;
};

export const OvenStepInputs = ({ index, isRequired }: OvenStepInputsProps) => {
  return (
    <>
      <Form.Item
        name={[index, "ovenMode" satisfies keyof OvenStepDTO]}
        rules={[
          {
            required: isRequired,
            message: "Select the oven mode",
          },
        ]}
        style={{
          flex: `1 1 ${tokens.width.selectField}px`,
          marginBottom: 0,
        }}
      >
        <Select
          placeholder={"Oven mode"}
          options={OVEN_MODE_OPTIONS}
          style={{ width: "100%" }}
        />
      </Form.Item>

      <Form.Item
        name={[index, "temperatureC" satisfies keyof OvenStepDTO]}
        rules={[
          {
            required: isRequired,
            message: "Input the oven temperature",
          },
        ]}
        style={{
          flex: `1 1 ${tokens.width.selectField}px`,
          marginBottom: 0,
        }}
      >
        <InputNumber
          placeholder={"Temperature"}
          min={0}
          max={300}
          style={{ width: "100%" }}
        />
      </Form.Item>

      <Form.Item
        name={[index, "durationSeconds" satisfies keyof OvenStepDTO]}
        style={{
          flex: `1 1 ${tokens.width.selectField}px`,
          marginBottom: 0,
        }}
      >
        <InputNumber
          placeholder={"Duration"}
          min={0}
          style={{ width: "100%" }}
        />
      </Form.Item>

      <Form.Item
        name={[index, "preheat" satisfies keyof OvenStepDTO]}
        style={{ marginBottom: 0 }}
        label={"Preheat"}
        layout={"horizontal"}
        // keeps the label next to the switch on phones, where antd would stack them
        labelCol={{ flex: "none" }}
        wrapperCol={{ flex: "none" }}
      >
        <Switch style={{ width: tokens.width.numberField / 2 }} />
      </Form.Item>
    </>
  );
};
