import { Avatar, Badge, Button, Flex, Table, Tag, Typography } from "antd";
import type { ColumnsType } from "antd/es/table";
import { ChevronRight } from "lucide-react";
import { useTranslation } from "react-i18next";
import { useNavigate } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import { useEffectOnce } from "#/common/hooks/useEffectOnce.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type { AdminUserUiDTO } from "#/generated/interface-api.ts";
import { AdminOnly } from "#/page/admin/components/AdminOnly.tsx";
import { tokens } from "#/theme/tokens.ts";

const USERS_PER_PAGE = 20;

const AdminUsers = () => {
  const { t } = useTranslation("admin");
  const { admin } = useApi();
  const notify = useNotification();
  const navigate = useNavigate();

  const [loadUsers, userPage, loading] = useMutation((page: number) =>
    admin.getUsers({ page, size: USERS_PER_PAGE }),
  );

  const showPage = (page: number) =>
    loadUsers(page).catch((error: Error) =>
      notify.error({
        title: t("users.loadFailed"),
        description: error.message,
      }),
    );

  useEffectOnce(() => {
    void showPage(0);
  });

  const openRecipes = (user: AdminUserUiDTO) =>
    navigate(`/admin/users/${user.id}`);

  const columns: ColumnsType<AdminUserUiDTO> = [
    {
      key: "user",
      title: t("users.columns.user"),
      render: (_, user) => (
        <Flex align="center" gap={tokens.gap.small}>
          <Avatar
            style={{
              background: tokens.color.primary,
              color: tokens.color.text.onPrimary,
              flex: "none",
            }}
          >
            {user.username?.charAt(0).toUpperCase() ?? "?"}
          </Avatar>
          <Flex vertical style={{ minWidth: 0 }}>
            <Typography.Text strong ellipsis>
              {user.username ?? t("users.unknownName")}
            </Typography.Text>
            <Typography.Text type="secondary" ellipsis>
              {user.email ?? "–"}
            </Typography.Text>
          </Flex>
        </Flex>
      ),
    },
    {
      key: "recipes",
      title: t("users.columns.recipes"),
      dataIndex: "recipeCount",
      align: "center",
      render: (count: number) => <Tag>{count}</Tag>,
    },
    {
      key: "onboarding",
      title: t("users.columns.onboarding"),
      dataIndex: "onboardingCompleted",
      responsive: ["md"],
      render: (completed: boolean) => (
        <Badge
          status={completed ? "success" : "default"}
          text={
            completed ? t("users.onboardingDone") : t("users.onboardingOpen")
          }
        />
      ),
    },
    {
      key: "action",
      align: "end",
      render: (_, user) => (
        <Button
          type="text"
          aria-label={t("users.openRecipes")}
          icon={<ChevronRight size={tokens.iconSize.medium} />}
          onClick={(event) => {
            // The row navigates as well, avoid a second history entry
            event.stopPropagation();
            openRecipes(user);
          }}
        />
      ),
    },
  ];

  return (
    <Flex vertical style={{ paddingBottom: tokens.padding.large }}>
      <SectionHeader
        title={t("users.title")}
        description={t("users.description")}
      />
      <Table<AdminUserUiDTO>
        rowKey="id"
        columns={columns}
        dataSource={userPage?.content}
        loading={loading}
        onRow={(user) => ({
          onClick: () => openRecipes(user),
          style: { cursor: "pointer" },
        })}
        pagination={{
          current: (userPage?.page ?? 0) + 1, // Ant Design is 1-based, the API 0-based
          pageSize: userPage?.size ?? USERS_PER_PAGE,
          total: userPage?.totalElements,
          showSizeChanger: false,
          hideOnSinglePage: true,
          disabled: loading,
          onChange: (page) => void showPage(page - 1),
        }}
      />
    </Flex>
  );
};

export const AdminUsersPage = () => (
  <AdminOnly>
    <AdminUsers />
  </AdminOnly>
);
