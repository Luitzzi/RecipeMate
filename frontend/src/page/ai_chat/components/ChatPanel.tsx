import type { TextAreaRef } from "antd/es/input/TextArea";
import type { Ref } from "react";
import { useTranslation } from "react-i18next";

import type { ChatMessage } from "##/src/page/ai_chat/hooks/useChatSession.ts";

import { ChatInput } from "./ChatInput";
import { ChatMessages } from "./ChatMessages";

type Props = {
  messages: ChatMessage[];
  sendMessage: Parameters<typeof ChatInput>[0]["sendMessage"];
  loading: boolean;
  pendingImageCount: number;
  ref?: Ref<TextAreaRef>;
};

/** Chat body, independent of the surrounding container. */
export const ChatPanel = ({
  messages,
  sendMessage,
  loading,
  pendingImageCount,
  ref,
}: Props) => {
  const { t } = useTranslation("aiChat");

  return (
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
        ref={ref}
      />
    </>
  );
};
