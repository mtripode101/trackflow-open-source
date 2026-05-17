type RuntimeOwnershipSummaryProps = {
  owner?: string | null;
  createdBy?: string | null;
};

export function RuntimeOwnershipSummary({ owner, createdBy }: RuntimeOwnershipSummaryProps) {
  const resolvedOwner = formatOwnershipValue(owner ?? createdBy);
  const resolvedCreator = formatOwnershipValue(createdBy);

  return (
    <section
      aria-label="Runtime ownership"
      style={{
        borderRadius: 16,
        border: "1px solid #e2e8f0",
        backgroundColor: "#f8fafc",
        padding: "0.9rem",
      }}
    >
      <div style={{ display: "grid", gap: "0.25rem", marginBottom: "0.75rem" }}>
        <h2 style={{ margin: 0, color: "#0f172a", fontSize: "1rem" }}>Ownership</h2>
        <p style={{ margin: 0, color: "#64748b", fontSize: "0.9rem", lineHeight: 1.5 }}>
          Ownership metadata identifies who created and currently owns this runtime record. It is not a permissions
          model.
        </p>
      </div>

      <dl
        style={{
          margin: 0,
          display: "grid",
          gap: "0.75rem",
          gridTemplateColumns: "repeat(auto-fit, minmax(180px, 1fr))",
        }}
      >
        <div>
          <dt style={{ fontWeight: 700, color: "#475569" }}>Owner</dt>
          <dd style={{ margin: 0, color: "#0f172a" }}>{resolvedOwner}</dd>
        </div>
        <div>
          <dt style={{ fontWeight: 700, color: "#475569" }}>Created By</dt>
          <dd style={{ margin: 0, color: "#0f172a" }}>{resolvedCreator}</dd>
        </div>
      </dl>
    </section>
  );
}

export function formatOwnershipValue(value: string | null | undefined) {
  if (value === undefined || value === null || value.trim() === "") {
    return "Runtime system";
  }

  return value;
}
