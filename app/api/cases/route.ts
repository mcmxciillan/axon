import crypto from "node:crypto";
import { NextResponse } from "next/server";
import { getSession } from "@/lib/auth/jwt";
import { db } from "@/lib/db";
import { cases } from "@/lib/db/schema";

export async function POST(req: Request) {
  const user = await getSession();
  if (!user) return NextResponse.json({ error: "Unauthorized" }, { status: 401 });

  const { title } = await req.json();
  const caseId = crypto.randomUUID();

  const [newCase] = await db
    .insert(cases)
    .values({
      id: caseId,
      title,
      owner: user.username,
    })
    .returning();

  return NextResponse.json({ case: newCase });
}
