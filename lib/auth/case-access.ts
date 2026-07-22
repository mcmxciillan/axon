import crypto from "node:crypto";
import { and, eq } from "drizzle-orm";
import { db } from "@/lib/db";
import { auditEvents, caseMembers, cases } from "@/lib/db/schema";

export async function checkCaseAccess(caseId: string, username: string) {
  const [c] = await db.select().from(cases).where(eq(cases.id, caseId)).limit(1);
  if (!c) return false;

  if (c.owner === username) return true;

  const [member] = await db
    .select()
    .from(caseMembers)
    .where(and(eq(caseMembers.caseId, caseId), eq(caseMembers.username, username)))
    .limit(1);

  if (member) return true;
  return false;
}

export async function logAuditEvent(
  actor: string,
  action: string,
  objectType: string,
  objectId: string,
  reason?: string,
) {
  await db.insert(auditEvents).values({
    id: crypto.randomUUID(),
    actor,
    action,
    objectType,
    objectId,
    reason,
  });
}
