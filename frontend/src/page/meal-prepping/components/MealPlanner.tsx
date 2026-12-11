import { Button, Flex, Grid, Space, Spin, Tooltip, Typography } from "antd";
import dayjs, { type Dayjs } from "dayjs";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { useLayoutEffect, useMemo, useState } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { useFetch } from "#/common/hooks/useFetch.ts";
import { useImageUrls } from "#/common/hooks/useImageUrls.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type {
  MealPlanDayUiDTO,
  RecipeUiDTO,
} from "#/generated/interface-api.ts";
import { AgendaDay } from "#/page/meal-prepping/components/AgendaDay.tsx";
import { WeekSummaryBar } from "#/page/meal-prepping/components/WeekSummaryBar.tsx";
import { useActiveDay } from "#/page/meal-prepping/hooks/useActiveDay.ts";
import MealDrawer, {
  type PlannedRecipe,
} from "#/page/meal-prepping/MealDrawer.tsx";
import {
  formatWeekRange,
  startOfWeek,
  toDateKey,
  weekNumber,
} from "#/page/meal-prepping/utils/mealPlanDates.ts";
import { WeekStrip } from "#/page/meal-prepping/WeekStrip.tsx";
import { tokens } from "#/theme/tokens.ts";

const DAYS_SHOWN = 14;

/** Space below the last day, so it can be scrolled up to the header as well. */
const END_SPACE = "60vh";

type MealPlannerProps = {
  /** First day shown, a Monday. Remount the component to change it. */
  weekStart: Dayjs;
  /** Day scrolled to first. */
  initialDate: Dayjs;
  recipes: RecipeUiDTO[];
  /** Called for dates outside of the shown weeks. */
  onLeaveRange: (date: Dayjs) => void;
};

