import { describe, expect, it } from "vitest";
import * as schema from "./schema";

describe("Schema Definition", () => {
  it("should define users table", () => {
    expect(schema.users).toBeDefined();
    expect(schema.providers).toBeDefined();
    expect(schema.cases).toBeDefined();
    expect(schema.caseMembers).toBeDefined();
    expect(schema.caseConsents).toBeDefined();
    expect(schema.caseNotes).toBeDefined();
    expect(schema.caseAttachments).toBeDefined();
    expect(schema.caseTasks).toBeDefined();
    expect(schema.auditEvents).toBeDefined();
    expect(schema.forumThreads).toBeDefined();
    expect(schema.forumPosts).toBeDefined();
    expect(schema.forumBookmarks).toBeDefined();
    expect(schema.notifications).toBeDefined();
    expect(schema.aiSessions).toBeDefined();
    expect(schema.aiMessages).toBeDefined();
    expect(schema.organizations).toBeDefined();
    expect(schema.organizationMembers).toBeDefined();
  });
});
