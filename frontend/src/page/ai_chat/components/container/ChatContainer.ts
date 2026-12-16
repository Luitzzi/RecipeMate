import type { ReactNode } from "react";

/** Shared contract of the chat containers, so they are interchangeable. */
export type ChatContainerProps = {
  open: boolean;
  onClose: () => void;
  /** Called once the container finished opening, e.g. to focus the input. */
  onOpened: () => void;
  header: ReactNode;
  /** Element that toggles the chat; placed by the container. */
  trigger: ReactNode;
  children: ReactNode;
};
