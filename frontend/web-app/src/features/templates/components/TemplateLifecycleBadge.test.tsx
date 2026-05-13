import { render, screen } from "@testing-library/react";
import { describe, expect, test } from "vitest";
import { TemplateLifecycleBadge } from "./TemplateLifecycleBadge";

describe("TemplateLifecycleBadge", () => {
  test("renders active lifecycle copy", () => {
    render(<TemplateLifecycleBadge lifecycleStatus="active" />);

    expect(screen.getByText("Active")).toBeInTheDocument();
  });

  test("renders draft lifecycle copy", () => {
    render(<TemplateLifecycleBadge lifecycleStatus="draft" />);

    expect(screen.getByText("Draft")).toBeInTheDocument();
  });
});
