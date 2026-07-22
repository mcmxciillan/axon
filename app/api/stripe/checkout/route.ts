import { NextResponse } from "next/server";
import { getSession } from "@/lib/auth/jwt";
import { stripe } from "@/lib/stripe";

const TIER_PRICES = {
  standard: process.env.STRIPE_PRICE_STANDARD || "price_standard",
  pro: process.env.STRIPE_PRICE_PRO || "price_pro",
};

export async function POST(req: Request) {
  const user = await getSession();
  if (!user) return NextResponse.json({ error: "Unauthorized" }, { status: 401 });

  const { tier } = await req.json();
  const priceId = tier === "pro" ? TIER_PRICES.pro : TIER_PRICES.standard;

  try {
    const session = await stripe.checkout.sessions.create({
      payment_method_types: ["card"],
      line_items: [{ price: priceId, quantity: 1 }],
      mode: "subscription",
      success_url: `${process.env.NEXT_PUBLIC_APP_URL}/success?session_id={CHECKOUT_SESSION_ID}`,
      cancel_url: `${process.env.NEXT_PUBLIC_APP_URL}/cancel`,
      client_reference_id: user.id,
    });

    return NextResponse.json({ url: session.url });
  } catch (err) {
    if (err instanceof Error) {
      return NextResponse.json({ error: err.message }, { status: 500 });
    }
    return NextResponse.json({ error: "Internal Server Error" }, { status: 500 });
  }
}
