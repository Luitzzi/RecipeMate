import { Drawer } from "antd";

import { tokens } from "#/theme/tokens.ts";

import type { ChatContainerProps } from "./ChatContainer";

/** Mobile container: fullscreen drawer sliding in from the bottom. */
export const ChatFullscreen = ({
  open,
  onClose,
  onOpened,
  header,
  trigger,
  children,
}: ChatContainerProps) => (
  <>
    {trigger}
    <Drawer
      open={open}
      onClose={onClose}
      afterOpenChange={(isOpen) => {
        if (isOpen) onOpened();
      }}
      placement="bottom"
      size="100%"
      closable={false}
      title={header}
      styles={{
        header: {
          padding: `${tokens.padding.small}px ${tokens.padding.medium}px`,
          background: tokens.color.primary,
        },
        title: { color: tokens.color.text.onPrimary },
        body: {
          display: "flex",
          flexDirection: "column",
          justifyContent: "flex-end",
          gap: tokens.gap.small,
          minHeight: 0,
          padding: tokens.padding.medium,
        },
      }}
    >
      {children}
    </Drawer>
  </>
);
