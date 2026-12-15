import { Button, Descriptions, Skeleton } from "antd";
import { LogOut } from "lucide-react";
import { useTranslation } from "react-i18next";
import { useAuth } from "react-oidc-context";

import { useApi } from "#/api/apiContext.ts";
import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import { useFetchOnce } from "#/common/hooks/useFetchOnce.ts";
import { tokens } from "#/theme/tokens.ts";

/** Username and email come from Keycloak and are changed there, not in our database. */
export const ProfileInfo = () => {
  const { t } = useTranslation();
  const api = useApi();
  const auth = useAuth();

  const [account, loading] = useFetchOnce(() => api.userApi.getAccount());

  return (
    <>
      <SectionHeader
        title={t("profile.info.title")}
        extra={
          <Button
            icon={<LogOut size={tokens.iconSize.medium} />}
            onClick={() => void auth.signoutRedirect()}
          >
            {t("profile.info.logout")}
          </Button>
        }
      />
      {loading ? (
        <Skeleton active paragraph={{ rows: 1 }} title={false} />
      ) : (
        <Descriptions
          column={1}
          items={[
            {
              key: "username",
              label: t("profile.info.username"),
              children: account?.username ?? "–",
            },
            {
              key: "email",
              label: t("profile.info.email"),
              children: account?.email ?? "–",
            },
          ]}
        />
      )}
    </>
  );
};
