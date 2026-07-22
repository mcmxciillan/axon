import { describe, expect, it } from "vitest";
import { PiiStripper } from "./pii";

describe("PiiStripper", () => {
  it("strips emails", () => {
    expect(PiiStripper.strip("Contact test@example.com for more info")).toBe(
      "Contact [REDACTED EMAIL] for more info",
    );
  });

  it("strips phones", () => {
    expect(PiiStripper.strip("Call 555-555-5555 today")).toBe("Call [REDACTED PHONE] today");
  });

  it("strips urls", () => {
    expect(PiiStripper.strip("Visit https://example.com/site")).toBe("Visit [REDACTED URL]");
  });

  it("strips ssns", () => {
    expect(PiiStripper.strip("My ssn is 123-45-6789 here")).toBe("My ssn is [REDACTED SSN] here");
  });
});
