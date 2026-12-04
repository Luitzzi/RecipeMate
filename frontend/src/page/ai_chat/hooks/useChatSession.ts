import { useSessionStorage } from "#/common/hooks/useSessionStorage.ts";

export type ChatMessage = {
  role: "user" | "ai" | "user_error";
  content: string;
  /** Thumbnails (data urls) of the images sent with the message. */
  images?: string[];
};

const INITIAL_MESSAGES = [
  {
    content: "Hi, I'm mate. How can I help you today?",
    role: "ai",
  },
] satisfies ChatMessage[];

export const useChatSession = () => {
  const [messages, setMessages] = useSessionStorage<ChatMessage[]>(
    "ai-chat-history",
    INITIAL_MESSAGES,
  );
  const [chatId, setChatId] = useSessionStorage<string | undefined>(
    "ai-chat-id",
    undefined,
  );

  const addMessage = (
    role: ChatMessage["role"],
    content: string,
    images?: string[],
  ) => {
    setMessages((prev) => [...prev, { role, content, images }]);
  };

  const setLastMessageError = () => {
    setMessages((prev) =>
      prev.length === 0
        ? prev
        : [...prev.slice(0, -1), { ...prev.at(-1)!, role: "user_error" }],
    );
  };

  const resetChat = () => {
    setMessages(INITIAL_MESSAGES);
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
