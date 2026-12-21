import { Button, Flex, Grid, Spin, Typography } from "antd";
import dayjs from "dayjs";
import { ChevronRight, Plus } from "lucide-react";
import { useTranslation } from "react-i18next";
import { useNavigate } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { useFetch } from "#/common/hooks/useFetch.ts";
import { useRecipeFormats } from "#/common/hooks/useRecipeFormats.ts";
import type { MealPlanDayPreviewUiDTO } from "#/generated/interface-api.ts";
import {
  startOfWeek,
  toDateKey,
} from "#/page/meal-prepping/utils/mealPlanDates.ts";
import { useRecipeFormats } from "#/page/recipe/recipeLabels.ts";
import { tokens } from "#/theme/tokens.ts";

/** Monday to Sunday. */
const DAYS_PER_WEEK = 7;

/** On mobile the row scrolls below this card width instead of squeezing the cards. No token: only used here. */
const DAY_CARD_MIN_WIDTH = 152;

/**
 * Read-only preview of the meal plan of the current week (Monday to Sunday), e.g. for the feed.
 * Past days are greyed out. Clicking a day opens the meal prep page on that day.
 */
export const WeekPreview = () => {
  const { t } = useTranslation("mealPrepping");
  const api = useApi();
  const navigate = useNavigate();
  // Desktop shows the whole week in equal columns, mobile scrolls horizontally
  const wide = !!Grid.useBreakpoint().md;

  const [days, loading, error] = useFetch(
    () =>
      api.mealPrep.getPreview({
        from: toDateKey(startOfWeek(dayjs())),
        days: DAYS_PER_WEEK,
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

    const cards = days.map((day) => (
      <DayCard
        key={day.date}
        day={day}
        minWidth={wide ? 0 : DAY_CARD_MIN_WIDTH}
        onClick={() => openPlanner(day.date)}
      />
    ));

    if (wide) {
      return (
        <div
          style={{
            display: "grid",
            gridTemplateColumns: `repeat(${DAYS_PER_WEEK}, minmax(0, 1fr))`,
            gap: tokens.gap.medium,
          }}
        >
          {cards}
        </div>
      );
    }

    return (
      <Flex gap={tokens.gap.medium} style={{ overflowX: "auto" }}>
        {cards}
      </Flex>
    );
  };

  return (
    <div>
      {/* Same header as the feed rows (FeedRow) */}
      <Flex gap={tokens.gap.medium} justify="space-between" align="center">
        <h3>{t("preview.title")}</h3>

        <Button
          type="link"
          icon={<ChevronRight size={tokens.iconSize.medium} />}
          iconPlacement="end"
          onClick={() => openPlanner()}
          styles={{ root: { paddingRight: 0 } }}
        >
          {t("preview.openPlanner")}
        </Button>
      </Flex>
      {renderDays()}
    </div>
  );
};

type DayCardProps = {
  day: MealPlanDayPreviewUiDTO;
  /** 0 to fill a grid column, otherwise the width below which the row scrolls */
  minWidth: number;
  onClick: () => void;
};

/**
 * One day of the preview. Today is outlined in primary, an unplanned day is dashed.
 * A past day is greyed out and does not invite to plan a recipe.
 */
const DayCard = ({ day, minWidth, onClick }: DayCardProps) => {
  const { t } = useTranslation("mealPrepping");
  const { formatMinutes } = useRecipeFormats();

  const date = dayjs(day.date);
  const isToday = date.isSame(dayjs(), "day");
  const isPast = date.isBefore(dayjs(), "day");
  const [firstRecipe, ...moreRecipes] = day.recipes;
  const planned = firstRecipe !== undefined;

  const borderColor = isToday
    ? tokens.color.primary
    : planned || isPast
      ? tokens.color.border.subtle
      : tokens.color.border.default;

  // Past days use the disabled text color throughout, but stay clickable
  const textColor = (color: string) =>
    isPast ? tokens.color.text.disabled : color;

  return (
    <button
      type="button"
      onClick={onClick}
      aria-label={date.format("dddd, D. MMMM")}
      style={{
        flex: 1,
        minWidth,
        display: "flex",
        flexDirection: "column",
        alignItems: "flex-start",
        gap: tokens.gap.xsmall,
        padding: tokens.padding.medium,
        border: `${tokens.borderWidth}px ${planned ? "solid" : "dashed"} ${borderColor}`,
        borderRadius: tokens.radius.large,
        background:
          planned && !isPast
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
          color: isToday
            ? tokens.color.primary
            : textColor(tokens.color.text.tertiary),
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
            style={{
              width: "100%",
              color: textColor(tokens.color.text.primary),
            }}
          >
            {firstRecipe.title}
          </Typography.Text>
          <Typography.Text
            style={{
              fontSize: tokens.fontSize.small,
              color: textColor(tokens.color.text.secondary),
            }}
          >
            {moreRecipes.length > 0
              ? t("preview.moreRecipes", { count: moreRecipes.length })
              : formatMinutes(firstRecipe.cookTimeInMinutes)}
          </Typography.Text>
        </>
      ) : (
        <>
          <Typography.Text
            style={{ color: textColor(tokens.color.text.secondary) }}
          >
            {t("preview.nothingPlanned")}
          </Typography.Text>
          {!isPast && (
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
          )}
        </>
      )}
    </button>
  );
};
