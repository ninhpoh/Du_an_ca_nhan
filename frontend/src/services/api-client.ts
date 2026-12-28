export interface ApiFieldIssue {
  field: string;
  issue: string;
}

export interface ApiErrorPayload {
  code: string;
  message: string;
  details: ApiFieldIssue[];
  traceId: string;
}

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly details: ApiFieldIssue[];
  readonly traceId?: string;

  constructor(status: number, payload: ApiErrorPayload) {
    super(payload.message);
    this.name = "ApiError";
    this.status = status;
    this.code = payload.code;
    this.details = payload.details ?? [];
    this.traceId = payload.traceId;
  }
}

export interface RequestOptions extends Omit<RequestInit, "body" | "method"> {
  skipAuth?: boolean;
  timeoutMs?: number;
  _retried?: boolean;
}

interface RefreshResponse {
  accessToken: string;
  refreshToken?: string;
}

const ACCESS_TOKEN_KEY = "travel_access_token";
const REFRESH_TOKEN_KEY = "travel_refresh_token";
const DEFAULT_TIMEOUT_MS = 15_000;

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? "").replace(/\/+$/, "");

let unauthorizedHandlers: Array<() => void> = [];
let refreshPromise: Promise<string> | null = null;

export const tokenStorage = {
  getAccessToken(): string | null {
    return localStorage.getItem(ACCESS_TOKEN_KEY);
  },
  getRefreshToken(): string | null {
    return localStorage.getItem(REFRESH_TOKEN_KEY);
  },
  setTokens(accessToken: string, refreshToken: string): void {
    localStorage.setItem(ACCESS_TOKEN_KEY, accessToken);
    localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken);
  },
  clearTokens(): void {
    localStorage.removeItem(ACCESS_TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
  },
};

export function registerUnauthorizedHandler(handler: () => void): () => void {
  unauthorizedHandlers.push(handler);
  return () => {
    unauthorizedHandlers = unauthorizedHandlers.filter((h) => h !== handler);
  };
}

function notifyUnauthorized(): void {
  tokenStorage.clearTokens();
  for (const handler of unauthorizedHandlers) {
    handler();
  }
  if (typeof window !== "undefined") {
    window.dispatchEvent(new CustomEvent("auth:unauthorized"));
  }
}

function buildUrl(path: string): string {
  const normalizedPath = path.startsWith("/") ? path : `/${path}`;
  return `${API_BASE_URL}${normalizedPath}`;
}

function isApiErrorPayload(data: unknown): data is ApiErrorPayload {
  if (typeof data !== "object" || data === null) {
    return false;
  }
  const candidate = data as Record<string, unknown>;
  return (
    typeof candidate.code === "string" &&
    typeof candidate.message === "string"
  );
}

async function parseErrorResponse(response: Response): Promise<ApiError> {
  try {
    const data: unknown = await response.json();
    if (isApiErrorPayload(data)) {
      return new ApiError(response.status, {
        code: data.code,
        message: data.message,
        details: Array.isArray(data.details) ? data.details : [],
        traceId: typeof data.traceId === "string" ? data.traceId : "",
      });
    }
  } catch {
    // Response body is not valid JSON (e.g. 502/504 gateway error)
  }

  return new ApiError(response.status, {
    code: "ERR-UNKNOWN",
    message: "Đã xảy ra lỗi không xác định",
    details: [],
    traceId: "",
  });
}

async function fetchWithTimeout(
  url: string,
  init: RequestInit,
  timeoutMs: number
): Promise<Response> {
  const controller = new AbortController();
  const timeoutId = globalThis.setTimeout(() => controller.abort(), timeoutMs);

  const externalSignal = init.signal;
  if (externalSignal) {
    if (externalSignal.aborted) {
      controller.abort();
    } else {
      externalSignal.addEventListener("abort", () => controller.abort(), { once: true });
    }
  }

  try {
    return await fetch(url, { ...init, signal: controller.signal });
  } catch (error) {
    if (error instanceof DOMException && error.name === "AbortError") {
      throw new ApiError(0, {
        code: "ERR-TIMEOUT",
        message: "Yêu cầu quá thời gian chờ, vui lòng thử lại",
        details: [],
        traceId: "",
      });
    }
    throw new ApiError(0, {
      code: "ERR-NETWORK",
      message: "Không thể kết nối tới máy chủ",
      details: [],
      traceId: "",
    });
  } finally {
    globalThis.clearTimeout(timeoutId);
  }
}

