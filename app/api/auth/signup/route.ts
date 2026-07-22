import crypto from "node:crypto";
import bcrypt from "bcryptjs";
import { cookies } from "next/headers";
import { NextResponse } from "next/server";
import { signJwt } from "@/lib/auth/jwt";
import { db } from "@/lib/db";
import { users } from "@/lib/db/schema";

export async function POST(req: Request) {
  try {
    const { email, password, username } = await req.json();
    const passwordHash = await bcrypt.hash(password, 10);
    const id = crypto.randomUUID();

    const [user] = await db
      .insert(users)
      .values({
        id,
        email,
        passwordHash,
        username,
      })
      .returning();

    const token = signJwt({ id: user.id });
    const cookieStore = await cookies();
    cookieStore.set("token", token, {
      httpOnly: true,
      secure: process.env.NODE_ENV === "production",
    });

    return NextResponse.json({ user });
  } catch (err: any) {
    return NextResponse.json({ error: err.message }, { status: 400 });
  }
}
