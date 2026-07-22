import { like, or } from "drizzle-orm";
import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { providers } from "@/lib/db/schema";

export async function GET(req: Request) {
  const { searchParams } = new URL(req.url);
  const q = searchParams.get("q");

  let query = db.select().from(providers);
  if (q) {
    query = query.where(
      or(
        like(providers.firstName, `%${q}%`),
        like(providers.lastName, `%${q}%`),
        like(providers.npi, `%${q}%`),
      ),
    ) as any;
  }

  const results = await query.limit(50);
  return NextResponse.json({ providers: results });
}
