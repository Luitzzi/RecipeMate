import "#/i18n/i18n.ts";

import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { AuthProvider } from "react-oidc-context";

import { ApiProvider } from "./api/ApiProvider.tsx";
import { fetchHttpClient } from "./api/httpClient.ts";
import App from "./App.tsx";
import { AuthGate } from "./auth/AuthGate.tsx";
import { onSigninCallback, userManager } from "./auth/userManager.ts";

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <AuthProvider userManager={userManager} onSigninCallback={onSigninCallback}>
      <AuthGate>
        <ApiProvider httpClient={fetchHttpClient}>
          <App />
        </ApiProvider>
      </AuthGate>
    </AuthProvider>
  </StrictMode>,
);
