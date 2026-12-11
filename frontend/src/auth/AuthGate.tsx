import { Flex, Result, Spin } from "antd";
import { type ReactNode, useEffect } from "react";
import { hasAuthParams, useAuth } from "react-oidc-context";

/**
 * Renders the app only for logged-in users.
 * Not logged in: redirects to the Keycloak login page (also offers registration).
 */
export const AuthGate = ({ children }: { children: ReactNode }) => {
  const auth = useAuth();

  const mustLogin =
    !auth.isAuthenticated &&
    !auth.isLoading &&
    !auth.activeNavigator &&
    !auth.error &&
    !hasAuthParams();

  useEffect(() => {
    if (mustLogin) void auth.signinRedirect();
  }, [mustLogin, auth]);

  if (auth.error) {
    return <Result status="error" title={auth.error.message} />;
  }

  if (!auth.isAuthenticated) {
    return (
      <Flex justify="center" align="center" style={{ minHeight: "100dvh" }}>
        <Spin size="large" />
      </Flex>
    );
  }

  return children;
};
