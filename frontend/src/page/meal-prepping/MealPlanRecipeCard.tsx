import { Button, Flex, Tooltip, Typography } from "antd";
import { Trash2 } from "lucide-react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";

import { ImageWithFallback } from "#/common/components/ImageWithFallback.tsx";
import { useRecipeFormats } from "#/common/hooks/useRecipeFormats.ts";
import type { RecipeUiDTO } from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

type MealPlanRecipeCardProps = {
  recipe: RecipeUiDTO | undefined;
  imageUrl: string | undefined;
  onRemove: () => void;
};

/** One planned recipe as a compact row: opens the recipe, with a remove action. */
export const MealPlanRecipeCard = ({
  recipe,
  imageUrl,
  onRemove,
}: MealPlanRecipeCardProps) => {
  const { t } = useTranslation("mealPrepping");
  const { formatMinutes } = useRecipeFormats();

  const content = (
    <>
      <div
        style={{
          width: tokens.controlHeight.large,
          height: tokens.controlHeight.large,
          flexShrink: 0,
          overflow: "hidden",
          borderRadius: tokens.radius.medium,
          background: tokens.color.background.subtle,
        }}
      >
        <ImageWithFallback src={imageUrl} alt="" />
      </div>
      <Flex vertical style={{ flex: 1, minWidth: 0 }}>
        <Typography.Text strong ellipsis>
          {recipe?.title ?? "…"}
        </Typography.Text>
        {recipe && (
          <Typography.Text
            type="secondary"
            style={{ fontSize: tokens.fontSize.small }}
          >
            {formatMinutes(recipe.cookTimeInMinutes)}
          </Typography.Text>
        )}
      </Flex>
    </>
  );

  const contentStyle = {
    display: "flex",
    alignItems: "center",
    gap: tokens.gap.small,
    flex: 1,
    minWidth: 0,
    minHeight: tokens.controlHeight.large,
  };

  return (
    <Flex
      align="center"
      gap={tokens.gap.small}
      style={{
        padding: tokens.padding.small,
        border: tokens.border,
        borderRadius: tokens.radius.large,
        background: tokens.color.background.container,
      }}
    >
      {recipe ? (
        <Link to={`/recipe/${recipe.id}`} style={contentStyle}>
          {content}
        </Link>
      ) : (
        <div style={contentStyle}>{content}</div>
      )}
      <Tooltip title={t("removeRecipe")}>
        <Button
          type="text"
          icon={
            <Trash2
              size={tokens.iconSize.medium}
              color={tokens.color.text.tertiary}
            />
          }
          aria-label={t("removeRecipe")}
          onClick={onRemove}
        />
      </Tooltip>
    </Flex>
  );
};
