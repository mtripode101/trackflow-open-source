import { apiFetch, readJson } from "../../../shared/api/http-client";
import type { CreateRuntimeRecordInput, RuntimeRecord, RuntimeRecordList } from "../types/runtime";

export async function createRuntimeRecord(input: CreateRuntimeRecordInput): Promise<RuntimeRecord> {
  const response = await apiFetch(`/api/v1/runtime/templates/${input.templateId}/records`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      fieldValues: input.fieldValues,
    }),
  });

  return readJson<RuntimeRecord>(response, "Could not create the runtime record.");
}

export async function fetchRuntimeRecords(templateId: string): Promise<RuntimeRecordList> {
  const response = await apiFetch(`/api/v1/runtime/templates/${templateId}/records`);
  return readJson<RuntimeRecordList>(response, "Could not load the runtime records.");
}
