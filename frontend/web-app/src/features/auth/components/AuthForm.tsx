import { FormEvent, useState } from "react";

type AuthFormProps = {
  mode: "login" | "register";
  title: string;
  description: string;
  submitLabel: string;
  isSubmitting: boolean;
  errorMessage?: string;
  onSubmit: (values: { email: string; password: string; displayName: string }) => Promise<void> | void;
};

export function AuthForm({
  mode,
  title,
  description,
  submitLabel,
  isSubmitting,
  errorMessage,
  onSubmit,
}: AuthFormProps) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [displayName, setDisplayName] = useState("");

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    await onSubmit({
      email,
      password,
      displayName,
    });
  }

  return (
    <section
      style={{
        width: "min(100%, 420px)",
        border: "1px solid #dbeafe",
        borderRadius: 20,
        padding: "1.5rem",
        backgroundColor: "#ffffff",
        boxShadow: "0 24px 80px rgba(15, 23, 42, 0.08)",
      }}
    >
      <header style={{ marginBottom: "1.25rem" }}>
        <p
          style={{
            margin: 0,
            fontSize: "0.8rem",
            fontWeight: 700,
            letterSpacing: "0.08em",
            textTransform: "uppercase",
            color: "#0f766e",
          }}
        >
          TrackFlow
        </p>
        <h1 style={{ margin: "0.35rem 0 0.5rem", fontSize: "1.8rem", color: "#0f172a" }}>{title}</h1>
        <p style={{ margin: 0, color: "#475569", lineHeight: 1.6 }}>{description}</p>
      </header>

      <form onSubmit={handleSubmit} style={{ display: "grid", gap: "1rem" }}>
        {mode === "register" ? (
          <label style={{ display: "grid", gap: "0.45rem", color: "#0f172a", fontWeight: 600 }}>
            Display name
            <input
              value={displayName}
              onChange={(event) => setDisplayName(event.target.value)}
              placeholder="Mica"
              autoComplete="name"
              required
              style={inputStyle}
            />
          </label>
        ) : null}

        <label style={{ display: "grid", gap: "0.45rem", color: "#0f172a", fontWeight: 600 }}>
          Email
          <input
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            placeholder="you@example.com"
            autoComplete="email"
            required
            style={inputStyle}
          />
        </label>

        <label style={{ display: "grid", gap: "0.45rem", color: "#0f172a", fontWeight: 600 }}>
          Password
          <input
            type="password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            placeholder="Enter your password"
            autoComplete={mode === "login" ? "current-password" : "new-password"}
            required
            style={inputStyle}
          />
        </label>

        {errorMessage ? (
          <div
            role="alert"
            style={{
              borderRadius: 12,
              padding: "0.75rem 0.9rem",
              backgroundColor: "#fef2f2",
              color: "#b91c1c",
            }}
          >
            {errorMessage}
          </div>
        ) : null}

        <button
          type="submit"
          disabled={isSubmitting}
          style={{
            border: "none",
            borderRadius: 14,
            padding: "0.9rem 1rem",
            backgroundColor: "#0f766e",
            color: "#ffffff",
            fontWeight: 700,
            cursor: isSubmitting ? "wait" : "pointer",
          }}
        >
          {isSubmitting ? "Working..." : submitLabel}
        </button>
      </form>
    </section>
  );
}

const inputStyle = {
  border: "1px solid #cbd5e1",
  borderRadius: 12,
  padding: "0.8rem 0.9rem",
  font: "inherit",
} satisfies React.CSSProperties;
