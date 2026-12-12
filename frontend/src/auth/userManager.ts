import { UserManager, WebStorageStateStore } from "oidc-client-ts";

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

/** Removes the "?code=...&state=..." from the URL after the Keycloak redirect. */
export const onSigninCallback = () => {
  window.history.replaceState({}, document.title, window.location.pathname);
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
  await userManager.signinRedirect();
  return true;
};

/** The token works again, so a later broken login may be restarted again. */
export const markLoginWorking = () => {
  sessionStorage.removeItem(LOGIN_RESTARTED_KEY);
};
