import type { Dayjs } from "dayjs";
import { useMemo, useRef, useState } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { useFetch } from "#/common/hooks/useFetch.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type { MealPlanDayUiDTO } from "#/generated/interface-api.ts";
import { toDateKey } from "#/page/meal-prepping/utils/mealPlanDates.ts";
import {
  saveLatest,
  type SaveQueue,
} from "#/page/meal-prepping/utils/saveQueue.ts";

/**
 * Running saves. Outlives the component, so a plan opened again (e.g. after changing the week) is
 * loaded only after the edits made before are stored.
 */
const runningSaves = new Set<Promise<void>>();

/** Meal plan of the given days. Edits are shown immediately and saved in order per day. */
export const useMealPlanDays = (dates: Dayjs[]) => {
  const { t } = useTranslation("mealPrepping");
  const { mealPrepping } = useApi();
  const notification = useNotification();

  const [fetchedDays, , loadError] = useFetch(async () => {
    await Promise.all(runningSaves);
    return mealPrepping.getRange({
      from: toDateKey(dates[0]),
      to: toDateKey(dates[dates.length - 1]),
    });
  }, [dates]);
  const [editedDays, setEditedDays] = useState<Map<string, MealPlanDayUiDTO>>(
    new Map(),
  );
  const [saveDay] = useMutation(mealPrepping.save.bind(mealPrepping));
  const queues = useRef(new Map<string, SaveQueue<MealPlanDayUiDTO>>());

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

  const runSaves = async (queue: SaveQueue<MealPlanDayUiDTO>) => {
    const saved = await saveLatest(queue, (day) => saveDay(day.date, day));
    if (saved) return;
    setEditedDay(queue.confirmed);
    notification.error({ title: t("saveFailed") });
  };

  /** @param previous Day before the edit, the stored one if it was not edited yet */
  const changeDay = (previous: MealPlanDayUiDTO, next: MealPlanDayUiDTO) => {
    setEditedDay(next);

    const queue = queues.current.get(next.date) ?? {
      confirmed: previous,
      latest: next,
      saving: false,
    };
    queues.current.set(next.date, queue);
    queue.latest = next;
    if (queue.saving) return;

    const saves = runSaves(queue);
    runningSaves.add(saves);
    void saves.finally(() => runningSaves.delete(saves));
  };

  return {
    // Saving replaces a whole day, so days must not be editable before they are loaded
    loaded: fetchedDays !== undefined,
    loadError,
    getDay,
    changeDay,
  };
};
