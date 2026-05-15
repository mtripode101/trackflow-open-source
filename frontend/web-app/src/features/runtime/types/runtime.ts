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
