import { type User, UserManager, WebStorageStateStore } from "oidc-client-ts";

/**
 * Single OIDC client for Keycloak (Authorization Code Flow with PKCE).
 * Shared by the AuthProvider (login state) and the http client (Bearer token).
 * Values must match keycloak/import/recipemate-realm.json.
 */
export const userManager = new UserManager({
  authority: "http://localhost:8180/realms/recipemate",
  client_id: "recipemate-frontend",
  redirect_uri: `${window.location.origin}/`,
  post_logout_redirect_uri: `${window.location.origin}/`,
  // Session storage: token is gone when the tab closes, not readable by other tabs
  userStore: new WebStorageStateStore({ store: window.sessionStorage }),
  automaticSilentRenew: true,
});

/**
 * State of a login redirect. The redirect_uri is always "/", so the page the user
 * wanted (e.g. a recipe link from the newsletter mail) is passed along and restored afterwards.
 */
export const loginRedirectArgs = () => ({
  state: {
    returnTo:
      window.location.pathname + window.location.search + window.location.hash,
  },
});

const getReturnTo = (user: User | void): string | undefined => {
  const returnTo = (user?.state as { returnTo?: unknown } | undefined)
    ?.returnTo;
  // Only paths of this app, never another origin
  return typeof returnTo === "string" &&
    returnTo.startsWith("/") &&
    !returnTo.startsWith("//")
    ? returnTo
    : undefined;
};

/**
 * Removes the "?code=...&state=..." from the URL after the Keycloak redirect
 * and restores the page the user wanted before the login.
 * The router is created after the login (see AllRoutes), so it starts on the restored URL.
 */
export const onSigninCallback = (user: User | void) => {
  window.history.replaceState(
    {},
    document.title,
    getReturnTo(user) ?? window.location.pathname,
  );
};

const LOGIN_RESTARTED_KEY = "auth.loginRestarted";

/**
 * Clears broken tokens (e.g. after a Keycloak reset) and redirects to the login page.
 * Runs only once until a request succeeds again, to avoid a redirect loop.
 * Returns false if it already ran.
 */
export const restartLogin = async (): Promise<boolean> => {
  if (sessionStorage.getItem(LOGIN_RESTARTED_KEY)) return false;
  sessionStorage.setItem(LOGIN_RESTARTED_KEY, "true");
  await userManager.removeUser();
  await userManager.signinRedirect(loginRedirectArgs());
  return true;
};

/** The token works again, so a later broken login may be restarted again. */
export const markLoginWorking = () => {
  sessionStorage.removeItem(LOGIN_RESTARTED_KEY);
};
