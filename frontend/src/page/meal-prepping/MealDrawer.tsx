import { Button, Drawer, Empty, Flex, Grid } from "antd";
import type { Dayjs } from "dayjs";
import { useTranslation } from "react-i18next";

import type { RecipeUiDTO } from "#/generated/interface-api.ts";
import MealDrawerRecipe from "#/page/meal-prepping/MealDrawerRecipe.tsx";
import { tokens } from "#/theme/tokens.ts";

export type PlannedRecipe = {
  date: Dayjs;
  recipe: RecipeUiDTO;
};

type Props = {
  open: boolean;
  onClose: () => void;
  /** All recipes planned in the visible week, ordered by day. */
  entries: PlannedRecipe[];
};

export default function MealDrawer({ open, onClose, entries }: Props) {
  const { t } = useTranslation("mealPrepping");
  const screens = Grid.useBreakpoint();

  // Bottom sheet on phones, side panel on larger screens.
  const mobile = !screens.md;

  return (
    <Drawer
      title={t("shoppingList")}
      placement={mobile ? "bottom" : "right"}
      size={mobile ? "85%" : "default"}
      closable={{ placement: "end" }}
      onClose={onClose}
      open={open}
      styles={{
        body: {
          padding: mobile ? tokens.layout.gutter.mobile : tokens.padding.large,
        },
      }}
      // Thumb-reachable close action on phones
      footer={
        mobile && (
          <Button type="primary" size="large" block onClick={onClose}>
            {t("done")}
          </Button>
        )
      }
    >
      {entries.length === 0 ? (
        <Empty description={t("noRecipesPlannedWeek")} />
      ) : (
        <Flex vertical gap={tokens.gap.medium}>
          {entries.map(({ date, recipe }, index) => (
            // The same recipe can be planned multiple times a week
            <MealDrawerRecipe
              key={`${date.format("YYYY-MM-DD")}-${recipe.id}-${index}`}
              date={date}
              recipe={recipe}
            />
          ))}
        </Flex>
      )}
    </Drawer>
  );
}
