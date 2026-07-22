import { eq } from "drizzle-orm";
import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { providers } from "@/lib/db/schema";

export async function GET(_req: Request, { params }: { params: Promise<{ npi: string }> }) {
  const { npi } = await params;
  const [provider] = await db.select().from(providers).where(eq(providers.npi, npi)).limit(1);

  if (!provider) {
    return NextResponse.json({ error: "Not found" }, { status: 404 });
  }
  return NextResponse.json({ provider });
}
