import { Flex, Typography } from "antd";
import { ChefHat, Clock, type LucideIcon, Utensils } from "lucide-react";
import type { CSSProperties } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";

import type { RecipeSummaryUiDTO } from "#/generated/interface-api.ts";
import { isKnownDifficulty } from "#/page/recipe/recipeLabels.ts";
import { tokens } from "#/theme/tokens.ts";
import { useRecipeFormats } from "#/common/hooks/useRecipeFormats.ts";

// TODO: No design token exists for these values yet. Taken from the Figma "Recipe Card".
const CARD_WIDTH = 240;
const IMAGE_HEIGHT = 180;

const imageFrameStyle: CSSProperties = {
  width: "100%",
  height: IMAGE_HEIGHT,
  borderRadius: tokens.radius.large,
  background: tokens.color.fill,
};

type FeedRecipeCardProps = {
  recipe: RecipeSummaryUiDTO;
};

/** Recipe teaser of a feed row: cover image, title, cook time and difficulty. Links to the recipe. */
export const FeedRecipeCard = ({ recipe }: FeedRecipeCardProps) => {
  const { t } = useTranslation("enums");
  const { formatMinutes } = useRecipeFormats();

  const difficulty = isKnownDifficulty(recipe.difficulty)
    ? t(`difficulty.${recipe.difficulty}`)
    : t("difficulty.fallback", { level: recipe.difficulty });

  return (
    <Link
      to={`/recipe/${recipe.id}`}
      draggable={false}
      style={{ flex: `0 0 ${CARD_WIDTH}px`, color: "inherit" }}
    >
      <Flex vertical gap={tokens.gap.small}>
        <RecipeCoverImage url={recipe.coverImageUrl} />

        <Flex vertical gap={tokens.gap.xsmall}>
          <Typography.Text
            strong
            ellipsis={{ tooltip: recipe.title }}
            style={{ fontSize: tokens.fontSize.large }}
          >
            {recipe.title}
          </Typography.Text>

          <Flex gap={tokens.gap.medium}>
            <RecipeMeta
              icon={Clock}
              label={formatMinutes(recipe.cookTimeInMinutes)}
            />
            <RecipeMeta icon={ChefHat} label={difficulty} />
          </Flex>
        </Flex>
      </Flex>
    </Link>
  );
};

const RecipeMeta = ({
  icon: Icon,
  label,
}: {
  icon: LucideIcon;
  label: string;
}) => (
  <Flex align="center" gap={tokens.gap.xsmall}>
    <Icon size={tokens.iconSize.medium} color={tokens.color.text.tertiary} />
    <Typography.Text
      type="secondary"
      style={{ fontSize: tokens.fontSize.small }}
    >
      {label}
    </Typography.Text>
  </Flex>
);

const RecipeCoverImage = ({ url }: { url?: string }) => {
  if (!url) {
    return (
      <Flex align="center" justify="center" style={imageFrameStyle}>
        <Utensils
          size={tokens.iconSize.large}
          color={tokens.color.text.disabled}
        />
      </Flex>
    );
  }

  return (
    <img
      src={url}
      alt=""
      loading="lazy"
      draggable={false}
      style={{ ...imageFrameStyle, display: "block", objectFit: "cover" }}
    />
  );
};
