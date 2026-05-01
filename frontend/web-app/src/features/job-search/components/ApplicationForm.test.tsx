import type { FormEvent } from "react";
import { useState } from "react";
import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { ApplicationForm } from "./ApplicationForm";
import type { CreateApplicationInput, JobSearchTemplateField } from "../types/job-search";

const initialForm: CreateApplicationInput = {
  company: "",
  role: "",
  jobLink: "",
  notes: "",
};

function ApplicationFormHarness({
  onSubmit,
  onChangeSpy,
  templateFields,
}: {
  onSubmit: (event: FormEvent<HTMLFormElement>) => void;
  onChangeSpy?: (field: keyof CreateApplicationInput, value: string) => void;
  templateFields?: JobSearchTemplateField[];
}) {
  const [form, setForm] = useState<CreateApplicationInput>(initialForm);

  return (
    <ApplicationForm
      form={form}
      isSubmitting={false}
      isSuccess={false}
      templateFields={templateFields}
      onSubmit={onSubmit}
      onChange={(field, value) => {
        setForm((current) => ({ ...current, [field]: value }));
        onChangeSpy?.(field, value);
      }}
    />
  );
}

describe("ApplicationForm", () => {
  it("renders company field, role field, and submit button", () => {
    const handleSubmit = vi.fn();

    render(<ApplicationFormHarness onSubmit={handleSubmit} />);

    expect(screen.getByLabelText("Company")).toBeInTheDocument();
    expect(screen.getByLabelText("Role")).toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: "Create Application" }),
    ).toBeInTheDocument();
  });

  it("updates input values and calls onChange when typing", () => {
    const handleSubmit = vi.fn();
    const handleChange = vi.fn();

    render(<ApplicationFormHarness onSubmit={handleSubmit} onChangeSpy={handleChange} />);

    const companyInput = screen.getByLabelText("Company");
    const roleInput = screen.getByLabelText("Role");

    fireEvent.change(companyInput, { target: { value: "Acme" } });
    fireEvent.change(roleInput, { target: { value: "Backend Engineer" } });

    expect(companyInput).toHaveValue("Acme");
    expect(roleInput).toHaveValue("Backend Engineer");
    expect(handleChange).toHaveBeenNthCalledWith(1, "company", "Acme");
    expect(handleChange).toHaveBeenNthCalledWith(2, "role", "Backend Engineer");
  });

  it("uses labels from template metadata when provided", () => {
    const handleSubmit = vi.fn();

    render(
      <ApplicationFormHarness
        onSubmit={handleSubmit}
        templateFields={[
          { key: "company", label: "Company", type: "text", required: true },
          { key: "role", label: "Role", type: "text", required: true },
          { key: "jobLink", label: "Job Link", type: "url", required: false },
          { key: "notes", label: "Initial Notes", type: "textarea", required: false },
        ]}
      />,
    );

    expect(screen.getByLabelText("Initial Notes")).toBeInTheDocument();
  });

  it("calls onSubmit when submitting the form", () => {
    const handleSubmit = vi.fn((event: FormEvent<HTMLFormElement>) => {
      event.preventDefault();
    });

    render(<ApplicationFormHarness onSubmit={handleSubmit} />);

    fireEvent.submit(screen.getByRole("button", { name: "Create Application" }).closest("form")!);

    expect(handleSubmit).toHaveBeenCalledTimes(1);
  });
});
