import dayjs, { type Dayjs } from "dayjs";
import isoWeek from "dayjs/plugin/isoWeek";

dayjs.extend(isoWeek);

/** Monday of the week, independent of the dayjs locale. */
export const startOfWeek = (date: Dayjs) => date.startOf("isoWeek");

export const weekNumber = (date: Dayjs) => date.isoWeek();

/** Date format of the meal plan API. */
export const toDateKey = (date: Dayjs) => date.format("YYYY-MM-DD");

/** Monday to Sunday of the week, e.g. "7.–13. Dez." */
export const formatWeekRange = (
  date: Dayjs,
  language: string | undefined,
  month: "short" | "long",
) => {
  const monday = startOfWeek(date);
  return new Intl.DateTimeFormat(language, {
    day: "numeric",
    month,
  }).formatRange(monday.toDate(), monday.add(6, "day").toDate());
};
