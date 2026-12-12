import { HttpError } from "#/api/HttpError.ts";
import {
  markLoginWorking,
  restartLogin,
  userManager,
} from "#/auth/userManager.ts";
import type { HttpClient } from "#/generated/interface-api.ts";

/** Keycloak access token of the logged-in user as Bearer header. */
const authHeader = async (): Promise<Record<string, string>> => {
  const user = await userManager.getUser();
  return user ? { Authorization: `Bearer ${user.access_token}` } : {};
};

type QueryParams = Record<string, unknown> | undefined;

const buildQueryString = (queryParams: QueryParams): string => {
  const definedParams = Object.entries(queryParams ?? {})
    .filter(([, value]) => value != null)
    .map(([key, value]) => [key, String(value)]);

  const encoded = new URLSearchParams(definedParams).toString();
  return encoded ? `?${encoded}` : "";
};

const jsonBody = (data: unknown): RequestInit => {
  if (data === undefined) return {};

  return {
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  };
};

const getMediaType = (response: Response): string => {
  // Strip endings like "; charset=UTF-8".
  return response.headers.get("Content-Type")?.split(";")[0] ?? "";
};

const RESPONSE_PARSERS: Partial<Record<string, (text: string) => unknown>> = {
  "application/json": JSON.parse,
};

export const fetchHttpClient: HttpClient = {
  async request({ method, url, queryParams, data }) {
    const requestUrl = `/${url}${buildQueryString(queryParams)}`;
    const body = jsonBody(data);
    const response = await fetch(requestUrl, {
      method,
      ...body,
      headers: { ...body.headers, ...(await authHeader()) },
    });

    // Token not accepted by the backend (e.g. signed by a reset Keycloak)
    if (response.status === 401) {
      await restartLogin();
    }

    if (!response.ok) {
      throw new HttpError(
        `${method} ${url} failed with status ${response.status}`,
        response.status,
      );
    }

    markLoginWorking();

    const responseText = await response.text();
    if (!responseText) return undefined as never;

    const parse = RESPONSE_PARSERS[getMediaType(response)];
    if (parse) return parse(responseText) as never;

    // Return unknown media types as plain text
    return responseText as never;
  },
};
