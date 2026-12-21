import { Avatar, Button, Card, Flex, Skeleton, Tag, Typography } from "antd";
import { LogOut, ShieldCheck, User } from "lucide-react";
import { useTranslation } from "react-i18next";
import { useAuth } from "react-oidc-context";

import { useCurrentAccount } from "#/common/account/currentAccountContext.ts";
import { tokens } from "#/theme/tokens.ts";

/** Username and email come from Keycloak and are changed there, not in our database. */
export const ProfileInfo = () => {
  const { t } = useTranslation();
  const auth = useAuth();
  const { account, loading } = useCurrentAccount();

  const initial = account?.username?.charAt(0).toUpperCase();

  return (
    <Card>
      {loading ? (
        <Skeleton active avatar paragraph={{ rows: 1 }} />
      ) : (
        <Flex vertical align="center" gap={tokens.gap.medium}>
          <Avatar
            size="large"
            style={{
              background: tokens.color.primary,
              color: tokens.color.text.onPrimary,
            }}
            icon={initial ? undefined : <User />}
          >
            {initial}
          </Avatar>
          <Flex vertical align="center" gap={tokens.gap.xsmall}>
            <Typography.Title level={4} style={{ margin: 0 }}>
              {account?.username ?? "–"}
            </Typography.Title>
            <Typography.Text type="secondary">
              {account?.email ?? "–"}
            </Typography.Text>
            {account?.admin && (
              <Tag
                color="processing"
                icon={<ShieldCheck size={tokens.iconSize.medium} />}
                style={{ marginTop: tokens.margin.small }}
              >
                {t("profile.info.adminRole")}
              </Tag>
            )}
          </Flex>
          <Typography.Text
            type="secondary"
            style={{ fontSize: tokens.fontSize.small, textAlign: "center" }}
          >
            {t("profile.info.managedByKeycloak")}
          </Typography.Text>
          <Button
            block
            icon={<LogOut size={tokens.iconSize.medium} />}
            onClick={() => void auth.signoutRedirect()}
          >
            {t("profile.info.logout")}
          </Button>
        </Flex>
      )}
    </Card>
  );
};
