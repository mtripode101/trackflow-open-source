import { Link } from "react-router-dom";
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
  listPath?: string;
};

export function RuntimeCreateResult({ record, listPath }: RuntimeCreateResultProps) {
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
      {listPath ? (
        <div style={{ marginTop: "0.85rem" }}>
          <Link
            to={listPath}
            style={{
              display: "inline-flex",
              alignItems: "center",
              borderRadius: 999,
              border: "1px solid #16a34a",
              padding: "0.55rem 0.85rem",
              textDecoration: "none",
              color: "#166534",
              fontWeight: 700,
              backgroundColor: "#ffffff",
            }}
          >
            View runtime records
          </Link>
        </div>
      ) : null}
    </section>
  );
}
