import { Button, Flex, Spin, Typography } from "antd";
import dayjs from "dayjs";
import { ChevronRight, Plus } from "lucide-react";
import { useTranslation } from "react-i18next";
import { useNavigate } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import { useFetch } from "#/common/hooks/useFetch.ts";
import { useRecipeFormats } from "#/common/hooks/useRecipeFormats.ts";
import type { MealPlanDayPreviewUiDTO } from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

const DATE_FORMAT = "YYYY-MM-DD";

/** Number of days shown, starting today. */
const PREVIEW_DAYS = 5;

/** Below this width the row scrolls instead of squeezing the cards. No token: only used here. */
const DAY_CARD_MIN_WIDTH = 152;

/**
 * Read-only preview of the meal plan for the next days, e.g. for the feed.
 * Clicking a day opens the meal prep page on that day.
 */
export const WeekPreview = () => {
  const { t } = useTranslation("mealPrepping");
  const { mealPrepping } = useApi();
  const navigate = useNavigate();

  const [days, loading, error] = useFetch(
    () =>
      mealPrepping.getPreview({
        from: dayjs().format(DATE_FORMAT),
        days: PREVIEW_DAYS,
      }),
    [],
  );

  const openPlanner = (date?: string) =>
    navigate("/meal-prepping", date ? { state: { date } } : undefined);

  const renderDays = () => {
    if (error) {
      return <Typography.Text type="danger">{t("loadFailed")}</Typography.Text>;
    }

    if (loading || !days) {
      return (
        <Flex justify="center">
          <Spin />
        </Flex>
      );
    }

    return (
      <Flex gap={tokens.gap.medium} style={{ overflowX: "auto" }}>
        {days.map((day) => (
          <DayCard
            key={day.date}
            day={day}
            onClick={() => openPlanner(day.date)}
          />
        ))}
      </Flex>
    );
  };

  return (
    <div>
      <SectionHeader
        title={t("preview.title")}
        description={t("preview.description")}
        extra={
          <Button
            type="link"
            icon={<ChevronRight size={tokens.iconSize.medium} />}
            iconPlacement="end"
            onClick={() => openPlanner()}
          >
            {t("preview.openPlanner")}
          </Button>
        }
      />
      {renderDays()}
    </div>
  );
};

type DayCardProps = {
  day: MealPlanDayPreviewUiDTO;
  onClick: () => void;
};

/** One day of the preview. Today is outlined in primary, an unplanned day is dashed. */
const DayCard = ({ day, onClick }: DayCardProps) => {
  const { t } = useTranslation("mealPrepping");
  const { formatMinutes } = useRecipeFormats();

  const date = dayjs(day.date);
  const isToday = date.isSame(dayjs(), "day");
  const [firstRecipe, ...moreRecipes] = day.recipes;
  const planned = firstRecipe !== undefined;

  const borderColor = isToday
    ? tokens.color.primary
    : planned
      ? tokens.color.border.subtle
      : tokens.color.border.default;

  return (
    <button
      type="button"
      onClick={onClick}
      aria-label={date.format("dddd, D. MMMM")}
      style={{
        flex: 1,
        minWidth: DAY_CARD_MIN_WIDTH,
        display: "flex",
        flexDirection: "column",
        alignItems: "flex-start",
        gap: tokens.gap.xsmall,
        padding: tokens.padding.medium,
        border: `${tokens.borderWidth}px ${planned ? "solid" : "dashed"} ${borderColor}`,
        borderRadius: tokens.radius.large,
        background: planned
          ? tokens.color.background.container
          : tokens.color.background.subtle,
        fontFamily: tokens.fontFamily,
        textAlign: "start",
        cursor: "pointer",
      }}
    >
      <Typography.Text
        style={{
          fontSize: tokens.fontSize.small,
          color: isToday ? tokens.color.primary : tokens.color.text.tertiary,
        }}
      >
        {isToday
          ? t("preview.today", { day: date.format("dd") })
          : date.format("dddd")}
      </Typography.Text>

      {planned ? (
        <>
          <Typography.Text
            strong
            ellipsis={{ tooltip: firstRecipe.title }}
            style={{ width: "100%" }}
          >
            {firstRecipe.title}
          </Typography.Text>
          <Typography.Text
            type="secondary"
            style={{ fontSize: tokens.fontSize.small }}
          >
            {moreRecipes.length > 0
              ? t("preview.moreRecipes", { count: moreRecipes.length })
              : formatMinutes(firstRecipe.cookTimeInMinutes)}
          </Typography.Text>
        </>
      ) : (
        <>
          <Typography.Text type="secondary">
            {t("preview.nothingPlanned")}
          </Typography.Text>
          <Flex
            align="center"
            gap={tokens.gap.xsmall}
            style={{
              color: tokens.color.primary,
              fontSize: tokens.fontSize.small,
            }}
          >
            <Plus size={tokens.iconSize.medium} />
            {t("preview.planRecipe")}
          </Flex>
        </>
      )}
    </button>
  );
};
