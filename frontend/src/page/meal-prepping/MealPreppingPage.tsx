import dayjs, { type Dayjs } from "dayjs";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useLocation } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { useFetch } from "#/common/hooks/useFetch.ts";
import { MealPlanner } from "#/page/meal-prepping/components/MealPlanner.tsx";
import {
  startOfWeek,
  toDateKey,
} from "#/page/meal-prepping/utils/mealPlanDates.ts";

export const MealPreppingPage = () => {
  const { i18n } = useTranslation();
  const { recipe } = useApi();

  // Set when opened from the week preview (e.g. in the feed) to show that day
  const passedDate = (useLocation().state as { date?: string } | null)?.date;

  const [view, setView] = useState<{ weekStart: Dayjs; date: Dayjs }>(() => {
    const date = (passedDate ? dayjs(passedDate) : dayjs()).startOf("day");
    return { weekStart: startOfWeek(date), date };
  });

  const [recipes] = useFetch(() => recipe.getAll(), [i18n.resolvedLanguage]);

  return (
    <MealPlanner
      // Remount per range, so late responses of another week are discarded
      key={toDateKey(view.weekStart)}
      weekStart={view.weekStart}
      initialDate={view.date}
      recipes={recipes ?? []}
      onLeaveRange={(date) => setView({ weekStart: startOfWeek(date), date })}
    />
  );
};
