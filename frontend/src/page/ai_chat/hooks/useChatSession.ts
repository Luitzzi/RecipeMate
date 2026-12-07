import { useTranslation } from "react-i18next";

import { useSessionStorage } from "#/common/hooks/useSessionStorage.ts";

export type ChatMessage = {
  role: "user" | "ai" | "user_error";
  content: string;
};

export const useChatSession = () => {
  const { t } = useTranslation("aiChat");

  const initialMessages = [
    { content: t("greeting"), role: "ai" },
  ] satisfies ChatMessage[];

  const [messages, setMessages] = useSessionStorage<ChatMessage[]>(
    "ai-chat-history",
    initialMessages,
  );
  const [chatId, setChatId] = useSessionStorage<string | undefined>(
    "ai-chat-id",
    undefined,
  );

  const addMessage = (role: ChatMessage["role"], content: string) => {
    setMessages((prev) => [...prev, { role, content }]);
  };

  const setLastMessageError = () => {
    setMessages((prev) =>
      prev.length === 0
        ? prev
        : [...prev.slice(0, -1), { ...prev.at(-1)!, role: "user_error" }],
    );
  };

  const resetChat = () => {
    setMessages(initialMessages);
    setChatId(undefined);
  };

  return {
    chatId,
    setChatId,
    messages,
    addMessage,
    setLastMessageError,
    resetChat,
  };
};
