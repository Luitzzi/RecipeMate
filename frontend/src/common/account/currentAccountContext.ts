import { createContext, useContext } from "react";

import type { UserAccountUiDTO } from "#/generated/interface-api.ts";

export type CurrentAccount = {
  /** Undefined while loading or if loading failed. */
  account?: UserAccountUiDTO;
  loading: boolean;
  /** Replaces the account after the backend returned a new state (e.g. onboarding completed). */
  setAccount: (account: UserAccountUiDTO) => void;
};

export const CurrentAccountContext = createContext<CurrentAccount | null>(null);

/** Account of the logged-in user (username, email, admin role, onboarding state). */
export const useCurrentAccount = (): CurrentAccount => {
  const context = useContext(CurrentAccountContext);
  if (!context)
    throw new Error(
      "useCurrentAccount must be used inside <CurrentAccountProvider>",
    );
  return context;
};
