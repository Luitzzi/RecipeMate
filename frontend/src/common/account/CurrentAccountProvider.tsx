import { type ReactNode, useMemo, useState } from "react";

import { useApi } from "#/api/apiContext.ts";
import { useFetchOnce } from "#/common/hooks/useFetchOnce.ts";
import type { UserAccountUiDTO } from "#/generated/interface-api.ts";

import { CurrentAccountContext } from "./currentAccountContext.ts";

/** Loads the account once and shares it, so navigation, profile and wizard use one request. */
export const CurrentAccountProvider = ({
  children,
}: {
  children: ReactNode;
}) => {
  const api = useApi();
  const [loadedAccount, fetching, error] = useFetchOnce(() =>
    api.user.getAccount(),
  );
  // useFetch starts with loading=false, so "nothing loaded yet and no error" also counts as loading
  const loading = fetching || (!loadedAccount && !error);
  const [updatedAccount, setAccount] = useState<UserAccountUiDTO>();

  const value = useMemo(
    () => ({ account: updatedAccount ?? loadedAccount, loading, setAccount }),
    [updatedAccount, loadedAccount, loading],
  );

  return (
    <CurrentAccountContext.Provider value={value}>
      {children}
    </CurrentAccountContext.Provider>
  );
};
