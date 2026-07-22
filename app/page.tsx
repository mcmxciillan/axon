import Link from "next/link";

export default function Home() {
  return (
    <div className="min-h-screen bg-slate-50">
      <header className="p-4 bg-white border-b shadow-sm">
        <h1 className="text-xl font-bold">Find a Mental Health Clinician</h1>
      </header>

      <main className="max-w-4xl p-6 mx-auto mt-8 bg-white border rounded-lg shadow-sm text-center">
        <h2 className="mb-2 text-2xl font-semibold">Welcome to Axon</h2>
        <p className="mb-4 text-slate-500">
          Support your practice, reduce admin friction, and connect with peers.
        </p>
        <div className="flex justify-center gap-4 flex-wrap">
          <Link
            href="/login"
            className="px-4 py-2 text-white bg-blue-600 rounded hover:bg-blue-700"
          >
            Sign in
          </Link>
          <Link
            href="/register"
            className="px-4 py-2 text-white bg-slate-600 rounded hover:bg-slate-700"
          >
            Register
          </Link>
        </div>
      </main>
    </div>
  );
}
