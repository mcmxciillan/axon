import crypto from "node:crypto";
import { NextResponse } from "next/server";
import { getSession } from "@/lib/auth/jwt";
import { db } from "@/lib/db";
import { forumThreads } from "@/lib/db/schema";
import { PiiStripper } from "@/lib/utils/pii";

export async function GET() {
  const threads = await db.select().from(forumThreads).limit(50);
  return NextResponse.json({ threads });
}

export async function POST(req: Request) {
  const user = await getSession();
  if (!user) return NextResponse.json({ error: "Unauthorized" }, { status: 401 });

  const { title, content, topicsCsv } = await req.json();

  const strippedContent = PiiStripper.strip(content);
  const strippedTitle = PiiStripper.strip(title);

  const threadId = crypto.randomUUID();
  const [thread] = await db
    .insert(forumThreads)
    .values({
      id: threadId,
      title: strippedTitle,
      content: strippedContent,
      authorUsername: user.username,
      topicsCsv: topicsCsv || "",
      status: "APPROVED", // approve by default moderation logic
    })
    .returning();

  return NextResponse.json({ thread });
}
