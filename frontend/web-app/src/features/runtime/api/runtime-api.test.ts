import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { setAccessToken, setUnauthorizedHandler } from "../../../shared/api/http-client";
import {
  addRuntimeNote,
  changeRuntimeRecordStatus,
  createRuntimeRecord,
  fetchRuntimeTimeline,
  fetchRuntimeRecord,
  fetchRuntimeRecords,
  updateRuntimeRecord,
} from "./runtime-api";

describe("runtime-api", () => {
  const fetchMock = vi.fn();

  beforeEach(() => {
    vi.stubGlobal("fetch", fetchMock);
    setAccessToken(null);
    setUnauthorizedHandler(null);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.clearAllMocks();
    setAccessToken(null);
    setUnauthorizedHandler(null);
  });

  test("creates a runtime record through the BFF endpoint", async () => {
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({
          publicId: "REC-123",
          templateId: "travel-planner",
          templateVersion: 1,
          recordType: "trip",
          status: "planning",
          createdAt: "2026-05-13T10:15:30Z",
          fieldValues: {
            destination: "Buenos Aires",
          },
        }),
        {
          status: 201,
          headers: {
            "Content-Type": "application/json",
          },
        },
      ),
    );

    const response = await createRuntimeRecord({
      templateId: "travel-planner",
      fieldValues: {
        destination: "Buenos Aires",
      },
    });

    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8095/api/v1/runtime/templates/travel-planner/records",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({
          fieldValues: {
            destination: "Buenos Aires",
          },
        }),
      }),
    );
    expect(response.publicId).toBe("REC-123");
  });

  test("loads runtime records through the BFF endpoint", async () => {
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({
          records: [
            {
              publicId: "REC-200",
              templateId: "travel-planner",
              templateVersion: 1,
              recordType: "trip",
              status: "planning",
              createdAt: "2026-05-13T10:15:30Z",
              fieldValues: {
                destination: "Buenos Aires",
              },
            },
          ],
        }),
        {
          status: 200,
          headers: {
            "Content-Type": "application/json",
          },
        },
      ),
    );

    const response = await fetchRuntimeRecords("travel-planner");

    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8095/api/v1/runtime/templates/travel-planner/records",
      expect.any(Object),
    );
    expect(response.records).toHaveLength(1);
    expect(response.records[0].publicId).toBe("REC-200");
  });

  test("loads one runtime record through the BFF endpoint", async () => {
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({
          publicId: "REC-200",
          templateId: "travel-planner",
          templateVersion: 1,
          recordType: "trip",
          status: "planning",
          createdAt: "2026-05-13T10:15:30Z",
          fieldValues: {
            destination: "Buenos Aires",
            owner: "Martin",
          },
        }),
        {
          status: 200,
          headers: {
            "Content-Type": "application/json",
          },
        },
      ),
    );

    const response = await fetchRuntimeRecord("travel-planner", "REC-200");

    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8095/api/v1/runtime/templates/travel-planner/records/REC-200",
      expect.any(Object),
    );
    expect(response.publicId).toBe("REC-200");
    expect(response.fieldValues.owner).toBe("Martin");
  });

  test("changes runtime record status through the BFF endpoint", async () => {
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({
          publicId: "REC-200",
          templateId: "travel-planner",
          templateVersion: 1,
          recordType: "trip",
          status: "booked",
          createdAt: "2026-05-13T10:15:30Z",
          fieldValues: {
            destination: "Buenos Aires",
          },
        }),
        {
          status: 200,
          headers: {
            "Content-Type": "application/json",
          },
        },
      ),
    );

    const response = await changeRuntimeRecordStatus({
      templateId: "travel-planner",
      publicId: "REC-200",
      status: "booked",
    });

    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8095/api/v1/runtime/templates/travel-planner/records/REC-200/status",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({
          status: "booked",
        }),
      }),
    );
    expect(response.status).toBe("booked");
  });

  test("loads runtime timeline through the BFF endpoint", async () => {
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({
          items: [
            {
              type: "runtime_record_created",
              createdAt: "2026-05-13T10:15:30Z",
              actor: "user-001",
              message: "Created runtime record",
              metadata: {},
            },
          ],
        }),
        {
          status: 200,
          headers: {
            "Content-Type": "application/json",
          },
        },
      ),
    );

    const response = await fetchRuntimeTimeline("travel-planner", "REC-200");

    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8095/api/v1/runtime/templates/travel-planner/records/REC-200/timeline",
      expect.any(Object),
    );
    expect(response.items[0].type).toBe("runtime_record_created");
  });

  test("adds runtime note through the BFF endpoint", async () => {
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({
          type: "runtime_note_added",
          createdAt: "2026-05-13T10:25:30Z",
          actor: "user-001",
          message: "Added note: Flight booked for June.",
          metadata: {
            note: "Flight booked for June.",
          },
        }),
        {
          status: 201,
          headers: {
            "Content-Type": "application/json",
          },
        },
      ),
    );

    const response = await addRuntimeNote({
      templateId: "travel-planner",
      publicId: "REC-200",
      note: "Flight booked for June.",
    });

    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8095/api/v1/runtime/templates/travel-planner/records/REC-200/notes",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({
          note: "Flight booked for June.",
        }),
      }),
    );
    expect(response.type).toBe("runtime_note_added");
  });

  test("updates runtime record field values through the BFF endpoint", async () => {
    fetchMock.mockResolvedValue(
      new Response(
        JSON.stringify({
          publicId: "REC-200",
          templateId: "travel-planner",
          templateVersion: 1,
          recordType: "trip",
          status: "booked",
          createdAt: "2026-05-13T10:15:30Z",
          fieldValues: {
            destination: "Mendoza",
            phase: "booked",
          },
        }),
        {
          status: 200,
          headers: {
            "Content-Type": "application/json",
          },
        },
      ),
    );

    const response = await updateRuntimeRecord({
      templateId: "travel-planner",
      publicId: "REC-200",
      fieldValues: {
        destination: "Mendoza",
        phase: "booked",
      },
    });

    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8095/api/v1/runtime/templates/travel-planner/records/REC-200",
      expect.objectContaining({
        method: "PUT",
        body: JSON.stringify({
          fieldValues: {
            destination: "Mendoza",
            phase: "booked",
          },
        }),
      }),
    );
    expect(response.fieldValues.destination).toBe("Mendoza");
    expect(response.status).toBe("booked");
  });
});
