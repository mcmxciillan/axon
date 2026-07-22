import { eq } from "drizzle-orm";
import { NextResponse } from "next/server";
import { checkCaseAccess, logAuditEvent } from "@/lib/auth/case-access";
import { getSession } from "@/lib/auth/jwt";
import { db } from "@/lib/db";
import { caseAttachments } from "@/lib/db/schema";

export async function GET(_req: Request, { params }: { params: Promise<{ id: string }> }) {
  const user = await getSession();
  if (!user) return NextResponse.json({ error: "Unauthorized" }, { status: 401 });
  const { id } = await params;
  if (!(await checkCaseAccess(id, user.username)))
    return NextResponse.json({ error: "Forbidden" }, { status: 403 });

  await logAuditEvent(user.username, "ACCESS", "CASE_ATTACHMENTS", id);
  const attachments = await db.select().from(caseAttachments).where(eq(caseAttachments.caseId, id));
  return NextResponse.json({ attachments });
}
