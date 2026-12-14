import { Bubble } from "@ant-design/x";
import type { RoleType } from "@ant-design/x/es/bubble/interface";
import { Flex, Spin } from "antd";
import { CircleAlert } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";

import { TypedMarkdown } from "#/common/components/TypedMarkdown.tsx";
import { tokens } from "#/theme/tokens.ts";
import { ChatImageThumbnail } from "##/src/page/ai_chat/components/image/ChatImageThumbnail.tsx";
import type { ChatMessage } from "##/src/page/ai_chat/hooks/useChatSession.ts";

type Props = {
  messages: ChatMessage[];
  loading?: boolean;
  /** Shown next to the loading indicator, e.g. while images are analysed. */
  loadingText?: string;
};

const UserMessageContent = ({
  content,
  images = [],
}: {
  content: string;
  images?: string[];
}) => {
  const { t } = useTranslation("aiChat");
  return (
    <Flex vertical gap={tokens.gap.small}>
      {images.length > 0 && (
        <Flex wrap gap={tokens.gap.small}>
          {images.map((image, index) => (
            <ChatImageThumbnail
              key={index}
              src={image}
              alt={t("images.alt", { number: index + 1 })}
            />
          ))}
        </Flex>
      )}
      {content && <span style={{ whiteSpace: "pre-wrap" }}>{content}</span>}
    </Flex>
  );
};

const renderUserMessage = (
  content: unknown,
  { extraInfo }: { extraInfo?: { images?: string[] } },
) => (
  <UserMessageContent content={content as string} images={extraInfo?.images} />
);

const ROLES = {
  ai: {
    placement: "start",
    variant: "outlined",
    styles: {
      content: {
        border: `${tokens.borderWidth}px solid ${tokens.color.border.default}`,
      },
    },
    contentRender: (content, { extraInfo }) => (
      <TypedMarkdown content={content as string} animate={extraInfo?.animate} />
    ),
  },
  user: {
    placement: "end",
    contentRender: renderUserMessage,
  },
  user_error: {
    placement: "end",
    variant: "outlined",
    styles: {
      content: {
        border: `${tokens.borderWidth}px solid ${tokens.color.error}`,
        color: tokens.color.text.secondary,
      },
      extra: { alignSelf: "center", display: "flex" },
    },
    extra: (
      <CircleAlert size={tokens.iconSize.medium} color={tokens.color.error} />
    ),
    contentRender: renderUserMessage,
  },
} satisfies RoleType;

const LOADING_ITEM = {
  content: "",
  role: "ai",
  key: "loading",
  loading: true,
};

export const ChatMessages = ({
  messages,
  loading = false,
  loadingText,
}: Props) => {
  // Count of messages restored from local storage.
  const [restoredCount] = useState(messages.length);

  const items = messages.map(({ role, content, images }, index) => ({
    key: String(index),
    role,
    content,
    extraInfo: { animate: index >= restoredCount, images }, // Do not animate messages restored from local storage.
  }));

  const loadingItem = loadingText
    ? {
        ...LOADING_ITEM,
        loadingRender: () => (
          <Flex align="center" gap={tokens.gap.small}>
            <Spin size="small" />
            <span style={{ color: tokens.color.text.secondary }}>
              {loadingText}
            </span>
          </Flex>
        ),
      }
    : LOADING_ITEM;

  // Scroll to the bottom when the last message is from the user.
  const scrollRef = useRef<HTMLDivElement>(null);
  const last = messages.at(-1);

  useEffect(() => {
    if (last?.role === "user")
      scrollRef.current?.scrollTo({ top: 0, behavior: "smooth" });
  }, [last]);

  return (
    <div
      style={{
        minHeight: 0,
        overflowY: "auto",
        overscrollBehavior: "contain",
        display: "flex",
        flexDirection: "column-reverse",
      }}
      ref={scrollRef}
    >
      <Bubble.List
        items={loading ? [...items, loadingItem] : items}
        role={ROLES}
      />
    </div>
  );
};
