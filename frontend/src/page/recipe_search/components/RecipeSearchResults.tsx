import { Col, Empty, Row } from "antd";

import type { CardAction } from "#/common/components/CardActionButton.tsx";
import { useImageUrls } from "#/common/hooks/useImageUrls.ts";
import type { RecipeUiDTO } from "#/generated/interface-api.ts";
import { RecipeCard } from "#/page/recipe_search/components/RecipeCard.tsx";
import { tokens } from "#/theme/tokens.ts";

export type RecipeSearchResultsProps = {
  recipes: RecipeUiDTO[];
  getAction?: (recipe: RecipeUiDTO) => CardAction;
};

export const RecipeSearchResults = ({
  recipes,
  getAction,
}: RecipeSearchResultsProps) => {
  const getImageUrl = useImageUrls();

  if (recipes.length === 0) {
    return (
      <Empty
        image={Empty.PRESENTED_IMAGE_SIMPLE}
        description={"Keine Rezepte gefunden"}
      />
    );
  }

  return (
    <Row gutter={[tokens.gap.small, tokens.gap.small]}>
      {recipes.map((recipe) => (
        <Col key={recipe.id} xs={12} md={8}>
          <RecipeCard
            recipe={recipe}
            action={getAction?.(recipe)}
            imageUrl={getImageUrl(recipe.imageKeys[0])}
            onClick={() => window.location.assign(`/recipe/${recipe.id}`)}
          />
        </Col>
      ))}
    </Row>
  );
};
