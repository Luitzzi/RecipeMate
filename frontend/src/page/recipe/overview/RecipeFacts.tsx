import {
  ClockCircleOutlined,
  DashboardOutlined,
  GlobalOutlined,
  HeartOutlined,
  StarOutlined,
} from "@ant-design/icons";
import { Card, Col, Flex, Row, Tag, Typography } from "antd";
import type { ReactNode } from "react";
import { useTranslation } from "react-i18next";

import { useRecipeFormats } from "#/common/hooks/useRecipeFormats.ts";
import type { RecipeUiDTO } from "#/generated/interface-api.ts";
import { isKnownDifficulty } from "#/page/recipe/recipeLabels.ts";
import { tokens } from "#/theme/tokens.ts";

type FactCardProps = {
  icon: ReactNode;
  label: string;
  value: string;
  onClick?: () => void;
};

const FactCard = ({ icon, label, value, onClick }: FactCardProps) => (
  <Card
    size="small"
    style={{ height: "100%" }}
    hoverable={!!onClick}
    onClick={onClick}
    role={onClick ? "button" : undefined}
    tabIndex={onClick ? 0 : undefined}
    onKeyDown={(event) => event.key === "Enter" && onClick?.()}
  >
    <Flex vertical align="center" style={{ textAlign: "center" }}>
      <span
        style={{ color: tokens.color.primary, fontSize: tokens.fontSize.large }}
      >
        {icon}
      </span>
      <Typography.Text type="secondary">{label}</Typography.Text>
      <Typography.Text strong>{value}</Typography.Text>
    </Flex>
  </Card>
);

type RecipeFactsProps = {
  recipe: RecipeUiDTO;
  averageRating?: number;
  ratingCount: number;
  onRatingClick: () => void;
};

/** Cuisine, diet, difficulty and rating of a recipe followed by its tags and cook time. */
export const RecipeFacts = ({
  recipe,
  averageRating,
  ratingCount,
  onRatingClick,
}: RecipeFactsProps) => {
  const { formatMinutes } = useRecipeFormats();
  const { t: tOverview, i18n } = useTranslation("recipeOverview");
  const { t: tDifficulties } = useTranslation("enums");

  const getDifficultyLabel = (difficulty: number) =>
    isKnownDifficulty(difficulty)
      ? tDifficulties(`difficulty.${difficulty}`)
      : tDifficulties("difficulty.fallback", { level: difficulty });

  const cuisines =
    recipe.cuisines
      .map((cuisine) => tDifficulties(`cuisine.${cuisine}`))
      .join(", ") || "–";

  const rating =
    averageRating == null
      ? "–"
      : `${averageRating.toLocaleString(i18n.language, {
          minimumFractionDigits: 1,
          maximumFractionDigits: 1,
        })} (${ratingCount})`;

  return (
    <Flex vertical gap={tokens.gap.medium}>
      <Row gutter={tokens.gap.small}>
        <Col span={6}>
          <FactCard
            icon={<GlobalOutlined />}
            label={tOverview("facts.cuisine")}
            value={cuisines}
          />
        </Col>
        <Col span={6}>
          <FactCard
            icon={<HeartOutlined />}
            label={tOverview("facts.diet")}
            value={tDifficulties(`diet.${recipe.diet}`)}
          />
        </Col>
        <Col span={6}>
          <FactCard
            icon={<DashboardOutlined />}
            label={tOverview("facts.difficulty")}
            value={getDifficultyLabel(recipe.difficulty)}
          />
        </Col>
        <Col span={6}>
          <FactCard
            icon={<StarOutlined />}
            label={tOverview("facts.rating")}
            value={rating}
            onClick={onRatingClick}
          />
        </Col>
      </Row>
      <Flex align="center" justify="space-between" gap={tokens.gap.small}>
        <Flex wrap gap={tokens.gap.small}>
          {recipe.properties.map((property) => (
            <Tag key={property} color="blue" style={{ margin: 0 }}>
              {tDifficulties(`recipeProperty.${property}`)}
            </Tag>
          ))}
        </Flex>
        <Typography.Text strong style={{ flexShrink: 0 }}>
          <ClockCircleOutlined
            style={{
              color: tokens.color.primary,
              marginRight: tokens.margin.small,
            }}
          />
          {formatMinutes(recipe.cookTimeInMinutes)}
        </Typography.Text>
      </Flex>
    </Flex>
  );
};
