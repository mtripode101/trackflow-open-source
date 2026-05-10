import { Link, useNavigate } from "react-router-dom";
import { useState } from "react";
import { AuthForm } from "../components/AuthForm";
import { useAuth } from "../../../shared/auth/useAuth";

export function RegisterPage() {
  const navigate = useNavigate();
  const { register } = useAuth();
  const [errorMessage, setErrorMessage] = useState<string>();
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(values: { email: string; password: string; displayName: string }) {
    setErrorMessage(undefined);
    setIsSubmitting(true);

    try {
      await register(values);
      navigate("/app/job-search", { replace: true });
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
          mode="register"
          title="Create your account"
          description="Register a personal TrackFlow user so Job Search runs inside your own runtime scope."
          submitLabel="Register"
          isSubmitting={isSubmitting}
          errorMessage={errorMessage}
          onSubmit={handleSubmit}
        />
        <p style={{ margin: 0, color: "#475569", fontFamily: "system-ui" }}>
          Already registered?{" "}
          <Link to="/login" style={{ color: "#0f766e", fontWeight: 700 }}>
            Login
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
    "radial-gradient(circle at top, rgba(209,250,229,0.75) 0%, rgba(255,255,255,1) 45%)",
} satisfies React.CSSProperties;
