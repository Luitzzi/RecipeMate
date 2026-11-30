import { DeleteOutlined, PictureOutlined } from "@ant-design/icons";
import { Button, Card, Flex, Tooltip, Typography } from "antd";
import type { CSSProperties } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { useFetch } from "#/common/hooks/useFetch.ts";
import type { RecipeUiDTO } from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

/** Square thumbnail, two large control heights tall. */
const THUMBNAIL_SIZE = tokens.controlHeight.large * 2;

const thumbnailStyle: CSSProperties = {
  width: THUMBNAIL_SIZE,
  height: THUMBNAIL_SIZE,
  flexShrink: 0,
  borderRadius: tokens.radius.medium,
  background: tokens.color.background.subtle,
};

type MealPlanRecipeCardProps = {
  recipe: RecipeUiDTO | undefined;
  onRemove: () => void;
};

/** One planned recipe: thumbnail, title, description and a remove action. */
export const MealPlanRecipeCard = ({
  recipe,
  onRemove,
}: MealPlanRecipeCardProps) => {
  const { t } = useTranslation("mealPrepping");
  const { image } = useApi();
  const imageKey = recipe?.imageKeys[0];

  const [imageUrl] = useFetch(
    () =>
      imageKey
        ? image.getDownloadUrl({ key: imageKey }).then((result) => result.url)
        : Promise.resolve(undefined),
    [imageKey],
  );

  return (
    <Card size="small">
      <Flex gap={tokens.gap.medium} align="flex-start">
        {imageUrl ? (
          <img
            src={imageUrl}
            alt={recipe?.title}
            style={{ ...thumbnailStyle, objectFit: "cover" }}
          />
        ) : (
          <Flex align="center" justify="center" style={thumbnailStyle}>
            <PictureOutlined
              style={{
                fontSize: tokens.iconSize.large,
                color: tokens.color.text.disabled,
              }}
            />
          </Flex>
        )}

        <Flex vertical gap={tokens.gap.xsmall} style={{ flex: 1, minWidth: 0 }}>
          <Typography.Text strong ellipsis>
            {recipe ? (
              <Link to={`/recipe/${recipe.id}`}>{recipe.title}</Link>
            ) : (
              "…"
            )}
          </Typography.Text>
          {recipe?.description && (
            <Typography.Paragraph
              type="secondary"
              ellipsis={{ rows: 2 }}
              style={{ margin: 0 }}
            >
              {recipe.description}
            </Typography.Paragraph>
          )}
        </Flex>

        <Tooltip title={t("removeRecipe")}>
          <Button
            type="text"
            icon={<DeleteOutlined />}
            aria-label={t("removeRecipe")}
            onClick={onRemove}
          />
        </Tooltip>
      </Flex>
    </Card>
  );
};
