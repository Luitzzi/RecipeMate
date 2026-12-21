import { useMemo } from "react";
import { useTranslation } from "react-i18next";

import { UNIT_OPTIONS } from "#/common/enumOptions.ts";
import type { Unit } from "#/generated/interface-api.ts";

/** Localized display labels and formatters for the recipe enums of the backend. */
export const useRecipeFormats = () => {
  const { t, i18n } = useTranslation("enums");

  const amountFormat = useMemo(
    () => new Intl.NumberFormat(i18n.language, { maximumFractionDigits: 2 }),
    [i18n.language],
  );

  const formatAmount = (amount: number | undefined, unit: Unit | undefined) => {
    if (!unit) return amount == null ? "" : amountFormat.format(amount);

    // Without an amount (e.g. "to taste") the singular form is used
    const unitLabel = t(`unit.${unit}`, { count: amount ?? 1 });
    if (amount == null) return unitLabel;
    return `${amountFormat.format(amount)} ${unitLabel}`;
  };

  const formatMinutes = (minutes: number) => t("minutes", { count: minutes });

  const unitOptions = UNIT_OPTIONS.map(({ value }) => ({
    value,
    label: t(`unit.${value}`, { count: 1 }),
  }));

  return { unitOptions, formatAmount, formatMinutes };
};
