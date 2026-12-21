import { Col, Flex, Row } from "antd";
import { useTranslation } from "react-i18next";

import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import { DeleteAccountCard } from "#/page/profile/components/DeleteAccountCard.tsx";
import { PreferencesForm } from "#/page/profile/components/PreferencesForm.tsx";
import { ProfileInfo } from "#/page/profile/components/ProfileInfo.tsx";
import { tokens } from "#/theme/tokens.ts";

export const ProfilePage = () => {
  const { t } = useTranslation();

  return (
    <Flex vertical style={{ paddingBottom: tokens.padding.large }}>
      <SectionHeader
        title={t("profile.title")}
        description={t("profile.description")}
      />
      {/* Account beside the preferences on large screens, stacked on phones */}
      <Row gutter={[tokens.gap.large, tokens.gap.large]}>
        <Col xs={24} lg={8}>
          <Flex vertical gap={tokens.gap.large}>
            <ProfileInfo />
            <DeleteAccountCard />
          </Flex>
        </Col>
        <Col xs={24} lg={16}>
          <PreferencesForm />
        </Col>
      </Row>
    </Flex>
  );
};