/** Agenda of two weeks with the week strip on top and the week summary below. */
export const MealPlanner = ({
  weekStart,
  initialDate,
  recipes,
  onLeaveRange,
}: MealPlannerProps) => {
  const { t, i18n } = useTranslation("mealPrepping");
  const { mealPrepping } = useApi();
  const notification = useNotification();
  const getImageUrl = useImageUrls();
  const screens = Grid.useBreakpoint();
  const mobile = !screens.md;
  const gutter = mobile
    ? tokens.layout.gutter.mobile
    : tokens.layout.gutter.desktop;

  const [shoppingOpen, setShoppingOpen] = useState(false);

  const dates = useMemo(
    () => Array.from({ length: DAYS_SHOWN }, (_, i) => weekStart.add(i, "day")),
    [weekStart],
  );
  const indexOf = (date: Dayjs) =>
    dates.findIndex((shown) => shown.isSame(date, "day"));

  const initialIndex = Math.max(0, indexOf(initialDate));
  const { headerRef, dayRef, headerHeight, activeIndex, scrollToDay } =
    useActiveDay(initialIndex);

  const activeDate = dates[activeIndex];
  const activeMonday = startOfWeek(activeDate);
  const weekDates = dates.filter((date) =>
    startOfWeek(date).isSame(activeMonday, "day"),
  );

  // --- Plan ---
  const [fetchedDays, , loadError] = useFetch(
    () =>
      mealPrepping.getRange({
        from: toDateKey(dates[0]),
        to: toDateKey(dates[DAYS_SHOWN - 1]),
      }),
    [dates],
  );
  const [editedDays, setEditedDays] = useState<Map<string, MealPlanDayUiDTO>>(
    new Map(),
  );
  const [saveDay] = useMutation(mealPrepping.save.bind(mealPrepping));

  // Saving replaces a whole day, so days must not be editable before they are loaded
  const loaded = fetchedDays !== undefined;

  const recipesById = useMemo(
    () =>
      new Map<number, RecipeUiDTO>(
        recipes.map((recipe) => [recipe.id as number, recipe]),
      ),
    [recipes],
  );

  const daysByDate = useMemo(() => {
    const days = new Map(fetchedDays?.map((day) => [day.date, day]));
    editedDays.forEach((day, date) => days.set(date, day));
    return days;
  }, [fetchedDays, editedDays]);

  const getDay = (date: Dayjs): MealPlanDayUiDTO => {
    const key = toDateKey(date);
    return daysByDate.get(key) ?? { date: key, recipeIds: [] };
  };

  const setEditedDay = (day: MealPlanDayUiDTO) =>
    setEditedDays((prev) => new Map(prev).set(day.date, day));

  const changeDay = async (
    previous: MealPlanDayUiDTO,
    next: MealPlanDayUiDTO,
  ) => {
    setEditedDay(next);
    try {
      await saveDay(next.date, next);
    } catch {
      setEditedDay(previous);
      notification.error({ title: t("saveFailed") });
    }
  };

  // --- Navigation ---
  useLayoutEffect(() => {
    if (loaded) scrollToDay(initialIndex, "auto");
  }, [loaded, initialIndex, scrollToDay]);

  // The window keeps its scroll position across routes
  useLayoutEffect(() => () => window.scrollTo(0, 0), []);

  const goTo = (date: Dayjs) => {
    const index = indexOf(date);
    if (index === -1) onLeaveRange(date);
    else scrollToDay(index);
  };

  // --- Summary of the active week ---
  const weekRecipeIds = weekDates.flatMap((date) => getDay(date).recipeIds);
  const weekIngredients = new Set(
    weekRecipeIds
      .flatMap((id) => recipesById.get(id)?.ingredients ?? [])
      .map(({ ingredient }) => ingredient.id ?? ingredient.name),
  );
  const shoppingEntries: PlannedRecipe[] = weekDates.flatMap((date) =>
    getDay(date)
      .recipeIds.map((id) => recipesById.get(id))
      .filter((recipe) => recipe !== undefined)
      .map((recipe) => ({ date, recipe })),
  );

  const renderAgenda = () => {
    if (loadError)
      return (
        <Typography.Text
          type="danger"
          style={{ display: "block", padding: gutter }}
        >
          {t("loadFailed")}
        </Typography.Text>
      );

    if (!loaded)
      return (
        <Flex align="center" justify="center" style={{ minHeight: END_SPACE }}>
          <Spin />
        </Flex>
      );

    return (
      <>
        {dates.map((date, index) => {
          const day = getDay(date);
          return (
            <AgendaDay
              key={day.date}
              ref={dayRef(index)}
              date={date}
              day={day}
              recipes={recipes}
              recipesById={recipesById}
              getImageUrl={getImageUrl}
              gutter={gutter}
              headerHeight={headerHeight}
              onChange={(next) => changeDay(day, next)}
            />
          );
        })}
        <Flex
          justify="center"
          style={{ minHeight: END_SPACE, paddingTop: tokens.padding.large }}
        >
          <Typography.Text type="secondary">{t("endOfPlan")}</Typography.Text>
        </Flex>
      </>
    );
  };

  return (
    // Negative margins let the header, lines and bar run edge to edge
    <div
      style={{
        marginInline: -gutter,
        marginTop: -gutter,
        marginBottom: mobile ? -gutter : 0,
      }}
    >
      <Flex
        ref={headerRef}
        vertical
        gap={tokens.gap.small}
        style={{
          position: "sticky",
          top: 0,
          zIndex: 2,
          padding: `${tokens.padding.medium}px ${gutter}px ${tokens.padding.small}px`,
          background: tokens.color.background.container,
          borderBottom: tokens.border,
        }}
      >
        <Flex justify="space-between" align="center" gap={tokens.gap.small}>
          <Flex vertical style={{ minWidth: 0 }}>
            <Typography.Title level={4} style={{ margin: 0 }}>
              {t("title")}
            </Typography.Title>
            <Typography.Text
              type="secondary"
              style={{ fontSize: tokens.fontSize.small }}
            >
              {t("weekLabel", {
                week: weekNumber(activeDate),
                range: formatWeekRange(
                  activeDate,
                  i18n.resolvedLanguage,
                  "short",
                ),
              })}
            </Typography.Text>
          </Flex>

          <Space.Compact>
            <Tooltip title={t("previousWeek")}>
              <Button
                icon={<ChevronLeft size={tokens.iconSize.medium} />}
                aria-label={t("previousWeek")}
                onClick={() => goTo(activeMonday.subtract(7, "day"))}
              />
            </Tooltip>
            <Button onClick={() => goTo(dayjs())}>{t("today")}</Button>
            <Tooltip title={t("nextWeek")}>
              <Button
                icon={<ChevronRight size={tokens.iconSize.medium} />}
                aria-label={t("nextWeek")}
                onClick={() => goTo(activeMonday.add(7, "day"))}
              />
            </Tooltip>
          </Space.Compact>
        </Flex>

        <WeekStrip
          days={weekDates}
          selected={activeDate}
          isPlanned={(date) => getDay(date).recipeIds.length > 0}
          onSelect={goTo}
        />
      </Flex>

      {renderAgenda()}

      {loaded && (
        <div
          style={{
            position: "sticky",
            // Above the sticky tab bar and its top border
            bottom: mobile
              ? tokens.layout.mobileTabBarHeight + tokens.borderWidth
              : 0,
            zIndex: 1,
            padding: `${tokens.padding.small}px ${gutter}px`,
            background: tokens.color.background.container,
            borderTop: tokens.border,
          }}
        >
          <WeekSummaryBar
            week={weekNumber(activeDate)}
            recipeCount={weekRecipeIds.length}
            ingredientCount={weekIngredients.size}
            onShop={() => setShoppingOpen(true)}
          />
        </div>
      )}

      <MealDrawer
        open={shoppingOpen}
        onClose={() => setShoppingOpen(false)}
        entries={shoppingEntries}
      />
    </div>
  );
};
