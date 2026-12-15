import { Button, Flex, Result } from "antd";
import { useTranslation } from "react-i18next";

import { tokens } from "#/theme/tokens.ts";

type DoneViewProps = {
  recipeTitle: string;
  onRestart: () => void;
  onBackToRecipe: () => void;
};

export const DoneView = ({
  recipeTitle,
  onRestart,
  onBackToRecipe,
}: DoneViewProps) => {
  const { t } = useTranslation("recipeCook");

  return (
    <Result
      status="success"
      title={t("done.title")}
      subTitle={t("done.subTitle", { title: recipeTitle })}
      extra={
        <Flex justify="center" gap={tokens.gap.small} wrap>
          <Button onClick={onRestart}>{t("done.restart")}</Button>
          <Button type="primary" onClick={onBackToRecipe}>
            {t("done.backToRecipe")}
          </Button>
        </Flex>
      }
    />
  );
};
