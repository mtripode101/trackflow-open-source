import { MemoryRouter, Route, Routes } from "react-router-dom";
import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, test, vi } from "vitest";
import { ProtectedRoute } from "./ProtectedRoute";

const useAuthMock = vi.fn();

vi.mock("../shared/auth/useAuth", () => ({
  useAuth: () => useAuthMock(),
}));

describe("ProtectedRoute", () => {
  beforeEach(() => {
    useAuthMock.mockReset();
  });

  test("redirects unauthenticated user to login", () => {
    useAuthMock.mockReturnValue({
      status: "unauthenticated",
      user: null,
      token: null,
    });

    render(
      <MemoryRouter initialEntries={["/app/job-search"]}>
        <Routes>
          <Route element={<ProtectedRoute />}>
            <Route path="/app/job-search" element={<div>Protected content</div>} />
          </Route>
          <Route path="/login" element={<div>Login screen</div>} />
        </Routes>
      </MemoryRouter>,
    );

    expect(screen.getByText("Login screen")).toBeInTheDocument();
  });

  test("renders authenticated route content", () => {
    useAuthMock.mockReturnValue({
      status: "authenticated",
      user: { userId: "user-001", email: "alice@example.com", displayName: "Alice" },
      token: "token-123",
    });

    render(
      <MemoryRouter initialEntries={["/app/job-search"]}>
        <Routes>
          <Route element={<ProtectedRoute />}>
            <Route path="/app/job-search" element={<div>Protected content</div>} />
          </Route>
          <Route path="/login" element={<div>Login screen</div>} />
        </Routes>
      </MemoryRouter>,
    );

    expect(screen.getByText("Protected content")).toBeInTheDocument();
  });
});
