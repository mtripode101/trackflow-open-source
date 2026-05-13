import { apiFetch, readJson } from "../../../shared/api/http-client";
import type {
  TemplateDraft,
  TemplateDraftInput,
  TemplatePublicationResult,
  TemplateValidationResult,
} from "../types/template-admin";

export async function createTemplateDraft(input: TemplateDraftInput): Promise<TemplateDraft> {
  const response = await apiFetch("/api/v1/template-admin/templates/drafts", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify(input),
  });

  return readJson<TemplateDraft>(response, "Could not create the template draft.");
}

export async function fetchTemplateDraft(templateId: string): Promise<TemplateDraft> {
  const response = await apiFetch(`/api/v1/template-admin/templates/${templateId}/draft`);
  return readJson<TemplateDraft>(response, "Could not load the template draft.");
}

export async function updateTemplateDraft(
  templateId: string,
  input: TemplateDraftInput,
): Promise<TemplateDraft> {
  const response = await apiFetch(`/api/v1/template-admin/templates/${templateId}/draft`, {
    method: "PUT",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify(input),
  });

  return readJson<TemplateDraft>(response, "Could not save the template draft.");
}

export async function validateTemplateDraft(templateId: string): Promise<TemplateValidationResult> {
  const response = await apiFetch(`/api/v1/template-admin/templates/${templateId}/validate`, {
    method: "POST",
  });

  return readJson<TemplateValidationResult>(response, "Could not validate the template draft.");
}

export async function publishTemplateDraft(templateId: string): Promise<TemplatePublicationResult> {
  const response = await apiFetch(`/api/v1/template-admin/templates/${templateId}/publish`, {
    method: "POST",
  });

  if (response.ok || response.status === 400) {
    return response.json() as Promise<TemplatePublicationResult>;
  }

  throw new Error(await response.text() || "Could not publish the template draft.");
}
