import dayjs, { type Dayjs } from "dayjs";
import { useState } from "react";
import { useLocation } from "react-router";

import { MealPlanner } from "#/page/meal-prepping/components/MealPlanner.tsx";
import {
  startOfWeek,
  toDateKey,
} from "#/page/meal-prepping/utils/mealPlanDates.ts";

export const MealPreppingPage = () => {
  // Set when opened from the week preview (e.g. in the feed) to show that day
  const passedDate = (useLocation().state as { date?: string } | null)?.date;

  const [view, setView] = useState<{ weekStart: Dayjs; date: Dayjs }>(() => {
    const date = (passedDate ? dayjs(passedDate) : dayjs()).startOf("day");
    return { weekStart: startOfWeek(date), date };
  });

  return (
    <MealPlanner
      // Remount per range, so late responses of another week are discarded
      key={toDateKey(view.weekStart)}
      weekStart={view.weekStart}
      initialDate={view.date}
      onLeaveRange={(date) => setView({ weekStart: startOfWeek(date), date })}
    />
  );
};
