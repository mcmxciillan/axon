import { getSession } from "@/lib/auth/jwt";
import LandingPage from "./components/LandingPage";

export default async function Home() {
  const user = await getSession();
  return <LandingPage currentUser={user?.username || null} />;
}
