import { type ReactNode, useMemo, useState } from "react";

import { AiChatOpenContext } from "./aiChatOpenContext";

export const AiChatOpenProvider = ({ children }: { children: ReactNode }) => {
  const [open, setOpen] = useState(false);
  const value = useMemo(() => ({ open, setOpen }), [open]);

  return (
    <AiChatOpenContext.Provider value={value}>
      {children}
    </AiChatOpenContext.Provider>
  );
};
