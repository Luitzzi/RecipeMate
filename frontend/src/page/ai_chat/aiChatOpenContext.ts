import { createContext, useContext } from "react";

export type AiChatOpenState = {
  open: boolean;
  setOpen: (open: boolean) => void;
};

export const AiChatOpenContext = createContext<AiChatOpenState | null>(null);

/** Open state of the AI chat, so pages can open it, e.g. the feed's assistant card. */
export const useAiChatOpen = (): AiChatOpenState => {
  const context = useContext(AiChatOpenContext);
  if (!context)
    throw new Error("useAiChatOpen must be used inside <AiChatOpenProvider>");
  return context;
};
