import { Link, useLocation, useNavigate } from "react-router-dom";
import { useState } from "react";
import { AuthForm } from "../components/AuthForm";
import { useAuth } from "../../../shared/auth/useAuth";

export function LoginPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const { login } = useAuth();
  const [errorMessage, setErrorMessage] = useState<string>();
  const [isSubmitting, setIsSubmitting] = useState(false);

  const fromPath =
    (location.state as { from?: { pathname?: string } } | null)?.from?.pathname ??
    "/app/job-search";

  async function handleSubmit(values: { email: string; password: string }) {
    setErrorMessage(undefined);
    setIsSubmitting(true);

    try {
      await login(values);
      navigate(fromPath, { replace: true });
    } catch (error) {
      setErrorMessage((error as Error).message);
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <main style={pageStyle}>
      <div style={{ display: "grid", gap: "1.1rem", justifyItems: "center" }}>
        <AuthForm
          mode="login"
          title="Welcome back"
          description="Sign in to restore your personal TrackFlow runtime and continue with Job Search."
          submitLabel="Login"
          isSubmitting={isSubmitting}
          errorMessage={errorMessage}
          onSubmit={handleSubmit}
        />
        <p style={{ margin: 0, color: "#475569", fontFamily: "system-ui" }}>
          Need an account?{" "}
          <Link to="/register" style={{ color: "#0f766e", fontWeight: 700 }}>
            Register
          </Link>
        </p>
      </div>
    </main>
  );
}

const pageStyle = {
  minHeight: "100vh",
  display: "grid",
  placeItems: "center",
  padding: "2rem",
  background:
    "radial-gradient(circle at top, rgba(191,219,254,0.6) 0%, rgba(255,255,255,1) 45%)",
} satisfies React.CSSProperties;
