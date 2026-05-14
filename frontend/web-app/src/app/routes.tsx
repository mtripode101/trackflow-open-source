import { Navigate, useLocation, useRoutes } from "react-router-dom";
import { ProtectedRoute } from "./ProtectedRoute";
import { AppShell } from "./AppShell";
import { LoginPage } from "../features/auth/pages/LoginPage";
import { RegisterPage } from "../features/auth/pages/RegisterPage";
import { JobSearchPage } from "../features/job-search/pages/JobSearchPage";
import { RuntimeFormPage } from "../features/runtime/pages/RuntimeFormPage";
import { RuntimeRecordDetailPage } from "../features/runtime/pages/RuntimeRecordDetailPage";
import { RuntimeRecordListPage } from "../features/runtime/pages/RuntimeRecordListPage";
import { TemplateDetailPage } from "../features/templates/pages/TemplateDetailPage";
import { TemplateEditorPage } from "../features/templates/pages/TemplateEditorPage";
import { TemplateListPage } from "../features/templates/pages/TemplateListPage";
import { useAuth } from "../shared/auth/useAuth";

function RootRedirect() {
  const { status } = useAuth();

  if (status === "loading") {
    return (
      <main
        style={{
          minHeight: "100vh",
          display: "grid",
          placeItems: "center",
          fontFamily: "system-ui",
        }}
      >
        Restoring your session...
      </main>
    );
  }

  return <Navigate to={status === "authenticated" ? "/app/job-search" : "/login"} replace />;
}

function PublicOnlyRedirect({ children }: { children: React.ReactNode }) {
  const location = useLocation();
  const { status } = useAuth();
  const fromPath =
    (location.state as { from?: { pathname?: string } } | null)?.from?.pathname ??
    "/app/job-search";

  if (status === "loading") {
    return (
      <main
        style={{
          minHeight: "100vh",
          display: "grid",
          placeItems: "center",
          fontFamily: "system-ui",
        }}
      >
        Restoring your session...
      </main>
    );
  }

  if (status === "authenticated") {
    return <Navigate to={fromPath} replace />;
  }

  return <>{children}</>;
}

export function AppRoutes() {
  return useRoutes([
    {
      path: "/",
      element: <RootRedirect />,
    },
    {
      path: "/login",
      element: (
        <PublicOnlyRedirect>
          <LoginPage />
        </PublicOnlyRedirect>
      ),
    },
    {
      path: "/register",
      element: (
        <PublicOnlyRedirect>
          <RegisterPage />
        </PublicOnlyRedirect>
      ),
    },
    {
      path: "/app",
      element: <ProtectedRoute />,
      children: [
        {
          element: <AppShell />,
          children: [
            {
              index: true,
              element: <Navigate to="/app/job-search" replace />,
            },
            {
              path: "job-search",
              element: <JobSearchPage />,
            },
            {
              path: "templates",
              element: <TemplateListPage />,
            },
            {
              path: "templates/new",
              element: <TemplateEditorPage />,
            },
            {
              path: "templates/:templateId",
              element: <TemplateDetailPage />,
            },
            {
              path: "templates/:templateId/edit",
              element: <TemplateEditorPage />,
            },
            {
              path: "runtime/templates/:templateId",
              element: <RuntimeRecordListPage />,
            },
            {
              path: "runtime/templates/:templateId/records/:publicId",
              element: <RuntimeRecordDetailPage />,
            },
            {
              path: "runtime/templates/:templateId/create",
              element: <RuntimeFormPage />,
            },
          ],
        },
      ],
    },
    {
      path: "*",
      element: <Navigate to="/" replace />,
    },
  ]);
}
