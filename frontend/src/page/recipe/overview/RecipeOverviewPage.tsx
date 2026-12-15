import { FireOutlined } from "@ant-design/icons";
import { Button, Flex, Result, Spin, Typography } from "antd";
import { useTranslation } from "react-i18next";
import { useNavigate, useParams } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { TitleDivider } from "#/common/components/SectionHeader.tsx";
import { useFetch } from "#/common/hooks/useFetch.ts";
import { tokens } from "#/theme/tokens.ts";

import { IngredientList } from "./IngredientList.tsx";
import { RecipeFacts } from "./RecipeFacts.tsx";
import { RecipeImageCarousel } from "./RecipeImageCarousel.tsx";
import { StepList } from "./StepList.tsx";

export const RecipeOverviewPage = () => {
  const { id } = useParams();
  const { t } = useTranslation("recipeOverview");
  const navigate = useNavigate();

  const api = useApi();

  const [recipe, loading, error] = useFetch(
    () => api.recipe.get(Number(id)),
    [id],
  );

  if (error) {
    return (
      <Result
        status="404"
        title={t("notFound.title")}
        subTitle={t("notFound.subTitle")}
      />
    );
  }

  if (loading || !recipe) {
    return (
      <Flex align="center" justify="center" style={{ height: "100vh" }}>
        <Spin />
      </Flex>
    );
  }

  return (
    <Flex
      vertical
      gap={tokens.gap.large}
      style={{ paddingBottom: tokens.padding.large }}
    >
      <div
        style={{
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          gridGap: tokens.gap.medium,
        }}
      >
        <Typography.Title level={3} style={{ margin: 0 }}>
          {recipe.title}
        </Typography.Title>

        <Button
          type="primary"
          icon={<FireOutlined />}
          onClick={() => navigate(`/recipe/${id}/cook`)}
        >
          {t("cook")}
        </Button>
      </div>

      <RecipeImageCarousel imageKeys={recipe.imageKeys} title={recipe.title} />
      <RecipeFacts recipe={recipe} />

      <Flex vertical gap={tokens.gap.medium}>
        <TitleDivider title={t("sections.ingredients")} />
        <IngredientList ingredients={recipe.ingredients} />
      </Flex>

      <Flex vertical gap={tokens.gap.medium}>
        <TitleDivider title={t("sections.steps")} />
        <StepList steps={recipe.steps} />
      </Flex>

      {recipe.note && (
        <Flex vertical gap={tokens.gap.medium}>
          <TitleDivider title={t("sections.note")} />
          <Typography.Paragraph style={{ margin: 0, whiteSpace: "pre-line" }}>
            {recipe.note}
          </Typography.Paragraph>
        </Flex>
      )}

      {recipe.sourceUrl && (
        <Typography.Text type="secondary">
          {t("source")}{" "}
          <Typography.Link href={recipe.sourceUrl} target="_blank">
            {recipe.sourceUrl}
          </Typography.Link>
        </Typography.Text>
      )}
    </Flex>
  );
};