async function refreshAccessToken(): Promise<string> {
  if (refreshPromise) {
    return refreshPromise;
  }

  const refreshToken = tokenStorage.getRefreshToken();
  if (!refreshToken) {
    throw new ApiError(401, {
      code: "ERR-004",
      message: "Phiên đăng nhập đã hết hạn",
      details: [],
      traceId: "",
    });
  }

  refreshPromise = (async () => {
    const response = await fetchWithTimeout(
      buildUrl("/api/auth/refresh"),
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ refreshToken }),
      },
      DEFAULT_TIMEOUT_MS
    );

    if (!response.ok) {
      throw await parseErrorResponse(response);
    }

    const data = (await response.json()) as RefreshResponse;
    if (!data?.accessToken) {
      throw new ApiError(401, {
        code: "ERR-004",
        message: "Phiên đăng nhập đã hết hạn",
        details: [],
        traceId: "",
      });
    }

    tokenStorage.setTokens(data.accessToken, data.refreshToken ?? refreshToken);
    return data.accessToken;
  })();

  try {
    return await refreshPromise;
  } finally {
    refreshPromise = null;
  }
}

async function request<T>(
  method: string,
  path: string,
  body?: unknown,
  options: RequestOptions = {}
): Promise<T> {
  const { skipAuth = false, timeoutMs = DEFAULT_TIMEOUT_MS, _retried = false, headers: customHeaders, ...rest } = options;

  const headers = new Headers(customHeaders);
  if (!skipAuth) {
    const accessToken = tokenStorage.getAccessToken();
    if (accessToken) {
      headers.set("Authorization", `Bearer ${accessToken}`);
    }
  }

  let serializedBody: BodyInit | undefined;
  if (body !== undefined && body !== null) {
    if (body instanceof FormData) {
      serializedBody = body;
    } else {
      if (!headers.has("Content-Type")) {
        headers.set("Content-Type", "application/json");
      }
      serializedBody = typeof body === "string" ? body : JSON.stringify(body);
    }
  }

  const response = await fetchWithTimeout(
    buildUrl(path),
    {
      ...rest,
      method,
      headers,
      body: serializedBody,
    },
    timeoutMs
  );

  if (response.status === 401 && !skipAuth && !_retried) {
    const refreshToken = tokenStorage.getRefreshToken();
    if (!refreshToken) {
      const apiError = await parseErrorResponse(response);
      notifyUnauthorized();
      throw apiError;
    }

    try {
      await refreshAccessToken();
    } catch (refreshError) {
      notifyUnauthorized();
      throw refreshError;
    }

    return request<T>(method, path, body, { ...options, _retried: true });
  }

  if (!response.ok) {
    const apiError = await parseErrorResponse(response);
    if (response.status === 401 && !skipAuth) {
      notifyUnauthorized();
    }
    throw apiError;
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}

export const apiClient = {
  get<T>(path: string, options?: RequestOptions): Promise<T> {
    return request<T>("GET", path, undefined, options);
  },
  post<T>(path: string, body?: unknown, options?: RequestOptions): Promise<T> {
    return request<T>("POST", path, body, options);
  },
  put<T>(path: string, body?: unknown, options?: RequestOptions): Promise<T> {
    return request<T>("PUT", path, body, options);
  },
  patch<T>(path: string, body?: unknown, options?: RequestOptions): Promise<T> {
    return request<T>("PATCH", path, body, options);
  },
  delete<T>(path: string, options?: RequestOptions): Promise<T> {
    return request<T>("DELETE", path, undefined, options);
  },
};
