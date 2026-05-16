import { describe, expect, test } from "vitest";
import { runtimeQueryFilters, runtimeQueryKeys } from "./query-keys";

describe("runtimeQueryKeys", () => {
  test("keeps runtime query keys scoped by template and public record identifiers", () => {
    expect(runtimeQueryKeys.root).toEqual(["runtime"]);
    expect(runtimeQueryKeys.template("travel-planner")).toEqual(["runtime", "template", "travel-planner"]);
    expect(runtimeQueryKeys.records("travel-planner")).toEqual(["runtime", "records", "travel-planner"]);
    expect(runtimeQueryKeys.record("travel-planner", "REC-123")).toEqual([
      "runtime",
      "record",
      "travel-planner",
      "REC-123",
    ]);
  });

  test("exposes reusable filters for mutation invalidation", () => {
    expect(runtimeQueryFilters.records("travel-planner")).toEqual({
      queryKey: ["runtime", "records", "travel-planner"],
    });
    expect(runtimeQueryFilters.record("travel-planner", "REC-123")).toEqual({
      queryKey: ["runtime", "record", "travel-planner", "REC-123"],
    });
  });
});
