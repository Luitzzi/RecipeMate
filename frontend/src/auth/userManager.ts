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
