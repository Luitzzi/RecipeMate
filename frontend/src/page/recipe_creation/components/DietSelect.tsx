import { Button, Flex } from "antd";

import { DIET_COLORS, DIET_ICONS } from "#/common/dietDisplay.ts";
import { DIET_OPTIONS } from "#/common/enumOptions.ts";
import { Diet } from "#/generated/interface-api.ts";
import { isStricterDiet } from "#/page/recipe_creation/utils/dietUtils.ts";
import { tokens } from "#/theme/tokens.ts";

export type DietSelectProps = {
  // value, onChange and id are injected by the surrounding Form.Item
  id?: string;
  value?: Diet;
  onChange?: (diet: Diet) => void;
  requiredDiet?: Diet;
  onChoose?: (diet: Diet) => void;
};

export const DietSelect = ({
  id,
  value,
  onChange,
  requiredDiet,
  onChoose,
}: DietSelectProps) => {
  return (
    <Flex id={id} role={"group"} gap={tokens.gap.small}>
      {DIET_OPTIONS.map((option) => {
        const Icon = DIET_ICONS[option.value];
        const selected = option.value === value;
        const disabled =
          !!requiredDiet && isStricterDiet(option.value, requiredDiet);
        const dietColor = disabled
          ? tokens.color.text.disabled
          : DIET_COLORS[option.value];
        return (
          <Button
            key={option.value}
            aria-pressed={selected}
            disabled={disabled}
            onClick={() => {
              onChoose?.(option.value);
              onChange?.(option.value);
            }}
            style={{
              flex: 1,
              minWidth: 0,
              height: "auto",
              padding: `${tokens.padding.small}px ${tokens.padding.xsmall}px`,
              color: dietColor,
              // the selection takes the diet color, so it is not mistaken for a diet
              ...(selected && {
                borderColor: dietColor,
                background: tokens.color.background.layout,
              }),
            }}
          >
            <Flex vertical align={"center"} gap={tokens.gap.xsmall}>
              <Icon size={tokens.iconSize.large} />
              <span style={{ fontSize: tokens.fontSize.small }}>
                {option.label}
              </span>
            </Flex>
          </Button>
        );
      })}
    </Flex>
  );
};
