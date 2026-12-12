import { Flex } from "antd";
import dayjs, { type Dayjs } from "dayjs";

import { tokens } from "#/theme/tokens.ts";

type WeekStripProps = {
  days: Dayjs[];
  selected: Dayjs;
  isPlanned: (date: Dayjs) => boolean;
  onSelect: (date: Dayjs) => void;
};

/**
 * One button per weekday; today is outlined, the selected day is filled.
 * A dot marks days with planned recipes.
 */
export const WeekStrip = ({
  days,
  selected,
  isPlanned,
  onSelect,
}: WeekStripProps) => (
  <Flex gap={tokens.gap.xsmall}>
    {days.map((date) => {
      const isToday = date.isSame(dayjs(), "day");
      const isSelected = date.isSame(selected, "day");

      const numberColor = isSelected
        ? tokens.color.text.onPrimary
        : isToday
          ? tokens.color.primary
          : tokens.color.text.primary;

      return (
        <button
          key={date.format("YYYY-MM-DD")}
          type="button"
          onClick={() => onSelect(date)}
          aria-label={date.format("dddd, D. MMMM")}
          aria-current={isSelected ? "date" : undefined}
          style={{
            flex: 1,
            minWidth: 0,
            padding: 0,
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            gap: tokens.gap.xsmall,
            border: "none",
            borderRadius: tokens.radius.large,
            background: "transparent",
            fontFamily: tokens.fontFamily,
            cursor: "pointer",
          }}
        >
          <span
            style={{
              fontSize: tokens.fontSize.small,
              color: tokens.color.text.secondary,
            }}
          >
            {date.format("dd")}
          </span>
          <Flex
            align="center"
            justify="center"
            style={{
              width: tokens.controlHeight.medium,
              height: tokens.controlHeight.medium,
              borderRadius: "50%",
              border: `${tokens.borderWidth}px solid ${
                isSelected || isToday ? tokens.color.primary : "transparent"
              }`,
              background: isSelected ? tokens.color.primary : "transparent",
              color: numberColor,
              fontSize: tokens.fontSize.large,
              fontWeight: tokens.fontWeight.strong,
            }}
          >
            {date.format("D")}
          </Flex>
          <span
            style={{
              width: tokens.gap.xsmall,
              height: tokens.gap.xsmall,
              borderRadius: "50%",
              background: isPlanned(date)
                ? tokens.color.primary
                : "transparent",
            }}
          />
        </button>
      );
    })}
  </Flex>
);
