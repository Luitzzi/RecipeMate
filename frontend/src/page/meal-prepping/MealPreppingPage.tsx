import {
  LeftOutlined,
  RightOutlined,
  ShoppingCartOutlined,
} from "@ant-design/icons";
import {
  Button,
  Col,
  type DatePickerProps,
  Flex,
  FloatButton,
  Grid,
  Row,
  Space,
  Spin,
  Tooltip,
  Typography,
} from "antd";
import { DatePicker } from "antd";
import dayjs, { type Dayjs } from "dayjs";
import { useMemo, useState } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import { useFetch } from "#/common/hooks/useFetch.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import {
  Language,
  type MealPlanDayUiDTO,
  type RecipeUiDTO,
} from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

import MealDrawer, { type PlannedRecipe } from "./MealDrawer.tsx";
import { MealPlanDayCard } from "./MealPlanDayCard.tsx";

/** Size of the floating shopping button on phones. */
const FLOAT_BUTTON_SIZE = 56;


const DATE_FORMAT = "YYYY-MM-DD";
const WEEK_FORMAT = "DD.MMM";

const startOfWeek = (date: Dayjs) =>
  date.startOf("day").subtract((date.day() + 6) % 7, "day");

const emptyDay = (date: string): MealPlanDayUiDTO => ({
  date,
  recipeIds: [],
});

export const MealPreppingPage = () => {
  const { t, i18n } = useTranslation("mealPrepping");
  const { recipe, mealPrepping } = useApi();
  const notification = useNotification();
  const language = i18n.resolvedLanguage === "de" ? Language.DE : Language.EN;
  const screens = Grid.useBreakpoint();
  const mobile = !screens.md;
  const [shoppingOpen, setShoppingOpen] = useState(false);

  const [weekStart, setWeekStart] = useState(() => startOfWeek(dayjs()));
  const weekDays = useMemo(
    () => Array.from({ length: 7 }, (_, i) => weekStart.add(i, "day")),
    [weekStart],
  );

  const [recipes] = useFetch(() => recipe.getAll({}), [language]);
  const [fetchedDays, loadingDays, loadError] = useFetch(
    () =>
      mealPrepping.getRange({
        from: weekDays[0].format(DATE_FORMAT),
        to: weekDays[6].format(DATE_FORMAT),
      }),
    [weekDays],
  );

  const [editedDays, setEditedDays] = useState<Map<string, MealPlanDayUiDTO>>(
    new Map(),
  );
  const [saveDay] = useMutation(mealPrepping.save.bind(mealPrepping));

  const recipesById = useMemo(
    () =>
      new Map<number, RecipeUiDTO>(
        (recipes ?? []).map((recipe) => [recipe.id as number, recipe]),
      ),
    [recipes],
  );

  const daysByDate = useMemo(() => {
    const days = new Map(fetchedDays?.map((day) => [day.date, day]));
    editedDays.forEach((day, date) => days.set(date, day));
    return days;
  }, [fetchedDays, editedDays]);

  const getDay = (date: string) => daysByDate.get(date) ?? emptyDay(date);

  const setEditedDay = (day: MealPlanDayUiDTO) =>
    setEditedDays((prev) => new Map(prev).set(day.date, day));

  const changeDay = async (day: MealPlanDayUiDTO) => {
    const previous = getDay(day.date);
    setEditedDay(day);
    const saved = await saveDay(day.date, day);
    if (saved) {
      setEditedDay(saved);
    } else {
      setEditedDay(previous);
      notification.error({ title: t("saveFailed") });
    }
  };

  // Everything planned in the visible week, in day order
  const shoppingEntries: PlannedRecipe[] = weekDays.flatMap((date) =>
    getDay(date.format(DATE_FORMAT))
      .recipeIds.map((recipeId) => recipesById.get(recipeId))
      .filter((recipe) => recipe !== undefined)
      .map((recipe) => ({ date, recipe })),
  );

  const customWeekStartEndFormat: DatePickerProps["format"] = (value) =>
    `${dayjs(value).startOf("week").format(WEEK_FORMAT)} - ${dayjs(value)
      .endOf("week")
      .format(WEEK_FORMAT)}`;

  return (
    <Flex
      vertical
      gap={tokens.gap.medium}
      // Keep the last day card scrollable past the floating button
      style={{
        paddingBottom: mobile
          ? FLOAT_BUTTON_SIZE + tokens.layout.gutter.mobile
          : undefined,
      }}
    >
      <SectionHeader title={t("title")} />
      <Flex justify="space-between" align="center" wrap gap={tokens.gap.small}>
        <Space.Compact>
          <Tooltip title={t("previousWeek")}>
            <Button
              icon={<LeftOutlined />}
              onClick={() => setWeekStart(weekStart.subtract(7, "day"))}
            />
          </Tooltip>
          <Button onClick={() => setWeekStart(startOfWeek(dayjs()))}>
            {t("today")}
          </Button>
          <Tooltip title={t("nextWeek")}>
            <Button
              icon={<RightOutlined />}
              onClick={() => setWeekStart(weekStart.add(7, "day"))}
            />
          </Tooltip>
        </Space.Compact>

        <Flex align="center" wrap gap={tokens.gap.small}>
          <DatePicker
            defaultValue={dayjs(weekDays[0])}
            picker="week"
            format={customWeekStartEndFormat}
            onPickerValueChange={(date) => setWeekStart(date)}
          />
          {!mobile && (
            <Button
              type="primary"
              icon={<ShoppingCartOutlined />}
              onClick={() => setShoppingOpen(true)}
            >
              {t("shopWeek")}
            </Button>
          )}
        </Flex>
      </Flex>
      {loadError ? (
        <Typography.Text type="danger">{t("loadFailed")}</Typography.Text>
      ) : (
        <Spin spinning={loadingDays}>
          <Row gutter={[tokens.gap.medium, tokens.gap.medium]}>
            {weekDays.map((date) => {
              const key = date.format(DATE_FORMAT);
              return (
                <Col key={key} xs={24} md={12} xl={8}>
                  <MealPlanDayCard
                    date={date}
                    day={getDay(key)}
                    recipes={recipes ?? []}
                    recipesById={recipesById}
                    onChange={changeDay}
                  />
                </Col>
              );
            })}
          </Row>
        </Spin>
      )}

      {mobile && (
        <FloatButton
          type="primary"
          shape="circle"
          icon={<ShoppingCartOutlined />}
          tooltip={t("shopWeek")}
          aria-label={t("shopWeek")}
          badge={{ count: shoppingEntries.length }}
          onClick={() => setShoppingOpen(true)}
          // Centered above the sticky tab bar
          style={{
            insetInlineStart: "50%",
            insetInlineEnd: "auto",
            transform: "translateX(-50%)",
            insetBlockEnd:
              tokens.layout.mobileTabBarHeight + tokens.layout.gutter.mobile,
            width: FLOAT_BUTTON_SIZE,
            height: FLOAT_BUTTON_SIZE,
          }}
        />
      )}

      <MealDrawer
        open={shoppingOpen}
        onClose={() => setShoppingOpen(false)}
        entries={shoppingEntries}
      />
    </Flex>
  );
};
