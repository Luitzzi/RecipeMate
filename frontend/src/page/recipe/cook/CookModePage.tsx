import { LeftOutlined, UnorderedListOutlined } from "@ant-design/icons";
import { Button, Drawer, Flex, Result, Spin, Steps, Typography } from "antd";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { useNavigate, useParams } from "react-router";

import { useApi } from "#/api/apiContext.ts";
import { useFetch } from "#/common/hooks/useFetch.ts";
import { useWakeLock } from "#/common/hooks/useWakeLock.ts";
import { IngredientList } from "#/page/recipe/overview/IngredientList.tsx";
import { tokens } from "#/theme/tokens.ts";

import { StepView } from "./components/StepView.tsx";

export const CookModePage = () => {
  const { id } = useParams();
  const { t } = useTranslation("recipeCook");
  const navigate = useNavigate();
  const api = useApi();

  const [recipe, loading, error] = useFetch(
    () => api.recipe.get(Number(id)),
    [id],
  );

  const [stepIndex, setStepIndex] = useState(0);
  const [doneSteps, setDoneSteps] = useState<Set<number>>(new Set());
  const [ingredientsOpen, setIngredientsOpen] = useState(false);

  // Reset progress when navigating to a different recipe's cook mode.
  // Adjusting state while rendering (rather than in an effect) avoids an extra render.
  const [loadedId, setLoadedId] = useState(id);
  if (id !== loadedId) {
    setLoadedId(id);
    setStepIndex(0);
    setDoneSteps(new Set());
  }

  useWakeLock();

  const steps = recipe?.steps ?? [];
  const isLastStep = stepIndex === steps.length - 1;

  const goPrev = () => setStepIndex((current) => Math.max(0, current - 1));
  const goNext = () => {
    if (isLastStep) {
      navigate(`/recipe/${id}`);
      return;
    }
    setStepIndex((current) => Math.min(steps.length - 1, current + 1));
  };

  useEffect(() => {
    if (steps.length === 0) return;
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "ArrowLeft") goPrev();
      if (event.key === "ArrowRight") goNext();
    };
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [steps.length, isLastStep]);

  const toggleDone = (index: number) =>
    setDoneSteps((current) => {
      const next = new Set(current);
      if (next.has(index)) next.delete(index);
      else next.add(index);
      return next;
    });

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
    <Flex vertical style={{ height: "100%", minHeight: "70vh" }}>
      <Flex align="center" justify="space-between" gap={tokens.gap.medium}>
        <Button
          icon={<LeftOutlined />}
          onClick={() => navigate(`/recipe/${id}`)}
        >
          {t("back")}
        </Button>
        <Typography.Title
          level={4}
          style={{ margin: 0, textAlign: "center", flex: 1 }}
          ellipsis
        >
          {recipe.title}
        </Typography.Title>
        <Button
          icon={<UnorderedListOutlined />}
          onClick={() => setIngredientsOpen(true)}
        >
          {t("ingredients")}
        </Button>
      </Flex>

      {steps.length === 0 ? (
        <Flex
          vertical
          align="center"
          justify="center"
          gap={tokens.gap.medium}
          style={{ flex: 1 }}
        >
          <Typography.Text type="secondary">{t("noSteps")}</Typography.Text>
          <Button onClick={() => navigate(`/recipe/${id}`)}>{t("back")}</Button>
        </Flex>
      ) : (
        <>
          <div style={{ padding: `${tokens.padding.medium}px 0` }}>
            <Steps
              type="dot"
              size="small"
              current={stepIndex}
              onChange={setStepIndex}
              items={steps.map((_, index) => ({
                description: `${index + 1}`,
              }))}
            />
          </div>

          <StepView
            step={steps[stepIndex]}
            index={stepIndex}
            total={steps.length}
            done={doneSteps.has(stepIndex)}
            onToggleDone={() => toggleDone(stepIndex)}
          />

          <Flex
            justify="space-between"
            style={{ paddingTop: tokens.padding.medium }}
          >
            <Button onClick={goPrev} disabled={stepIndex === 0}>
              {t("previous")}
            </Button>
            <Button type="primary" onClick={goNext}>
              {isLastStep ? t("finish") : t("next")}
            </Button>
          </Flex>
        </>
      )}

      <Drawer
        title={t("ingredients")}
        open={ingredientsOpen}
        onClose={() => setIngredientsOpen(false)}
        placement="right"
      >
        <IngredientList ingredients={recipe.ingredients} />
      </Drawer>
    </Flex>
  );
};
