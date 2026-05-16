export type RuntimeFieldValue = string | number;

export type CreateRuntimeRecordInput = {
  templateId: string;
  fieldValues: Record<string, RuntimeFieldValue>;
};

export type RuntimeRecord = {
  publicId: string;
  templateId: string;
  templateVersion: number;
  recordType: string;
  status: string;
  createdBy?: string | null;
  ownedBy?: string | null;
  createdAt: string;
  fieldValues: Record<string, string>;
};

export type RuntimeRecordList = {
  records: RuntimeRecord[];
};

export type RuntimeRecordDetail = RuntimeRecord;

export type ChangeRuntimeRecordStatusInput = {
  templateId: string;
  publicId: string;
  status: string;
};

export type RuntimeTimelineItem = {
  type:
    | "runtime_record_created"
    | "runtime_status_changed"
    | "runtime_note_added"
    | "runtime_record_updated"
    | string;
  createdAt: string;
  actor: string;
  message: string;
  metadata: Record<string, unknown>;
};

export type RuntimeTimeline = {
  items: RuntimeTimelineItem[];
};

export type AddRuntimeNoteInput = {
  templateId: string;
  publicId: string;
  note: string;
};

export type UpdateRuntimeRecordInput = {
  templateId: string;
  publicId: string;
  fieldValues: Record<string, RuntimeFieldValue>;
};
