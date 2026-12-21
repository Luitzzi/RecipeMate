import { Flex, Result, Spin } from "antd";
import type { ReactNode } from "react";
import { useTranslation } from "react-i18next";

import { useCurrentAccount } from "#/common/account/currentAccountContext.ts";

/**
 * Shows the admin pages only to admins. The backend checks the role on every admin request,
 * this only avoids a page full of errors for other users.
 */
export const AdminOnly = ({ children }: { children: ReactNode }) => {
  const { t } = useTranslation("admin");
  const { account, loading } = useCurrentAccount();

  if (loading)
    return (
      <Flex justify="center">
        <Spin />
      </Flex>
    );
  if (!account?.admin)
    return (
      <Result
        status="403"
        title={t("forbidden.title")}
        subTitle={t("forbidden.description")}
      />
    );
  return children;
};
