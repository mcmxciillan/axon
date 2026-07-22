import { eq } from "drizzle-orm";
import { NextResponse } from "next/server";
import { checkCaseAccess, logAuditEvent } from "@/lib/auth/case-access";
import { getSession } from "@/lib/auth/jwt";
import { db } from "@/lib/db";
import { cases } from "@/lib/db/schema";

export async function GET(_req: Request, { params }: { params: Promise<{ id: string }> }) {
  const user = await getSession();
  if (!user) return NextResponse.json({ error: "Unauthorized" }, { status: 401 });

  const { id } = await params;
  const hasAccess = await checkCaseAccess(id, user.username);

  if (!hasAccess) {
    await logAuditEvent(user.username, "DENIED_ACCESS", "CASE", id, "Not a member");
    return NextResponse.json({ error: "Forbidden" }, { status: 403 });
  }

  await logAuditEvent(user.username, "ACCESS", "CASE", id);

  const [c] = await db.select().from(cases).where(eq(cases.id, id)).limit(1);
  return NextResponse.json({ case: c });
}
