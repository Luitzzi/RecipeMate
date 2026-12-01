import { Button, Flex, Typography } from "antd";
import { Sparkles } from "lucide-react";
import { useTranslation } from "react-i18next";

import { useAiChatOpen } from "#/page/ai_chat/aiChatOpenContext.ts";
import { tokens } from "#/theme/tokens.ts";

/** Width of the card next to the search. No token: only used here. */
const ASSISTANT_CARD_WIDTH = 360;

/** Teaser for the AI chat in the feed hero. Opens the chat popover. */
export const AssistantCard = () => {
  const { t } = useTranslation("feed");
  const { setOpen } = useAiChatOpen();

  return (
    <Flex
      vertical
      align="flex-start"
      gap={tokens.gap.small}
      style={{
        flex: `0 0 ${ASSISTANT_CARD_WIDTH}px`,
        padding: tokens.padding.large,
        background: tokens.color.background.subtle,
        border: tokens.border,
        borderRadius: tokens.radius.large,
      }}
    >
      <Flex align="center" gap={tokens.gap.small}>
        <Sparkles size={tokens.iconSize.large} color={tokens.color.primary} />
        <Typography.Title level={5} style={{ margin: 0 }}>
          {t("assistant.title")}
        </Typography.Title>
      </Flex>

      <Typography.Text type="secondary">
        {t("assistant.description")}
      </Typography.Text>

      <Button type="primary" onClick={() => setOpen(true)}>
        {t("assistant.action")}
      </Button>
    </Flex>
  );
};
