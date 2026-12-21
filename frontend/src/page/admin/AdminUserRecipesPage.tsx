import { Button, Flex, Skeleton, Table, Tag, Typography } from "antd";
import type { ColumnsType } from "antd/es/table";
import { ArrowLeft, Clock } from "lucide-react";
import { useTranslation } from "react-i18next";
import { useNavigate, useParams } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { SectionHeader } from "#/common/components/SectionHeader.tsx";
import { useEffectOnce } from "#/common/hooks/useEffectOnce.ts";
import { useFetchOnce } from "#/common/hooks/useFetchOnce.ts";
import { useMutation } from "#/common/hooks/useMutation.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type { AdminRecipeUiDTO } from "#/generated/interface-api.ts";
import { AdminOnly } from "#/page/admin/components/AdminOnly.tsx";
import { tokens } from "#/theme/tokens.ts";

const RECIPES_PER_PAGE = 20;

const AdminUserRecipes = ({ userId }: { userId: string }) => {
  const { t } = useTranslation("admin");
  const { t: tCommon } = useTranslation();
  const { admin } = useApi();
  const notify = useNotification();
  const navigate = useNavigate();

  const [user, userLoading] = useFetchOnce(() => admin.getUser(userId));
  const [loadRecipes, recipePage, loading] = useMutation((page: number) =>
    admin.getRecipesOfUser(userId, { page, size: RECIPES_PER_PAGE }),
  );

  const showPage = (page: number) =>
    loadRecipes(page).catch((error: Error) =>
      notify.error({
        title: t("recipes.loadFailed"),
        description: error.message,
      }),
    );

  useEffectOnce(() => {
    void showPage(0);
  });

  const columns: ColumnsType<AdminRecipeUiDTO> = [
    {
      key: "title",
      title: t("recipes.columns.title"),
      render: (_, recipe) => (
        <Flex vertical style={{ minWidth: 0 }}>
          <Typography.Text strong>{recipe.title}</Typography.Text>
          <Typography.Text type="secondary" ellipsis>
            {recipe.description}
          </Typography.Text>
        </Flex>
      ),
    },
    {
      key: "diet",
      title: t("recipes.columns.diet"),
      dataIndex: "diet",
      render: (diet: AdminRecipeUiDTO["diet"]) => (
        <Tag>{tCommon(`enums.diet.${diet}`)}</Tag>
      ),
    },
    {
      key: "cookTime",
      title: t("recipes.columns.cookTime"),
      dataIndex: "cookTimeInMinutes",
      responsive: ["md"],
      render: (minutes: number) => (
        <Flex align="center" gap={tokens.gap.xsmall}>
          <Clock size={tokens.iconSize.medium} />
          {t("recipes.minutes", { count: minutes })}
        </Flex>
      ),
    },
    {
      key: "difficulty",
      title: t("recipes.columns.difficulty"),
      dataIndex: "difficulty",
      align: "center",
      responsive: ["md"],
    },
  ];

  const userPending = userLoading || !user;
  const title = userPending
    ? t("recipes.titleLoading")
    : t("recipes.title", { name: user.username ?? t("users.unknownName") });

  return (
    <Flex vertical style={{ paddingBottom: tokens.padding.large }}>
      <SectionHeader
        title={title}
        description={
          userPending ? <Skeleton.Input active size="small" /> : user.email
        }
        extra={
          <Button
            icon={<ArrowLeft size={tokens.iconSize.medium} />}
            onClick={() => navigate("/admin")}
          >
            {t("recipes.back")}
          </Button>
        }
      />
      <Table<AdminRecipeUiDTO>
        rowKey="id"
        columns={columns}
        dataSource={recipePage?.content}
        loading={loading}
        locale={{ emptyText: t("recipes.empty") }}
        pagination={{
          current: (recipePage?.page ?? 0) + 1, // Ant Design is 1-based, the API 0-based
          pageSize: recipePage?.size ?? RECIPES_PER_PAGE,
          total: recipePage?.totalElements,
          showSizeChanger: false,
          hideOnSinglePage: true,
          disabled: loading,
          onChange: (page) => void showPage(page - 1),
        }}
      />
    </Flex>
  );
};

export const AdminUserRecipesPage = () => {
  const { userId } = useParams<{ userId: string }>();
  return (
    <AdminOnly>{userId && <AdminUserRecipes userId={userId} />}</AdminOnly>
  );
};
