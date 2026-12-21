import { FloatButton, Grid } from "antd";
import type { TextAreaRef } from "antd/es/input/TextArea";
import { useRef, useState } from "react";
import { useTranslation } from "react-i18next";

import mate_head from "#/assets/mate/mate_head.webp";
import { tokens } from "#/theme/tokens.ts";
import { useAiChatCurrentView } from "##/src/common/hooks/useAiChatCurrentView.ts";

import { ChatFullscreen } from "./components/container/ChatFullscreen";
import { useAiChatOpen } from "./aiChatOpenContext";
import { ChatHeader } from "./components/ChatHeader";
import { ChatPanel } from "./components/ChatPanel";
import { ChatPopover } from "./components/container/ChatPopover";
import { useChatMessaging } from "./hooks/useChatMessaging";

const FLOAT_BUTTON_SIZE = 56;

export const AiChat = () => {
  const { t } = useTranslation("aiChat");

  // --- ChatView State ---
  const { open, setOpen } = useAiChatOpen();
  // --- Popover State ---
  const inputRef = useRef<TextAreaRef>(null);

  // --- Chat ---
  const currentView = useAiChatCurrentView();
  const { messages, sendMessage, loading, pendingImageCount, resetChat } =
    useChatMessaging(currentView);

  // --- Layout ---
  const screens = Grid.useBreakpoint();
  const ChatContainer = screens.md ? ChatPopover : ChatFullscreen;
  const gutter = screens.md
    ? tokens.layout.gutter.desktop
    : tokens.layout.gutter.mobile;
  const bottomOffset = screens.md
    ? gutter
    : tokens.layout.tabBarHeight + gutter;

  // --- Render ---
  if (!currentView) return null;
  return (
    <ChatContainer
      open={open}
      onClose={() => setOpen(false)}
      onOpened={() => inputRef.current?.focus({ cursor: "end" })}
      header={
        <ChatHeader
          onNewChat={resetChat}
          onClose={() => setOpen(false)}
          newChatDisabled={loading}
        />
      }
      trigger={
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
      }
    >
      <ChatPanel
        messages={messages}
        sendMessage={sendMessage}
        loading={loading}
        pendingImageCount={pendingImageCount}
        ref={inputRef}
      />
    </ChatContainer>
  );
};
