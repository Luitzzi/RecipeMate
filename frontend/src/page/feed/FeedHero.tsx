import { Button, Flex, Grid, Input, Typography } from "antd";
import { Search, SlidersHorizontal, Sparkles } from "lucide-react";
import { useState } from "react";
import { useTranslation } from "react-i18next";

import { useAiChatOpen } from "#/page/ai_chat/aiChatOpenContext.ts";
import { AssistantCard } from "#/page/feed/AssistantCard.tsx";
import { QuickFilters } from "#/page/feed/QuickFilters.tsx";
import { useOpenRecipeSearch } from "#/page/feed/useOpenRecipeSearch.ts";
import { RecipeTitleAutoComplete } from "#/page/recipe_search/components/RecipeTitleAutoComplete.tsx";
import { tokens } from "#/theme/tokens.ts";

const greetingKey = (hour: number) => {
  if (hour < 11) return "hero.greeting.morning";
  if (hour < 18) return "hero.greeting.day";
  return "hero.greeting.evening";
};

/**
 * Top of the feed: greeting, recipe search, quick filters and the assistant.
 * On phones the assistant card shrinks to an icon button next to the title.
 */
export const FeedHero = () => {
  const { t } = useTranslation("feed");
  const screens = Grid.useBreakpoint();
  const { setOpen } = useAiChatOpen();
  const openRecipeSearch = useOpenRecipeSearch();
  const [title, setTitle] = useState("");

  const wide = !!screens.md;

  const search = (value: string) => {
    const trimmed = value.trim();
    openRecipeSearch(trimmed ? { title: trimmed } : {});
  };

  return (
    <Flex gap={tokens.gap.large} align="flex-start">
      <Flex vertical gap={tokens.gap.medium} style={{ flex: 1, minWidth: 0 }}>
        <Flex justify="space-between" align="flex-end" gap={tokens.gap.medium}>
          <div>
            <Typography.Text type="secondary">
              {t(greetingKey(new Date().getHours()))}
            </Typography.Text>
            <Typography.Title level={wide ? 1 : 3} style={{ margin: 0 }}>
              {t("hero.title")}
            </Typography.Title>
          </div>

          {!wide && (
            <Button
              size="large"
              icon={
                <Sparkles
                  size={tokens.iconSize.large}
                  color={tokens.color.primary}
                />
              }
              aria-label={t("assistant.action")}
              onClick={() => setOpen(true)}
            />
          )}
        </Flex>

        <Flex gap={tokens.gap.small}>
          <RecipeTitleAutoComplete
            size="large"
            style={{ flex: 1, minWidth: 0 }}
            value={title}
            onChange={setTitle}
            // A suggestion is searched right away. Enter without a selected suggestion searches the typed title.
            onSelect={search}
            defaultActiveFirstOption={false}
            onKeyDown={(event) => {
              if (event.key === "Enter" && !event.defaultPrevented)
                search(title);
            }}
          >
            <Input
              size="large"
              allowClear
              placeholder={t("hero.searchPlaceholder")}
              prefix={
                <Search
                  size={tokens.iconSize.medium}
                  color={tokens.color.text.tertiary}
                />
              }
            />
          </RecipeTitleAutoComplete>
          <Button
            size="large"
            icon={<SlidersHorizontal size={tokens.iconSize.medium} />}
            aria-label={t("hero.openSearch")}
            onClick={() => openRecipeSearch({})}
          >
            {wide && t("hero.openSearch")}
          </Button>
        </Flex>

        <QuickFilters />
      </Flex>

      {wide && <AssistantCard />}
    </Flex>
  );
};
