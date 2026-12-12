import { Button, Flex, Result, Spin } from "antd";
import { type ReactNode, useEffect, useState } from "react";
import { hasAuthParams, useAuth } from "react-oidc-context";

import {
  loginRedirectArgs,
  markLoginWorking,
  restartLogin,
} from "#/auth/userManager.ts";

/**
 * Renders the app only for logged-in users.
 * Not logged in: redirects to the Keycloak login page (also offers registration).
 * Broken login (e.g. "Invalid refresh token" after a Keycloak reset):
 * clears the tokens and redirects to the login page once.
 */
export const AuthGate = ({ children }: { children: ReactNode }) => {
  const auth = useAuth();
  // Only show the error if restarting the login did not help
  const [showError, setShowError] = useState(false);

  const mustLogin =
    !auth.isAuthenticated &&
    !auth.isLoading &&
    !auth.activeNavigator &&
    !auth.error &&
    !hasAuthParams();

  useEffect(() => {
    if (mustLogin) void auth.signinRedirect(loginRedirectArgs());
  }, [mustLogin, auth]);

  useEffect(() => {
    if (!auth.error) return;
    void restartLogin().then((restarted) => setShowError(!restarted));
  }, [auth.error]);

  if (auth.error && showError) {
    return (
      <Result
        status="error"
        title={auth.error.message}
        extra={
          <Button
            type="primary"
            onClick={() => {
              markLoginWorking();
              void restartLogin();
            }}
          >
            Erneut anmelden
          </Button>
        }
      />
    );
  }

  if (!auth.isAuthenticated || auth.error) {
    return (
      <Flex justify="center" align="center" style={{ minHeight: "100dvh" }}>
        <Spin size="large" />
      </Flex>
    );
  }

  return children;
};
