import { Card, Flex, Tag, Tooltip, Typography } from "antd";
import { ChefHat, Clock, Flame, type LucideIcon, Star } from "lucide-react";
import { useTranslation } from "react-i18next";

import {
  type CardAction,
  CardActionButton,
} from "#/common/components/CardActionButton.tsx";
import { ImageWithFallback } from "#/common/components/ImageWithFallback.tsx";
import { DIET_COLORS, DIET_ICONS } from "#/common/dietDisplay.ts";
import type { RecipeProperty, RecipeUiDTO } from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";
import { useRecipeFormats } from "#/common/hooks/useRecipeFormats.ts";

const VISIBLE_PROPERTIES = 2;
const IMAGE_ASPECT_RATIO = "4 / 3";

type IconScaleProps = {
  icon: LucideIcon;
  color: string;
  /** May be fractional, e.g. 3.7 fills the fourth icon to 70 % */
  value: number;
  max: number;
  label: string;
};

/** A row of `max` icons, filled with `color` up to `value`. */
const IconScale = ({
  icon: Icon,
  color,
  value,
  max,
  label,
}: IconScaleProps) => (
  <Flex
    role={"img"}
    aria-label={`${label}: ${Number(value.toFixed(1))}/${max}`}
  >
    {Array.from({ length: max }, (_, index) => {
      // Share of this icon that is filled, 0–1
      const filled = Math.min(Math.max(value - index, 0), 1);
      return (
        <span
          key={index}
          style={{ position: "relative", display: "inline-flex" }}
        >
          <Icon size={tokens.iconSize.medium} color={tokens.color.fill} />
          {filled > 0 && (
            <span
              style={{
                position: "absolute",
                inset: 0,
                overflow: "hidden",
                width: `${filled * 100}%`,
              }}
            >
              <Icon size={tokens.iconSize.medium} color={color} fill={color} />
            </span>
          )}
        </span>
      );
    })}
  </Flex>
);

/** The fields the card shows. Properties and rating are optional, the feed does not deliver them. Without rating the stars are grey. */
export type RecipeCardRecipe = Pick<
  RecipeUiDTO,
  "title" | "diet" | "cookTimeInMinutes" | "difficulty"
> &
  Partial<Pick<RecipeUiDTO, "properties" | "averageRating">>;

export type RecipeCardProps = {
  recipe: RecipeCardRecipe;
  imageUrl?: string;
  /** 0–5, scale is hidden if not set (not provided by the backend yet) */
  spiciness?: number;
  onClick?: () => void;
  /** Icon button in the top right corner, hidden if not set */
  action?: CardAction;
};

/** Search result card: image with property tags and action button, title, facts and scales. */
export const RecipeCard = ({
  recipe,
  imageUrl,
  spiciness,
  onClick,
  action,
}: RecipeCardProps) => {
  const { t } = useTranslation("common");
  const { t: tEnums } = useTranslation("enums");
  const { formatMinutes } = useRecipeFormats();

  const DietIcon = DIET_ICONS[recipe.diet];
  const dietColor = DIET_COLORS[recipe.diet];
  const propertyLabel = (property: RecipeProperty) =>
    tEnums(`recipeProperty.${property}`);
  const properties = recipe.properties ?? [];
  const visibleProperties = properties.slice(0, VISIBLE_PROPERTIES);
  const hiddenProperties = properties.slice(VISIBLE_PROPERTIES);

  return (
    <Card
      hoverable={!!onClick}
      onClick={onClick}
      style={{ height: "100%", overflow: "hidden" }}
      styles={{ body: { padding: 0 } }}
    >
      <div
        style={{
          position: "relative",
          aspectRatio: IMAGE_ASPECT_RATIO,
          background: tokens.color.fill,
        }}
      >
        <ImageWithFallback src={imageUrl} alt={recipe.title} />

        {action && (
          <div
            style={{
              position: "absolute",
              top: tokens.margin.small,
              right: tokens.margin.small,
            }}
          >
            <CardActionButton action={action} />
          </div>
        )}

        {properties.length > 0 && (
          <Flex
            gap={tokens.gap.xsmall}
            style={{
              position: "absolute",
              left: tokens.margin.small,
              right: tokens.margin.small,
              bottom: tokens.margin.small,
            }}
          >
            {visibleProperties.map((property) => (
              <Tag key={property} style={{ margin: 0 }}>
                {propertyLabel(property)}
              </Tag>
            ))}
            {hiddenProperties.length > 0 && (
              <Tooltip title={hiddenProperties.map(propertyLabel).join(", ")}>
                <Tag style={{ margin: 0 }}>…</Tag>
              </Tooltip>
            )}
          </Flex>
        )}
      </div>

      <Flex
        vertical
        gap={tokens.gap.small}
        style={{ padding: tokens.padding.small }}
      >
        <Typography.Title
          level={5}
          ellipsis={{ rows: 2 }}
          style={{ margin: 0 }}
        >
          {recipe.title}
        </Typography.Title>

        <Flex
          justify={"space-between"}
          align={"flex-end"}
          wrap
          gap={tokens.gap.small}
        >
          <Flex vertical gap={tokens.gap.xsmall} align={"flex-start"}>
            <Tag
              icon={<Clock size={tokens.iconSize.medium} />}
              style={{ margin: 0, display: "flex", gap: tokens.gap.xsmall }}
            >
              {formatMinutes(recipe.cookTimeInMinutes)}
            </Tag>
            <Tag
              color={dietColor}
              variant={"outlined"}
              icon={<DietIcon size={tokens.iconSize.medium} />}
              style={{
                margin: 0,
                display: "flex",
                gap: tokens.gap.xsmall,
                color: dietColor,
                background: "transparent",
              }}
            >
              {tEnums(`diet.${recipe.diet}`)}
            </Tag>
          </Flex>

          <Flex vertical gap={tokens.gap.xsmall}>
            <IconScale
              icon={Star}
              color={tokens.color.warning}
              value={recipe.averageRating ?? 0}
              max={5}
              label={t("recipeCard.rating")}
            />
            <IconScale
              icon={ChefHat}
              color={tokens.color.primary}
              value={recipe.difficulty}
              max={4}
              label={t("recipeCard.difficulty")}
            />
            {spiciness !== undefined && (
              <IconScale
                icon={Flame}
                color={tokens.color.error}
                value={spiciness}
                max={5}
                label={t("recipeCard.spiciness")}
              />
            )}
          </Flex>
        </Flex>
      </Flex>
    </Card>
  );
};
