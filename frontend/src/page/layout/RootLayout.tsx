import { Flex, Grid, Layout } from "antd";
import { Outlet } from "react-router";

import { Navigation } from "#/common/components/Navigation.tsx";
import { AiChat } from "#/page/ai_chat/AiChat.tsx";
import { tokens } from "#/theme/tokens.ts";

const { Content } = Layout;

export const RootLayout = () => {
  const screens = Grid.useBreakpoint();

  // Framed white box on larger screens, edge to edge on phones.
  const framed = !!screens.md;
  const gutter = framed
    ? tokens.layout.gutter.desktop
    : tokens.layout.gutter.mobile;

  return (
    <Layout
      style={{
        background: tokens.color.background.layout,
      }}
    >
      <Flex
        vertical
        style={{
          width: "100%",
          maxWidth: tokens.layout.maxWidth,
          // dvh, because on phones 100vh includes the area behind the address bar
          minHeight: framed
            ? `calc(100dvh - ${2 * tokens.layout.frameMargin}px)`
            : "100dvh",
          margin: framed ? `${tokens.layout.frameMargin}px auto` : 0,
          background: tokens.color.background.container,
          ...(framed && {
            border: `${tokens.borderWidth}px solid ${tokens.color.border.subtle}`,
            borderRadius: tokens.radius.large,
            boxShadow: tokens.shadow.raised,
            // clip instead of hidden keeps position: sticky working inside the box
            overflow: "clip",
          }),
        }}
      >
        {framed && <Navigation framed={framed} />}

        <Content
          style={{
            flex: 1,
            display: "flex",
            flexDirection: "column",
            padding: `${gutter}px ${gutter}px ${framed ? 0 : gutter}px`,
          }}
        >
          <div style={{ position: "relative" }}>
            <Outlet />
          </div>
        </Content>

        {!framed && <Navigation framed={framed} />}
      </Flex>
      <AiChat />
    </Layout>
  );
};
