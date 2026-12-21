import { Alert, Button, Flex, Spin } from "antd";
import { useCallback, useEffect, useRef } from "react";
import { useTranslation } from "react-i18next";

import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import {
  FeedSectionType,
  type FeedSectionUiDTO,
} from "#/generated/interface-api.ts";
import { useFeedSectionPages } from "#/page/feed/useFeedSectionPages.ts";
import { RecipeCard } from "#/page/recipe_search/components/RecipeCard.tsx";
import { useRecipeCornerActions } from "#/page/recipe_search/hooks/useRecipeCornerActions.tsx";
import { tokens } from "#/theme/tokens.ts";
import { FolderOutlined } from "@ant-design/icons";
import { MediaCard } from "#/common/components/MediaCard.tsx";
import { useNavigate } from "react-router";
import { ChefHat } from "lucide-react";

/** Distance to the end of the row at which the next page is loaded. */
const LOAD_MORE_THRESHOLD_PX = 400;

// TODO: No design token exists for this value yet. Taken from the former feed card.
const CARD_WIDTH = 240;

type FeedRowProps = {
  section: FeedSectionUiDTO;
};

/**
 * Horizontal row of the recipes of one feed section.
 * Starts with the first page from the feed and loads the next page
 * when the row is scrolled close to its end.
 */
export const FeedRow = ({ section }: FeedRowProps) => {
  const { t } = useTranslation("feed");
  const { t: tEnums } = useTranslation("enums");

  const navigate = useNavigate();
  // In the feed the corner action of a card adds the recipe to a folder
  const recipeActions = useRecipeCornerActions("feed");

  const { recipes, loading, error, hasMore, loadNext } =
    useFeedSectionPages(section);

  const scrollRef = useRef<HTMLDivElement>(null);

  const canLoad = hasMore && !loading && !error;

  // Reads the scroll position directly from the DOM, so it is never stale after a page was added
  const loadMoreIfNearEnd = useCallback(() => {
    const row = scrollRef.current;
    if (!row || !canLoad) return;
    const distanceToEnd = row.scrollWidth - row.scrollLeft - row.clientWidth;
    if (distanceToEnd <= LOAD_MORE_THRESHOLD_PX) void loadNext();
  }, [canLoad, loadNext]);

  useEffect(() => {
    loadMoreIfNearEnd();
  }, [recipes.length, loadMoreIfNearEnd]);

  const title =
    section.type === FeedSectionType.RECENT || !section.property
      ? t("sections.recent")
      : tEnums(`recipeProperty.${section.property}`);

  return (
    <div>
      <Flex gap={tokens.gap.medium} justify="space-between" style={{}}>
        <h3>{title}</h3>

        <p>{section.recipes.totalElements}</p>
      </Flex>

      {error && (
        <Alert
          type="error"
          title={t("loadMoreError")}
          action={
            <Button size="small" onClick={() => void loadNext()}>
              {t("retry")}
            </Button>
          }
          style={{ marginBottom: tokens.margin.medium }}
        />
      )}

      <Flex
        ref={scrollRef}
        onScroll={loadMoreIfNearEnd}
        style={{ overflowX: "auto" }}
        gap={tokens.gap.large}
      >
        {recipes.map((recipe) => (
          <div key={recipe.id} style={{ flex: `0 0 ${CARD_WIDTH}px` }}>
            <RecipeCard
              recipe={recipe}
              imageUrl={recipe.coverImageUrl}
              action={recipeActions.getAction(recipe)}
              onClick={() => navigate(`/recipe/${recipe.id}`)}
            />
          </div>
        ))}

        {loading && (
          <Flex align="center" justify="center">
            <Spin />
          </Flex>
        )}
      </Flex>
      {recipeActions.Modal}
    </div>
  );
};
