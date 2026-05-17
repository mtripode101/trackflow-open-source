import { render, screen } from "@testing-library/react";
import { describe, expect, test } from "vitest";
import { RuntimeOwnershipSummary, formatOwnershipValue } from "./RuntimeOwnershipSummary";

describe("RuntimeOwnershipSummary", () => {
  test("renders owner and creator metadata with non-permission helper text", () => {
    render(<RuntimeOwnershipSummary owner="user-owner" createdBy="user-creator" />);

    expect(screen.getByRole("region", { name: "Runtime ownership" })).toBeInTheDocument();
    expect(screen.getByText("Ownership")).toBeInTheDocument();
    expect(
      screen.getByText(
        "Ownership metadata identifies who created and currently owns this runtime record. It is not a permissions model.",
      ),
    ).toBeInTheDocument();
    expect(screen.getByText("user-owner")).toBeInTheDocument();
    expect(screen.getByText("user-creator")).toBeInTheDocument();
  });

  test("falls back to creator when owner is blank", () => {
    render(<RuntimeOwnershipSummary owner="" createdBy="user-creator" />);

    expect(screen.getByText("user-creator")).toBeInTheDocument();
  });

  test("formats missing ownership as runtime system", () => {
    expect(formatOwnershipValue(undefined)).toBe("Runtime system");
    expect(formatOwnershipValue(null)).toBe("Runtime system");
    expect(formatOwnershipValue("")).toBe("Runtime system");
  });
});
