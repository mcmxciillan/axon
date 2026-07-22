import crypto from "node:crypto";
import { GoogleGenAI } from "@google/genai";
import { NextResponse } from "next/server";
import { getSession } from "@/lib/auth/jwt";
import { db } from "@/lib/db";
import { aiMessages, aiSessions } from "@/lib/db/schema";

const ai = new GoogleGenAI({
  apiKey: process.env.GEMINI_API_KEY || process.env.GOOGLE_GENERATIVE_AI_API_KEY || "",
});

export async function POST(req: Request) {
  const user = await getSession();
  if (!user) return NextResponse.json({ error: "Unauthorized" }, { status: 401 });

  const isPro =
    user.stripeTier === "pro" || user.stripeTier === "PRO" || user.roles.includes("MODERATOR");
  if (!isPro) {
    return NextResponse.json({ error: "Pro Tier Required" }, { status: 403 });
  }

  const { message, sessionId } = await req.json();

  let targetSessionId = sessionId;
  if (!targetSessionId) {
    targetSessionId = crypto.randomUUID();
    await db.insert(aiSessions).values({
      id: targetSessionId,
      username: user.username,
      title: "New Session",
    });
  }

  await db.insert(aiMessages).values({
    id: crypto.randomUUID(),
    sessionId: targetSessionId,
    role: "user",
    content: message,
  });

  const fullPrompt = `You are a clinical AI assistant.\nUser: ${message}`;

  let modelResponse = "Mock AI response";

  try {
    const response = await ai.models.generateContent({
      model: "gemini-2.5-flash",
      contents: fullPrompt,
    });
    if (response.text) {
      modelResponse = response.text.trim();
    }
  } catch (err) {
    console.error(err);
  }

  const [aiMessage] = await db
    .insert(aiMessages)
    .values({
      id: crypto.randomUUID(),
      sessionId: targetSessionId,
      role: "model",
      content: modelResponse,
    })
    .returning();

  return NextResponse.json({ session: targetSessionId, message: aiMessage });
}
