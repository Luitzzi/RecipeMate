import { SearchOutlined, ThunderboltOutlined } from "@ant-design/icons";
import {
  App,
  Button,
  Divider,
  Empty,
  Flex,
  Input,
  type InputRef,
  Menu,
  Popover,
  Spin,
} from "antd";
import { type ReactNode, useRef, useState } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { useDebouncedValue } from "#/common/hooks/useDebouncedValue.ts";
import { useFetch } from "#/common/hooks/useFetch.ts";
import type { RecipeUiDTO } from "#/generated/interface-api.ts";
import { tokens } from "#/theme/tokens.ts";

type RecipePickerPopoverProps = {
  onPick: (recipe: RecipeUiDTO) => void;
  /** Element that opens the popover on click. */
  children: ReactNode;
};

// No width/height tokens exist, so the sizes are derived from the control height.
const POPOVER_WIDTH = 7 * tokens.controlHeight.large;
const LIST_MAX_HEIGHT = 5 * tokens.controlHeight.large;

/** Popover to search a recipe by the start of its title or pick a random one of the results. */
export const RecipePickerPopover = ({
  onPick,
  children,
}: RecipePickerPopoverProps) => {
  const { t } = useTranslation("mealPrepping");
  const { message } = App.useApp();
  const [open, setOpen] = useState(false);
  const [search, setSearch] = useState("");
  const searchRef = useRef<InputRef>(null);

  // Every day has its own picker, so nothing is loaded before it is opened
  const [wasOpened, setWasOpened] = useState(false);
  const { recipe: recipeApi } = useApi();
  const titlePrefix = search.trim();
  const debouncedTitlePrefix = useDebouncedValue(titlePrefix, 300);
  const [suggestions, loading, error] = useFetch(
    async () =>
      wasOpened
        ? recipeApi.getRecipeSuggestions({ titlePrefix: debouncedTitlePrefix })
        : undefined,
    [wasOpened, debouncedTitlePrefix],
  );
  const matches = suggestions ?? [];
  // The shown results do not belong to the typed text yet
  const outdated = loading || titlePrefix !== debouncedTitlePrefix;

  const pick = (recipe: RecipeUiDTO) => {
    onPick(recipe);
    setOpen(false);
    setSearch("");
  };

  const pickRandom = () => {
    if (!matches.length) {
      message.warning(t("noRecipes"));
      return;
    }
    const recipe = matches[Math.floor(Math.random() * matches.length)];
    pick(recipe);
    message.success(t("randomPicked", { title: recipe.title }));
  };

  const content = (
    <Flex vertical gap={tokens.gap.small} style={{ width: POPOVER_WIDTH }}>
      <Input
        ref={searchRef}
        allowClear
        prefix={<SearchOutlined />}
        placeholder={t("searchPlaceholder")}
        value={search}
        onChange={(event) => setSearch(event.target.value)}
        onPressEnter={() =>
          !outdated && matches.length === 1 && pick(matches[0])
        }
      />
      {matches.length ? (
        <Menu
          selectable={false}
          items={matches.map((recipe) => ({
            key: String(recipe.id),
            label: recipe.title,
          }))}
          onClick={({ key }) => {
            const recipe = matches.find((match) => String(match.id) === key);
            if (recipe) pick(recipe);
          }}
          style={{
            maxHeight: LIST_MAX_HEIGHT,
            overflowY: "auto",
            borderInlineEnd: "none",
          }}
        />
      ) : suggestions || error ? (
        <Empty
          image={Empty.PRESENTED_IMAGE_SIMPLE}
          description={t(error ? "loadFailed" : "noMatch")}
        />
      ) : (
        <Flex justify="center">
          <Spin />
        </Flex>
      )}
      <Divider style={{ margin: 0 }} />
      <Button
        block
        icon={<ThunderboltOutlined />}
        disabled={outdated}
        onClick={pickRandom}
      >
        {t("random")}
      </Button>
    </Flex>
  );

  return (
    <Popover
      content={content}
      trigger="click"
      open={open}
      onOpenChange={(opened) => {
        setOpen(opened);
        if (opened) setWasOpened(true);
      }}
      // Not autoFocus: it scrolls the page to the not yet positioned popover
      afterOpenChange={(opened) =>
        opened && searchRef.current?.focus({ preventScroll: true })
      }
      placement="bottom"
      arrow={false}
    >
      {children}
    </Popover>
  );
};
