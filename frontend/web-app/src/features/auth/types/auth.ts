export type AuthUser = {
  userId: string;
  email: string;
  displayName: string;
};

export type AuthTokenResponse = {
  accessToken: string;
  tokenType: string;
  user: AuthUser;
};

export type LoginInput = {
  email: string;
  password: string;
};

export type RegisterInput = LoginInput & {
  displayName: string;
};

export type AuthStatus = "loading" | "authenticated" | "unauthenticated";
