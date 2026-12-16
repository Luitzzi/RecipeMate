import { Popover, theme } from "antd";
import { useRef } from "react";

import { useContainWheelScroll } from "#/common/hooks/useContainWheelScroll.ts";
import { tokens } from "#/theme/tokens.ts";

import type { ChatContainerProps } from "./ChatContainer";

/** Desktop container: popover anchored above the trigger. */
export const ChatPopover = ({
  open,
  onOpened,
  header,
  trigger,
  children,
}: ChatContainerProps) => {
  const { token } = theme.useToken();
  const containerRef = useRef<HTMLDivElement>(null);
  useContainWheelScroll(containerRef);

  return (
    <div
      ref={containerRef}
      style={{
        position: "fixed",
        top: 0,
        left: 0,
        zIndex: token.zIndexPopupBase,
      }}
    >
      <Popover
        open={open}
        afterOpenChange={(isOpen) => {
          if (isOpen) onOpened();
        }}
        getPopupContainer={() => containerRef.current!}
        placement="topRight"
        trigger="click"
        title={header}
        styles={{
          root: { width: 480 },
          container: {
            display: "flex",
            flexDirection: "column",
            maxHeight: "80dvh",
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
        content={children}
      >
        {trigger}
      </Popover>
    </div>
  );
};
