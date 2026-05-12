import { apiFetch, readJson } from "../../../shared/api/http-client";
import type { ActiveTemplateSummary } from "../types/template-catalog";

export async function fetchActiveTemplates(): Promise<ActiveTemplateSummary[]> {
  const response = await apiFetch("/api/v1/templates");
  return readJson<ActiveTemplateSummary[]>(response, "Could not load the active templates.");
}
