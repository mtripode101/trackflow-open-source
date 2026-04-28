import { FormEvent, useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

type ApplicationItem = {
  applicationId: string;
  publicId: string;
  title: string;
  company: string;
  role: string;
  status: string | null;
  createdAt: string;
  updatedAt: string;
};

type CreateApplicationInput = {
  company: string;
  role: string;
  jobLink: string;
  notes: string;
};

type ChangeApplicationStatusInput = {
  applicationId: string;
  targetStatus: string;
};

type ApplicationStatusChange = {
  applicationId: string;
  previousStatus: string | null;
  currentStatus: string;
  changedAt: string;
};

const statusOptions = ["saved", "applied", "interview", "offer", "rejected"];

const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8095";

async function fetchApplications(): Promise<ApplicationItem[]> {
  const response = await fetch(`${apiBaseUrl}/api/v1/job-search/applications`);

  if (!response.ok) {
    throw new Error("Could not load applications.");
  }

  return response.json();
}

async function createApplication(input: CreateApplicationInput): Promise<ApplicationItem> {
  const response = await fetch(`${apiBaseUrl}/api/v1/job-search/applications`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify(input),
  });

  if (!response.ok) {
    throw new Error("Could not create the application.");
  }

  return response.json();
}

async function changeApplicationStatus(
  input: ChangeApplicationStatusInput,
): Promise<ApplicationStatusChange> {
  const response = await fetch(
    `${apiBaseUrl}/api/v1/job-search/applications/${input.applicationId}/status-changes`,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ targetStatus: input.targetStatus }),
    },
  );

  if (!response.ok) {
    throw new Error("Could not change the application status.");
  }

  return response.json();
}

