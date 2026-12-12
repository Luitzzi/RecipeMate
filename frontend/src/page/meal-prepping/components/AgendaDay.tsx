import { Button, Flex, Typography } from "antd";
import dayjs, { type Dayjs } from "dayjs";
import { Plus } from "lucide-react";
import type { Ref } from "react";
import { useTranslation } from "react-i18next";

import type {
  MealPlanDayUiDTO,
  RecipeUiDTO,
} from "#/generated/interface-api.ts";
import { MealPlanRecipeCard } from "#/page/meal-prepping/MealPlanRecipeCard.tsx";
import { RecipePickerPopover } from "#/page/meal-prepping/RecipePickerPopover.tsx";
import {
  formatWeekRange,
  weekNumber,
} from "#/page/meal-prepping/utils/mealPlanDates.ts";
import { tokens } from "#/theme/tokens.ts";

type AgendaDayProps = {
  ref: Ref<HTMLElement>;
  date: Dayjs;
  day: MealPlanDayUiDTO;
  recipesById: Map<number, RecipeUiDTO>;
  getImageUrl: (imageKey?: string) => string | undefined;
  /** Page inner padding, to let backgrounds and lines run edge to edge. */
  gutter: number;
  /** Height of the sticky page header, the date sticks below it. */
  headerHeight: number;
  onChange: (day: MealPlanDayUiDTO) => void;
  onPickRecipe: (recipe: RecipeUiDTO) => void;
};

/** One day of the agenda: date on the left, planned recipes on the right. */
export const AgendaDay = ({
  ref,
  date,
  day,
  recipesById,
  getImageUrl,
  gutter,
  headerHeight,
  onChange,
  onPickRecipe,
}: AgendaDayProps) => {
  const { t, i18n } = useTranslation("mealPrepping");

  const isToday = date.isSame(dayjs(), "day");
  const isEmpty = day.recipeIds.length === 0;
  const border = tokens.border;

  const addRecipe = (recipe: RecipeUiDTO) => {
    onPickRecipe(recipe);
    onChange({
      ...day,
      recipeIds: [...day.recipeIds, recipe.id as number],
    });
  };

  const removeRecipe = (index: number) =>
    onChange({
      ...day,
      recipeIds: day.recipeIds.filter((_, i) => i !== index),
    });

  return (
    <section ref={ref} aria-label={date.format("dddd, D. MMMM")}>
      {date.isoWeekday() === 1 && (
        <div
          style={{
            padding: `${tokens.padding.small}px ${gutter}px`,
            background: tokens.color.background.subtle,
            borderBottom: border,
            color: tokens.color.text.secondary,
            fontSize: tokens.fontSize.small,
            fontWeight: tokens.fontWeight.strong,
          }}
        >
          {t("weekLabel", {
            week: weekNumber(date),
            range: formatWeekRange(date, i18n.resolvedLanguage, "long"),
          })}
        </div>
      )}

      <Flex
        align="flex-start"
        gap={tokens.gap.medium}
        style={{
          padding: `${tokens.padding.medium}px ${gutter}px`,
          borderBottom: border,
        }}
      >
        <Flex
          vertical
          align="center"
          gap={tokens.gap.xsmall}
          aria-hidden
          style={{
            position: "sticky",
            top: headerHeight + tokens.padding.medium,
            width: tokens.controlHeight.large,
            flexShrink: 0,
          }}
        >
          <span
            style={{
              fontSize: tokens.fontSize.small,
              color: isToday
                ? tokens.color.primary
                : tokens.color.text.secondary,
              fontWeight: isToday
                ? tokens.fontWeight.strong
                : tokens.fontWeight.regular,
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
              background: isToday ? tokens.color.primary : undefined,
              color: isToday
                ? tokens.color.text.onPrimary
                : tokens.color.text.primary,
              fontSize: tokens.fontSize.large,
              fontWeight: tokens.fontWeight.strong,
            }}
          >
            {date.format("D")}
          </Flex>
        </Flex>

        <Flex vertical gap={tokens.gap.small} style={{ flex: 1, minWidth: 0 }}>
          {day.recipeIds.map((recipeId, index) => {
            const recipe = recipesById.get(recipeId);
            return (
              <MealPlanRecipeCard
                // The same recipe can be planned multiple times a day
                key={`${recipeId}-${index}`}
                recipe={recipe}
                imageUrl={getImageUrl(recipe?.imageKeys[0])}
                onRemove={() => removeRecipe(index)}
              />
            );
          })}

          <RecipePickerPopover onPick={addRecipe}>
            {isEmpty ? (
              <Button
                type="dashed"
                size="large"
                block
                icon={<Plus size={tokens.iconSize.medium} />}
                style={{
                  color: tokens.color.text.secondary,
                  fontSize: tokens.fontSize.medium,
                }}
              >
                {/* Shortens instead of overflowing on narrow phones */}
                <Typography.Text ellipsis type="secondary">
                  {t("planRecipe")}
                </Typography.Text>
              </Button>
            ) : (
              <Button
                type="link"
                icon={<Plus size={tokens.iconSize.medium} />}
                style={{ alignSelf: "flex-start", padding: 0 }}
              >
                {t("addMeal")}
              </Button>
            )}
          </RecipePickerPopover>
        </Flex>
      </Flex>
    </section>
  );
};
