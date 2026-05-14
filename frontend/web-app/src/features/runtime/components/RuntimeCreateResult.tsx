import type { RuntimeRecord } from "../types/runtime";

const panelStyle = {
  borderRadius: 18,
  border: "1px solid #bbf7d0",
  backgroundColor: "#f0fdf4",
  padding: "1rem 1.1rem",
  color: "#14532d",
} as const;

type RuntimeCreateResultProps = {
  record: RuntimeRecord;
};

export function RuntimeCreateResult({ record }: RuntimeCreateResultProps) {
  return (
    <section style={panelStyle} aria-live="polite">
      <strong>Runtime record created.</strong>
      <dl style={{ display: "grid", gap: "0.4rem", margin: "0.7rem 0 0" }}>
        <div>
          <dt style={{ fontWeight: 700 }}>Public ID</dt>
          <dd style={{ margin: 0 }}>{record.publicId}</dd>
        </div>
        <div>
          <dt style={{ fontWeight: 700 }}>Template</dt>
          <dd style={{ margin: 0 }}>
            {record.templateId} v{record.templateVersion}
          </dd>
        </div>
        <div>
          <dt style={{ fontWeight: 700 }}>Status</dt>
          <dd style={{ margin: 0 }}>{record.status}</dd>
        </div>
      </dl>
    </section>
  );
}