function formatDate(value: string): string {
  return new Intl.DateTimeFormat("en-GB", {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(value));
}

export default function App() {
  const queryClient = useQueryClient();
  const [form, setForm] = useState<CreateApplicationInput>({
    company: "",
    role: "",
    jobLink: "",
    notes: "",
  });
  const [statusDrafts, setStatusDrafts] = useState<Record<string, string>>({});

  const applicationsQuery = useQuery({
    queryKey: ["job-search-applications"],
    queryFn: fetchApplications,
  });

  const createApplicationMutation = useMutation({
    mutationFn: createApplication,
    onSuccess: async () => {
      setForm({
        company: "",
        role: "",
        jobLink: "",
        notes: "",
      });
      await queryClient.invalidateQueries({ queryKey: ["job-search-applications"] });
    },
  });

  const changeStatusMutation = useMutation({
    mutationFn: changeApplicationStatus,
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["job-search-applications"] });
    },
  });

  useEffect(() => {
    if (!applicationsQuery.data) {
      return;
    }

    // Keep the local select values aligned with the latest list returned by the backend.
    setStatusDrafts((current) => {
      const next = { ...current };

      for (const application of applicationsQuery.data) {
        next[application.applicationId] = current[application.applicationId] ?? application.status ?? "";
      }

      return next;
    });
  }, [applicationsQuery.data]);

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    createApplicationMutation.mutate(form);
  }

  function handleStatusChange(applicationId: string) {
    const targetStatus = statusDrafts[applicationId];

    if (!targetStatus) {
      return;
    }

    changeStatusMutation.mutate({ applicationId, targetStatus });
  }

  return (
    <main
      style={{
        fontFamily: "system-ui",
        padding: "2rem",
        maxWidth: 960,
        margin: "0 auto",
        color: "#1f2937",
      }}
    >
      <header style={{ marginBottom: "2rem" }}>
        <p
          style={{
            margin: 0,
            fontSize: "0.85rem",
            fontWeight: 700,
            letterSpacing: "0.08em",
            textTransform: "uppercase",
            color: "#0f766e",
          }}
        >
          TrackFlow MVP
        </p>
        <h1 style={{ margin: "0.35rem 0 0.75rem", fontSize: "2rem" }}>Job Search Applications</h1>
        <p style={{ margin: 0, lineHeight: 1.6, maxWidth: 700 }}>
          This MVP screen now covers the first visible loop and the first Sprint 2 action: load
          applications, create a new one, and update its status from the frontend.
        </p>
      </header>

      <section
        style={{
          border: "1px solid #d1d5db",
          borderRadius: 16,
          padding: "1.25rem",
          backgroundColor: "#f8fafc",
          marginBottom: "1.5rem",
        }}
      >
        <h2 style={{ marginTop: 0, fontSize: "1.15rem" }}>Create Application</h2>
        <form
          onSubmit={handleSubmit}
          style={{
            display: "grid",
            gap: "0.9rem",
          }}
        >
          <label style={{ display: "grid", gap: "0.35rem" }}>
            <span>Company</span>
            <input
              required
              value={form.company}
              onChange={(event) => setForm((current) => ({ ...current, company: event.target.value }))}
              style={inputStyle}
            />
          </label>

          <label style={{ display: "grid", gap: "0.35rem" }}>
            <span>Role</span>
            <input
              required
              value={form.role}
              onChange={(event) => setForm((current) => ({ ...current, role: event.target.value }))}
              style={inputStyle}
            />
          </label>

          <label style={{ display: "grid", gap: "0.35rem" }}>
            <span>Job Link</span>
            <input
              value={form.jobLink}
              onChange={(event) => setForm((current) => ({ ...current, jobLink: event.target.value }))}
              style={inputStyle}
            />
          </label>

          <label style={{ display: "grid", gap: "0.35rem" }}>
            <span>Notes</span>
            <textarea
              value={form.notes}
              onChange={(event) => setForm((current) => ({ ...current, notes: event.target.value }))}
              rows={4}
              style={{ ...inputStyle, resize: "vertical" }}
            />
          </label>

          <div style={{ display: "flex", alignItems: "center", gap: "0.75rem", flexWrap: "wrap" }}>
            <button
              type="submit"
              disabled={createApplicationMutation.isPending}
              style={{
                border: "none",
                borderRadius: 10,
                padding: "0.8rem 1.15rem",
                backgroundColor: "#0f766e",
                color: "#ffffff",
                fontWeight: 700,
                cursor: createApplicationMutation.isPending ? "wait" : "pointer",
              }}
            >
              {createApplicationMutation.isPending ? "Creating..." : "Create Application"}
            </button>

            {createApplicationMutation.isError ? (
              <span style={{ color: "#b91c1c" }}>
                {(createApplicationMutation.error as Error).message}
              </span>
            ) : null}

            {createApplicationMutation.isSuccess ? (
              <span style={{ color: "#0f766e" }}>Application created and list refreshed.</span>
            ) : null}
          </div>
        </form>
      </section>

      <section>
        <div
          style={{
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            gap: "1rem",
            marginBottom: "1rem",
          }}
        >
          <h2 style={{ margin: 0, fontSize: "1.15rem" }}>Applications</h2>
          <button
            type="button"
            onClick={() => applicationsQuery.refetch()}
            disabled={applicationsQuery.isFetching}
            style={{
              border: "1px solid #cbd5e1",
              borderRadius: 10,
              padding: "0.65rem 0.95rem",
              backgroundColor: "#ffffff",
              cursor: applicationsQuery.isFetching ? "wait" : "pointer",
            }}
          >
            {applicationsQuery.isFetching ? "Refreshing..." : "Refresh"}
          </button>
        </div>

        {applicationsQuery.isLoading ? (
          <div style={panelStyle}>Loading applications...</div>
        ) : null}

        {applicationsQuery.isError ? (
          <div style={{ ...panelStyle, color: "#b91c1c" }}>
            {(applicationsQuery.error as Error).message}
          </div>
        ) : null}

        {applicationsQuery.isSuccess && applicationsQuery.data.length === 0 ? (
          <div style={panelStyle}>
            No applications yet. Create the first one from the form above.
          </div>
        ) : null}

        {applicationsQuery.isSuccess && applicationsQuery.data.length > 0 ? (
          <div style={{ display: "grid", gap: "0.9rem" }}>
            {applicationsQuery.data.map((application) => (
              <article
                key={application.applicationId}
                style={{
                  border: "1px solid #d1d5db",
                  borderRadius: 16,
                  padding: "1rem 1.1rem",
                  backgroundColor: "#ffffff",
                  boxShadow: "0 8px 30px rgba(15, 23, 42, 0.05)",
                }}
              >
                <div
                  style={{
                    display: "flex",
                    justifyContent: "space-between",
                    gap: "1rem",
                    flexWrap: "wrap",
                    marginBottom: "0.4rem",
                  }}
                >
                  <strong style={{ fontSize: "1rem" }}>{application.company}</strong>
                  <span
                    style={{
                      display: "inline-flex",
                      alignItems: "center",
                      borderRadius: 999,
                      padding: "0.2rem 0.65rem",
                      backgroundColor: "#dcfce7",
                      color: "#166534",
                      fontSize: "0.85rem",
                      fontWeight: 700,
                      textTransform: "capitalize",
                    }}
                  >
                    {application.status ?? "No status"}
                  </span>
                </div>

                <p style={{ margin: "0 0 0.35rem", fontWeight: 600 }}>{application.role}</p>
                <p style={{ margin: "0 0 0.35rem", color: "#475569" }}>{application.publicId}</p>
                <p style={{ margin: 0, color: "#64748b", fontSize: "0.9rem" }}>
                  Created: {formatDate(application.createdAt)}
                </p>

                <div
                  style={{
                    display: "flex",
                    alignItems: "center",
                    gap: "0.75rem",
                    flexWrap: "wrap",
                    marginTop: "0.85rem",
                  }}
                >
                  <label style={{ display: "grid", gap: "0.3rem", minWidth: 180 }}>
                    <span style={{ fontSize: "0.9rem", color: "#475569" }}>Change status</span>
                    <select
                      value={statusDrafts[application.applicationId] ?? application.status ?? ""}
                      onChange={(event) =>
                        setStatusDrafts((current) => ({
                          ...current,
                          [application.applicationId]: event.target.value,
                        }))
                      }
                      style={inputStyle}
                    >
                      <option value="" disabled>
                        Select status
                      </option>
                      {statusOptions.map((status) => (
                        <option key={status} value={status}>
                          {status}
                        </option>
                      ))}
                    </select>
                  </label>

                  <button
                    type="button"
                    onClick={() => handleStatusChange(application.applicationId)}
                    disabled={
                      changeStatusMutation.isPending ||
                      !statusDrafts[application.applicationId] ||
                      statusDrafts[application.applicationId] === (application.status ?? "")
                    }
                    style={{
                      border: "none",
                      borderRadius: 10,
                      padding: "0.75rem 1rem",
                      backgroundColor: "#0f766e",
                      color: "#ffffff",
                      fontWeight: 700,
                      cursor: changeStatusMutation.isPending ? "wait" : "pointer",
                    }}
                  >
                    {changeStatusMutation.isPending &&
                    changeStatusMutation.variables?.applicationId === application.applicationId
                      ? "Updating..."
                      : "Update status"}
                  </button>
                </div>
              </article>
            ))}
          </div>
        ) : null}

        {changeStatusMutation.isError ? (
          <div style={{ ...panelStyle, color: "#b91c1c", marginTop: "1rem" }}>
            {(changeStatusMutation.error as Error).message}
          </div>
        ) : null}

        {changeStatusMutation.isSuccess ? (
          <div style={{ ...panelStyle, color: "#0f766e", marginTop: "1rem" }}>
            Status updated to {changeStatusMutation.data.currentStatus}.
          </div>
        ) : null}
      </section>
    </main>
  );
}

const inputStyle = {
  width: "100%",
  border: "1px solid #cbd5e1",
  borderRadius: 10,
  padding: "0.75rem 0.85rem",
  font: "inherit",
  boxSizing: "border-box" as const,
  backgroundColor: "#ffffff",
};

const panelStyle = {
  border: "1px dashed #cbd5e1",
  borderRadius: 16,
  padding: "1rem 1.1rem",
  backgroundColor: "#ffffff",
};
