import { NextResponse } from "next/server";
import { logAuditEvent } from "@/lib/auth/case-access";
import { getSession } from "@/lib/auth/jwt";
import { db } from "@/lib/db";
import { caseMembers } from "@/lib/db/schema";

export async function POST(req: Request, { params }: { params: Promise<{ id: string }> }) {
  const user = await getSession();
  if (!user) return NextResponse.json({ error: "Unauthorized" }, { status: 401 });

  const { id } = await params;
  const { reason } = await req.json();

  await db.insert(caseMembers).values({
    caseId: id,
    username: user.username,
    role: "BREAK_GLASS",
  });

  await logAuditEvent(user.username, "BREAK_GLASS", "CASE", id, reason);

  return NextResponse.json({ success: true });
}
