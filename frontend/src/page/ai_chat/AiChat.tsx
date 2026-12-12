import { FloatButton, Grid, Popover } from "antd";
import type { TextAreaRef } from "antd/es/input/TextArea";
import { useRef, useState } from "react";
import { useTranslation } from "react-i18next";

import mate_head from "#/assets/mate/mate_head.webp";
import { tokens } from "#/theme/tokens.ts";
import { useAiChatCurrentView } from "##/src/common/hooks/useAiChatCurrentView.ts";

import { ChatHeader } from "./components/ChatHeader";
import { ChatInput } from "./components/ChatInput";
import { ChatMessages } from "./components/ChatMessages";
import { useChatMessaging } from "./hooks/useChatMessaging";

// TODO JPI: mobile view (in navigationsleiste unten?)

const FLOAT_BUTTON_SIZE = 44;
const POPOVER_ARROW_GAP = 12;

export const AiChat = () => {
  const { t } = useTranslation("aiChat");

  // --- Popover State ---
  const [open, setOpen] = useState(false);
  const inputRef = useRef<TextAreaRef>(null);

  // --- Chat ---
  const currentView = useAiChatCurrentView();
  const { messages, sendMessage, loading, pendingImageCount, resetChat } =
    useChatMessaging(currentView);

  // --- Layout ---
  const screens = Grid.useBreakpoint();
  const gutter = screens.md
    ? tokens.layout.gutter.desktop
    : tokens.layout.gutter.mobile;
  // Distance of the button to the viewport bottom: clears the tab bar on phones
  const bottomOffset = screens.md
    ? gutter
    : tokens.layout.mobileTabBarHeight + gutter;

  // --- Render ---
  if (!currentView) return null;
  return (
    <Popover
      open={open}
      afterOpenChange={(isOpen) => {
        if (isOpen) inputRef.current?.focus({ cursor: "end" });
      }}
      placement={screens.xl ? "rightBottom" : "topRight"}
      trigger="click"
      title={
        <ChatHeader
          onNewChat={resetChat}
          onClose={() => setOpen(false)}
          newChatDisabled={loading}
        />
      }
      styles={{
        root: { width: `min(480px, calc(100vw - ${2 * gutter}px))` },
        container: {
          display: "flex",
          flexDirection: "column",
          maxHeight: `calc(100dvh - ${FLOAT_BUTTON_SIZE + POPOVER_ARROW_GAP + gutter + bottomOffset}px)`,
          boxShadow: tokens.shadow.popup,
          padding: 0,
          overflow: "hidden",
        },
        title: {
          margin: 0,
          padding: `${tokens.padding.small}px ${tokens.padding.medium}px`,
          background: tokens.color.primary,
          color: tokens.color.text.onPrimary,
        },
        content: {
          display: "flex",
          flexDirection: "column",
          gap: tokens.gap.small,
          minHeight: 0,
          padding: tokens.padding.medium,
        },
      }}
      content={
        <>
          <ChatMessages
            messages={messages}
            loading={loading}
            loadingText={
              pendingImageCount > 0
                ? t("analysingImages", { count: pendingImageCount })
                : undefined
            }
          />

          <ChatInput
            sendMessage={sendMessage}
            placeholder={t("input.placeholder")}
            disabled={loading}
            ref={inputRef}
          />
        </>
      }
    >
      <FloatButton
        type="primary"
        shape="square"
        icon={
          <img
            src={mate_head}
            alt={t("name")}
            style={{
              width: "100%",
              padding: 4,
              boxSizing: "border-box",
              display: "block",
            }}
          />
        }
        onClick={() => setOpen(!open)}
        style={{
          insetInlineEnd: gutter,
          insetBlockEnd: bottomOffset,
          width: FLOAT_BUTTON_SIZE,
          height: "auto",
          aspectRatio: 1,
          minHeight: 0,
        }}
      />
    </Popover>
  );
};
