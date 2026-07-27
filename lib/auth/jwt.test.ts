import { describe, expect, it } from "vitest";
import { signJwt, verifyJwt } from "./jwt";

describe("JWT Utility", () => {
  it("signs and verifies a valid payload", () => {
    const payload = { id: "123" };
    const token = signJwt(payload);
    expect(token).toBeDefined();

    const decoded = verifyJwt(token);
    expect(decoded).toMatchObject(payload);
  });

  it("fails verification with invalid token", () => {
    const token = "invalid.token.here";
    const decoded = verifyJwt(token);
    expect(decoded).toBeNull();
  });
});
