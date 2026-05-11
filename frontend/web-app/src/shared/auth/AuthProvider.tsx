import { ReactNode, createContext, useEffect, useState } from "react";
import { loginUser, registerUser, fetchCurrentUser } from "../../features/auth/api/auth-api";
import type { AuthStatus, AuthUser, LoginInput, RegisterInput } from "../../features/auth/types/auth";
import { setAccessToken, setUnauthorizedHandler } from "../api/http-client";
import { queryClient } from "../../app/query-client";

const AUTH_STORAGE_KEY = "trackflow.auth.session";

export type AuthContextValue = {
  status: AuthStatus;
  user: AuthUser | null;
  token: string | null;
  login: (input: LoginInput) => Promise<void>;
  register: (input: RegisterInput) => Promise<void>;
  logout: () => void;
};

export const AuthContext = createContext<AuthContextValue | null>(null);

type StoredSession = {
  token: string;
  user: AuthUser;
};

export function AuthProvider({ children }: { children: ReactNode }) {
  const [status, setStatus] = useState<AuthStatus>("loading");
  const [user, setUser] = useState<AuthUser | null>(null);
  const [token, setToken] = useState<string | null>(null);

  useEffect(() => {
    const storedSession = readStoredSession();

    if (!storedSession) {
      setStatus("unauthenticated");
      return;
    }

    setAccessToken(storedSession.token);
    setToken(storedSession.token);
    setUser(storedSession.user);
    const storedToken = storedSession.token;

    let isActive = true;

    async function restoreSession() {
      try {
        const restoredUser = await fetchCurrentUser();

        if (!isActive) {
          return;
        }

        writeStoredSession(storedToken, restoredUser);
        setUser(restoredUser);
        setStatus("authenticated");
      } catch {
        if (!isActive) {
          return;
        }

        clearSession();
      }
    }

    void restoreSession();

    return () => {
      isActive = false;
    };
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(() => {
      clearSession();
    });

    return () => {
      setUnauthorizedHandler(null);
    };
  }, []);

  async function login(input: LoginInput) {
    const response = await loginUser(input);
    applySession(response.accessToken, response.user);
  }

  async function register(input: RegisterInput) {
    const response = await registerUser(input);
    applySession(response.accessToken, response.user);
  }

  function logout() {
    clearSession();
  }

  function applySession(nextToken: string, nextUser: AuthUser) {
    setAccessToken(nextToken);
    setToken(nextToken);
    setUser(nextUser);
    setStatus("authenticated");
    writeStoredSession(nextToken, nextUser);
    queryClient.clear();
  }

  function clearSession() {
    setAccessToken(null);
    setToken(null);
    setUser(null);
    setStatus("unauthenticated");
    localStorage.removeItem(AUTH_STORAGE_KEY);
    queryClient.clear();
  }

  return (
    <AuthContext.Provider
      value={{
        status,
        user,
        token,
        login,
        register,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

function readStoredSession(): StoredSession | null {
  const raw = localStorage.getItem(AUTH_STORAGE_KEY);

  if (!raw) {
    return null;
  }

  try {
    return JSON.parse(raw) as StoredSession;
  } catch {
    localStorage.removeItem(AUTH_STORAGE_KEY);
    return null;
  }
}

function writeStoredSession(nextToken: string, nextUser: AuthUser) {
  localStorage.setItem(
    AUTH_STORAGE_KEY,
    JSON.stringify({
      token: nextToken,
      user: nextUser,
    } satisfies StoredSession),
  );
}
