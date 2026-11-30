import { Flex } from "antd";
import dayjs, { type Dayjs } from "dayjs";

import { tokens } from "#/theme/tokens.ts";

type WeekStripProps = {
  days: Dayjs[];
  selected: Dayjs;
  onSelect: (date: Dayjs) => void;
};

/** One tile per weekday; today is outlined, the selected day is filled. */
export const WeekStrip = ({ days, selected, onSelect }: WeekStripProps) => (
  <Flex gap={tokens.gap.small} wrap={false}>
    {days.map((date) => {
      const isToday = date.isSame(dayjs(), "day");
      const isSelected = date.isSame(selected, "day");

      const color = isSelected
        ? tokens.color.text.onPrimary
        : isToday
          ? tokens.color.primary
          : tokens.color.text.primary;

      return (
        <button
          key={date.valueOf()}
          type="button"
          aria-pressed={isSelected}
          aria-label={date.format("dddd, D. MMMM")}
          onClick={() => onSelect(date)}
          style={{
            flex: 1,
            minWidth: 0,
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            gap: tokens.gap.small,
            paddingBlock: tokens.padding.medium,
            borderRadius: tokens.radius.medium,
            border: `${tokens.borderWidth}px solid ${
              isSelected || isToday
                ? tokens.color.primary
                : tokens.color.border.default
            }`,
            background: isSelected
              ? tokens.color.primary
              : tokens.color.background.container,
            color,
            fontFamily: tokens.fontFamily,
            cursor: "pointer",
          }}
        >
          <span
            style={{
              fontSize: tokens.fontSize.large,
              fontWeight: tokens.fontWeight.strong,
            }}
          >
            {date.format("D")}
          </span>
          <span style={{ fontSize: tokens.fontSize.small }}>
            {date.format("dd")}
          </span>
        </button>
      );
    })}
  </Flex>
);
