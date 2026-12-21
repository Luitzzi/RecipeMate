import { App, Button, Card, Flex, Typography } from "antd";
import { Trash2, TriangleAlert } from "lucide-react";
import { useTranslation } from "react-i18next";
import { useAuth } from "react-oidc-context";

import { useApi } from "#/api/apiContext.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import { tokens } from "#/theme/tokens.ts";

/** Deletes the account with all recipes, folders and images, and the Keycloak login. */
export const DeleteAccountCard = () => {
  const { t } = useTranslation();
  const { modal } = App.useApp();
  const api = useApi();
  const auth = useAuth();
  const notify = useNotification();

  const deleteAccount = async () => {
    try {
      await api.user.deleteAccount();
    } catch (error) {
      notify.error({
        title: t("profile.deleteAccount.failed"),
        description: (error as Error).message,
      });
      return;
    }
    // The Keycloak session is gone with the account: drop the local tokens and start a fresh login
    await auth.removeUser();
    window.location.assign("/");
  };

  const confirmDelete = () =>
    modal.confirm({
      title: t("profile.deleteAccount.confirmTitle"),
      icon: (
        <TriangleAlert
          size={tokens.iconSize.large}
          color={tokens.color.error}
          style={{ marginInlineEnd: tokens.margin.small }}
        />
      ),
      content: t("profile.deleteAccount.confirmContent"),
      okText: t("profile.deleteAccount.confirmOk"),
      okButtonProps: { danger: true },
      cancelText: t("buttons.cancel"),
      onOk: deleteAccount,
    });

  return (
    <Card
      title={
        <Typography.Text type="danger" strong>
          {t("profile.deleteAccount.title")}
        </Typography.Text>
      }
      styles={{ root: { borderColor: tokens.color.error } }}
    >
      <Flex vertical gap={tokens.gap.medium}>
        <Typography.Text type="secondary">
          {t("profile.deleteAccount.description")}
        </Typography.Text>
        <Button
          danger
          block
          icon={<Trash2 size={tokens.iconSize.medium} />}
          onClick={confirmDelete}
        >
          {t("profile.deleteAccount.button")}
        </Button>
      </Flex>
    </Card>
  );
};
