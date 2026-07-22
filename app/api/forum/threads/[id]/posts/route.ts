import crypto from "node:crypto";
import { eq } from "drizzle-orm";
import { NextResponse } from "next/server";
import { getSession } from "@/lib/auth/jwt";
import { db } from "@/lib/db";
import { forumPosts } from "@/lib/db/schema";
import { PiiStripper } from "@/lib/utils/pii";

export async function GET(_req: Request, { params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const posts = await db.select().from(forumPosts).where(eq(forumPosts.threadId, id));
  return NextResponse.json({ posts });
}

export async function POST(req: Request, { params }: { params: Promise<{ id: string }> }) {
  const user = await getSession();
  if (!user) return NextResponse.json({ error: "Unauthorized" }, { status: 401 });

  const { id } = await params;
  const { content } = await req.json();

  const strippedContent = PiiStripper.strip(content);

  const postId = crypto.randomUUID();
  const [post] = await db
    .insert(forumPosts)
    .values({
      id: postId,
      threadId: id,
      content: strippedContent,
      authorUsername: user.username,
      status: "APPROVED",
    })
    .returning();

  return NextResponse.json({ post });
}
