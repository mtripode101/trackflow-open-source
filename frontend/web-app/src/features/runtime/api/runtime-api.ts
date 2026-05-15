import { apiFetch, readJson } from "../../../shared/api/http-client";
import type {
  AddRuntimeNoteInput,
  CreateRuntimeRecordInput,
  ChangeRuntimeRecordStatusInput,
  RuntimeRecord,
  RuntimeRecordDetail,
  RuntimeRecordList,
  RuntimeTimeline,
  RuntimeTimelineItem,
  UpdateRuntimeRecordInput,
} from "../types/runtime";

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

export async function fetchRuntimeRecord(
  templateId: string,
  publicId: string,
): Promise<RuntimeRecordDetail> {
  const response = await apiFetch(`/api/v1/runtime/templates/${templateId}/records/${publicId}`);
  return readJson<RuntimeRecordDetail>(response, "Could not load the runtime record.");
}

export async function changeRuntimeRecordStatus(
  input: ChangeRuntimeRecordStatusInput,
): Promise<RuntimeRecordDetail> {
  const response = await apiFetch(
    `/api/v1/runtime/templates/${input.templateId}/records/${input.publicId}/status`,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        status: input.status,
      }),
    },
  );

  return readJson<RuntimeRecordDetail>(response, "Could not change the runtime record status.");
}

export async function fetchRuntimeTimeline(
  templateId: string,
  publicId: string,
): Promise<RuntimeTimeline> {
  const response = await apiFetch(`/api/v1/runtime/templates/${templateId}/records/${publicId}/timeline`);
  return readJson<RuntimeTimeline>(response, "Could not load the runtime timeline.");
}

export async function addRuntimeNote(input: AddRuntimeNoteInput): Promise<RuntimeTimelineItem> {
  const response = await apiFetch(
    `/api/v1/runtime/templates/${input.templateId}/records/${input.publicId}/notes`,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        note: input.note,
      }),
    },
  );

  return readJson<RuntimeTimelineItem>(response, "Could not add the runtime note.");
}

export async function updateRuntimeRecord(
  input: UpdateRuntimeRecordInput,
): Promise<RuntimeRecordDetail> {
  const response = await apiFetch(
    `/api/v1/runtime/templates/${input.templateId}/records/${input.publicId}`,
    {
      method: "PUT",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        fieldValues: input.fieldValues,
      }),
    },
  );

  return readJson<RuntimeRecordDetail>(response, "Could not update the runtime record.");
}
