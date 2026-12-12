import { Card, Checkbox, type CheckboxProps, Flex, Typography } from "antd";
import type { Dayjs } from "dayjs";
import { useState } from "react";

import { UNIT_LABELS } from "#/common/enumOptions.ts";
import type { RecipeUiDTO } from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

type Props = {
  date: Dayjs;
  recipe: RecipeUiDTO;
};

export default function MealDrawerRecipe({ date, recipe }: Props) {
  // Indices instead of names: a recipe can list the same ingredient twice
  const allIndices = recipe.ingredients.map((_, index) => index);
  const [checkedList, setCheckedList] = useState<number[]>(allIndices);

  const checkAll = checkedList.length === allIndices.length;
  const indeterminate = checkedList.length > 0 && !checkAll;

  const onCheckAllChange: CheckboxProps["onChange"] = (event) =>
    setCheckedList(event.target.checked ? allIndices : []);

  return (
    <Card
      size="small"
      title={
        <Flex
          justify="space-between"
          align="center"
          gap={tokens.gap.small}
          style={{ paddingBlock: tokens.padding.small }}
        >
          <Flex vertical style={{ minWidth: 0 }}>
            <Typography.Text
              type="secondary"
              style={{
                fontSize: tokens.fontSize.small,
                fontWeight: tokens.fontWeight.regular,
              }}
            >
              {date.format("dddd, D. MMMM")}
            </Typography.Text>
            <Typography.Text
              strong
              ellipsis
              style={{ fontSize: tokens.fontSize.large }}
            >
              {recipe.title}
            </Typography.Text>
          </Flex>
          <Checkbox
            indeterminate={indeterminate}
            checked={checkAll}
            onChange={onCheckAllChange}
            aria-label={recipe.title}
          />
        </Flex>
      }
    >
      <Checkbox.Group
        value={checkedList}
        onChange={setCheckedList}
        style={{ width: "100%" }}
      >
        <Flex vertical style={{ width: "100%" }}>
          {recipe.ingredients.map((item, index) => (
            <Checkbox
              key={index}
              value={index}
              // Full-width rows with control height for easy tapping
              style={{
                minHeight: tokens.controlHeight.large,
                alignItems: "center",
              }}
            >
              {item.ingredient.name}
              {item.amount != null && (
                <Typography.Text type="secondary">
                  {` · ${item.amount} ${UNIT_LABELS[item.unit]}`}
                </Typography.Text>
              )}
            </Checkbox>
          ))}
        </Flex>
      </Checkbox.Group>
    </Card>
  );
}
