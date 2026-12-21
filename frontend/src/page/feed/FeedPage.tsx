import { Empty, Flex, Grid, Result, Spin } from "antd";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import { useFetchOnce } from "#/common/hooks/useFetchOnce.ts";
import { FeedHero } from "#/page/feed/FeedHero.tsx";
import { FeedRow } from "#/page/feed/FeedRow.tsx";
import { WeekPreview } from "#/page/meal-prepping/WeekPreview.tsx";
import { tokens } from "#/theme/tokens.ts";

export default function FeedPage() {
  const { t } = useTranslation("feed");
  const api = useApi();
  const screens = Grid.useBreakpoint();

  // The backend defines the sections and omits empty ones
  const [sections, loading, error] = useFetchOnce(() => api.feed.getSections());

  // Blocks of the page are separated like the page frame's gutter
  const blockGap = screens.md
    ? tokens.layout.gutter.desktop
    : tokens.layout.gutter.mobile;

  const renderSections = () => {
    if (error) {
      return (
        <Result
          status="error"
          title={t("loadError.title")}
          subTitle={t("loadError.subTitle")}
        />
      );
    }

    if (loading || !sections) {
      return (
        <Flex align="center" justify="center" style={{ height: "50vh" }}>
          <Spin />
        </Flex>
      );
    }

    if (sections.length === 0) {
      return (
        <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={t("empty")} />
      );
    }

    return sections.map((section) => (
      <FeedRow key={`${section.type}-${section.property}`} section={section} />
    ));
  };

  return (
    <Flex
      vertical
      gap={blockGap}
      style={{ paddingBottom: tokens.padding.large }}
    >
      <FeedHero />

      {/* Loads on its own, so it is shown even if the sections fail or are empty */}
      <WeekPreview />

      {renderSections()}
    </Flex>
  );
}
