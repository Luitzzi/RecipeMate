import { Button, Flex, Form, Modal, Skeleton, Steps, Typography } from "antd";
import { useState } from "react";
import { useTranslation } from "react-i18next";

import { useApi } from "#/api/apiContext.ts";
import mateHead from "#/assets/mate/mate_head.webp";
import { useCurrentAccount } from "#/common/account/currentAccountContext.ts";
import { useNotification } from "#/common/hooks/useNotification.tsx";
import type { UserAccountUiDTO } from "#/generated/interface-api.ts";
import {
  AllergensField,
  CookingSkillField,
  CuisinesField,
  DietField,
  DislikedIngredientsField,
} from "#/page/profile/components/PreferenceFields.tsx";
import { usePreferences } from "#/page/profile/hooks/usePreferences.ts";
import type { PreferencesFormValues } from "#/page/profile/utils/preferencesFormUtils.ts";
import { tokens } from "#/theme/tokens.ts";

const LAST_STEP = 2;

/**
 * Short preferences wizard on the first login: three steps, each can be skipped.
 * Shown as long as the backend reports the onboarding as not completed.
 */
export const OnboardingWizard = () => {
  const { account, setAccount } = useCurrentAccount();
  const open = !!account && !account.onboardingCompleted;

  // Mount the content only when needed, so the preferences are not loaded on every page view
  return (
    <Modal
      open={open}
      footer={null}
      closable={false}
      maskClosable={false}
      keyboard={false}
      destroyOnHidden
    >
      {open && <WizardContent onDone={setAccount} />}
    </Modal>
  );
};

type WizardContentProps = {
  onDone: (account: UserAccountUiDTO) => void;
};

const WizardContent = ({ onDone }: WizardContentProps) => {
  const { t } = useTranslation("onboarding");
  const api = useApi();
  const notify = useNotification();
  const [form] = Form.useForm<PreferencesFormValues>();
  const [step, setStep] = useState(0);
  const [finishing, setFinishing] = useState(false);
  const {
    initialValues,
    ingredients,
    ingredientsLoading,
    loading,
    ready,
    save,
  } = usePreferences();

  const complete = async (values?: PreferencesFormValues) => {
    setFinishing(true);
    try {
      if (values && !(await save(values))) return;
      onDone(await api.user.completeOnboarding());
    } catch (error) {
      notify.error({
        title: t("failed"),
        description: (error as Error).message,
      });
    } finally {
      setFinishing(false);
    }
  };

  const next = async () => {
    // Only the fields of the current step are mounted and validated
    await form.validateFields();
    if (step < LAST_STEP) {
      setStep(step + 1);
      return;
    }
    // true: also the values of the steps that are no longer mounted
    await complete(form.getFieldsValue(true) as PreferencesFormValues);
  };

  const steps = [
    {
      title: t("steps.basics.title"),
      description: t("steps.basics.description"),
      content: (
        <>
          <DietField />
          <CookingSkillField />
        </>
      ),
    },
    {
      title: t("steps.taste.title"),
      description: t("steps.taste.description"),
      content: (
        <>
          <CuisinesField />
          <AllergensField />
        </>
      ),
    },
    {
      title: t("steps.dislikes.title"),
      description: t("steps.dislikes.description"),
      content: (
        <DislikedIngredientsField
          ingredients={ingredients}
          loading={ingredientsLoading}
        />
      ),
    },
  ];

  return (
    <Flex vertical gap={tokens.gap.large}>
      <Flex align="center" gap={tokens.gap.medium}>
        <img
          src={mateHead}
          alt=""
          width={tokens.controlHeight.large}
          height={tokens.controlHeight.large}
        />
        <Flex vertical>
          <Typography.Title level={4} style={{ margin: 0 }}>
            {t("title")}
          </Typography.Title>
          <Typography.Text type="secondary">{t("subtitle")}</Typography.Text>
        </Flex>
      </Flex>

      <Steps
        size="small"
        current={step}
        items={steps.map(({ title }) => ({ title }))}
      />

      {loading || !initialValues ? (
        <Skeleton active paragraph={{ rows: 4 }} />
      ) : (
        <Form form={form} layout="vertical" initialValues={initialValues}>
          <Typography.Paragraph type="secondary">
            {steps[step].description}
          </Typography.Paragraph>
          {steps[step].content}
        </Form>
      )}

      <Flex justify="space-between" align="center" wrap gap={tokens.gap.small}>
        <Button
          type="text"
          disabled={finishing}
          onClick={() => void complete()}
        >
          {t("skip")}
        </Button>
        <Flex gap={tokens.gap.small}>
          {step > 0 && (
            <Button disabled={finishing} onClick={() => setStep(step - 1)}>
              {t("back")}
            </Button>
          )}
          <Button
            type="primary"
            loading={finishing}
            // Saving maps the disliked ingredients against the loaded list
            disabled={loading || !ready}
            onClick={() => void next().catch(() => undefined)}
          >
            {step < LAST_STEP ? t("next") : t("finish")}
          </Button>
        </Flex>
      </Flex>
    </Flex>
  );
};
