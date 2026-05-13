import { apiFetch, readJson } from "../../../shared/api/http-client";
import type { ActiveTemplateSummary, TemplateDetail } from "../types/template-catalog";

export async function fetchActiveTemplates(): Promise<ActiveTemplateSummary[]> {
  const response = await apiFetch("/api/v1/templates");
  return readJson<ActiveTemplateSummary[]>(response, "Could not load the active templates.");
}

export async function fetchTemplateDetail(templateId: string): Promise<TemplateDetail> {
  const response = await apiFetch(`/api/v1/templates/${templateId}`);
  return readJson<TemplateDetail>(response, "Could not load the template detail.");
}
