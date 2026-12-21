import { Language } from "#/generated/interface-api.ts";

export const toApiLanguage = (i18nLanguage?: string): Language =>
  i18nLanguage?.startsWith("en") ? Language.EN : Language.DE;
