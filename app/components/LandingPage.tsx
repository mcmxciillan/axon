"use client";

import Link from "next/link";
import { useState } from "react";

export default function LandingPage({ currentUser }: { currentUser?: string | null }) {
  const [billingCycle, setBillingCycle] = useState<"monthly" | "annual">("monthly");
  const [supervisionHours, setSupervisionHours] = useState<number>(4);
  const [consultRate, setConsultRate] = useState<number>(150);
  const [checkoutLoading, setCheckoutLoading] = useState<string | null>(null);
  const [checkoutError, setCheckoutError] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<"forum" | "workspace" | "ai">("workspace");

  // ROI Calculations
  const traditionalCost = supervisionHours * consultRate;
  const axonCost = billingCycle === "monthly" ? 29 : 24;
  const monthlySavings = traditionalCost - axonCost;
  const annualSavings = monthlySavings * 12;
  const roiMultiplier = Math.round(traditionalCost / axonCost);

  const handleCheckout = async (tier: "standard" | "pro") => {
    if (!currentUser) {
      window.location.href = `/login?redirect=/pricing`;
      return;
    }
    setCheckoutLoading(tier);
    setCheckoutError(null);
    try {
      const res = await fetch("/api/stripe/checkout", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ tier }),
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || "Checkout failed");
      if (data.url) window.location.href = data.url;
    } catch (err) {
      setCheckoutError(err instanceof Error ? err.message : "Billing failed");
    } finally {
      setCheckoutLoading(null);
    }
  };

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 font-sans selection:bg-indigo-500 selection:text-white">
      {/* Background Glow Orbs */}
      <div className="fixed inset-0 pointer-events-none z-0 overflow-hidden">
        <div className="absolute -top-40 -left-40 w-96 h-96 bg-indigo-600/15 rounded-full blur-3xl" />
        <div className="absolute top-1/3 -right-40 w-96 h-96 bg-purple-600/15 rounded-full blur-3xl" />
        <div className="absolute -bottom-40 left-1/3 w-96 h-96 bg-sky-600/15 rounded-full blur-3xl" />
      </div>

      {/* Navigation Header */}
      <header className="sticky top-0 z-50 glass-panel border-b border-slate-800/80">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
          <div className="flex items-center space-x-3">
            <div className="w-10 h-10 rounded-xl bg-gradient-to-tr from-indigo-500 via-purple-500 to-sky-400 flex items-center justify-center font-black text-white text-xl shadow-lg shadow-indigo-500/25">
              A
            </div>
            <div>
              <span className="text-xl font-bold tracking-tight text-white">Axon</span>
              <span className="ml-2 text-xs font-semibold px-2 py-0.5 rounded-full bg-indigo-500/20 text-indigo-300 border border-indigo-500/30">
                Peer Forum & Case Workspace
              </span>
            </div>
          </div>

          <nav className="hidden md:flex items-center space-x-8 text-sm font-medium text-slate-300">
            <a href="#features" className="hover:text-indigo-400 transition-colors">
              Features
            </a>
            <a href="#roi-calculator" className="hover:text-indigo-400 transition-colors">
              ROI Impact
            </a>
            <a href="#pricing" className="hover:text-indigo-400 transition-colors">
              Pricing Tiers
            </a>
            <a href="#faq" className="hover:text-indigo-400 transition-colors">
              FAQ
            </a>
          </nav>

          <div className="flex items-center space-x-4">
            {currentUser ? (
              <div className="flex items-center space-x-3">
                <span className="text-xs text-slate-400 hidden sm:inline">User: {currentUser}</span>
                <Link
                  href="/cases"
                  className="px-4 py-2 text-xs font-semibold rounded-lg bg-indigo-500 text-white hover:bg-indigo-400 transition-all shadow-md shadow-indigo-500/20"
                >
                  My Workspace
                </Link>
              </div>
            ) : (
              <>
                <Link
                  href="/login"
                  className="text-sm font-medium text-slate-300 hover:text-white transition-colors"
                >
                  Sign In
                </Link>
                <Link
                  href="/register"
                  className="px-4 py-2 text-xs sm:text-sm font-semibold rounded-lg bg-gradient-to-r from-indigo-500 to-purple-500 text-white hover:from-indigo-400 hover:to-purple-400 transition-all shadow-lg shadow-indigo-500/25"
                >
                  Join Clinician Network
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      {/* Hero Section */}
      <section className="relative pt-20 pb-16 md:pt-28 md:pb-24 z-10">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 text-center">
          <div className="inline-flex items-center space-x-2 px-3 py-1.5 rounded-full bg-indigo-500/10 border border-indigo-500/20 text-indigo-300 text-xs font-semibold mb-6">
            <span className="relative flex h-2 w-2">
              <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-indigo-400 opacity-75" />
              <span className="relative inline-flex rounded-full h-2 w-2 bg-indigo-500" />
            </span>
            <span>NPI Verified Clinician Forum & HIPAA Case Vault</span>
          </div>

          <h1 className="text-4xl sm:text-6xl lg:text-7xl font-extrabold tracking-tight text-white max-w-4xl mx-auto leading-tight">
            Collaborate on Complex Cases.{" "}
            <span className="gradient-text-axon">Supervise Peers Securely</span>.
          </h1>

          <p className="mt-6 text-lg sm:text-xl text-slate-300 max-w-3xl mx-auto font-normal">
            Axon bridges independent mental health clinicians and specialized care teams. Engage in
            verified peer supervision forums, share anonymized case consults, manage consent-backed
            case workspaces, and query Gemini AI clinical context.
          </p>

          {/* Hero CTAs */}
          <div className="mt-8 flex flex-col sm:flex-row items-center justify-center gap-4">
            <button
              onClick={() => handleCheckout("pro")}
              disabled={checkoutLoading !== null}
              className="w-full sm:w-auto px-8 py-4 text-base font-bold rounded-xl bg-gradient-to-r from-indigo-500 via-purple-500 to-sky-400 text-white hover:opacity-95 transition-all shadow-xl shadow-indigo-500/30 flex items-center justify-center space-x-2 cursor-pointer"
            >
              <span>
                {checkoutLoading === "pro" ? "Redirecting..." : "Get Case Workspace Pro - $29/mo"}
              </span>
              <svg
                className="w-5 h-5"
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
                aria-hidden="true"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={2.5}
                  d="M13 7l5 5m0 0l-5 5m5-5H6"
                />
              </svg>
            </button>

            <button
              onClick={() => handleCheckout("standard")}
              disabled={checkoutLoading !== null}
              className="w-full sm:w-auto px-8 py-4 text-base font-semibold rounded-xl glass-card text-slate-200 hover:text-white hover:border-indigo-500/40 transition-all flex items-center justify-center space-x-2 cursor-pointer"
            >
              <span>Forum Pass Only - $9/mo</span>
            </button>
          </div>

          {checkoutError && (
            <div className="mt-4 text-sm text-red-400 bg-red-950/40 border border-red-500/30 rounded-lg p-2 max-w-md mx-auto">
              {checkoutError}
            </div>
          )}

          {/* Social Proof Trust Strip */}
          <div className="mt-12 pt-8 border-t border-slate-800/60 max-w-5xl mx-auto grid grid-cols-2 md:grid-cols-4 gap-4 text-slate-400 text-xs font-medium">
            <div className="flex items-center justify-center space-x-2 glass-panel py-3 px-4 rounded-xl">
              <span className="text-indigo-400">🩺</span>
              <span>NPI Provider Verification</span>
            </div>
            <div className="flex items-center justify-center space-x-2 glass-panel py-3 px-4 rounded-xl">
              <span className="text-purple-400">🔒</span>
              <span>Break-Glass Audit Logs</span>
            </div>
            <div className="flex items-center justify-center space-x-2 glass-panel py-3 px-4 rounded-xl">
              <span className="text-sky-400">👥</span>
              <span>2,400+ Active Clinicians</span>
            </div>
            <div className="flex items-center justify-center space-x-2 glass-panel py-3 px-4 rounded-xl">
              <span className="text-indigo-400">🤖</span>
              <span>Gemini Clinical AI Companion</span>
            </div>
          </div>

          {/* Live Tab Preview of Workspace */}
          <div className="mt-14 max-w-4xl mx-auto glass-panel rounded-2xl p-6 border border-slate-800 text-left shadow-2xl relative overflow-hidden">
            <div className="flex items-center justify-between border-b border-slate-800 pb-4 mb-4">
              <div className="flex items-center space-x-2">
                <div className="w-3 h-3 rounded-full bg-red-500/80" />
                <div className="w-3 h-3 rounded-full bg-yellow-500/80" />
                <div className="w-3 h-3 rounded-full bg-green-500/80" />
                <span className="ml-2 text-xs font-mono text-slate-400">
                  Axon Clinician Platform v3.1
                </span>
              </div>
              <div className="flex space-x-2">
                <button
                  onClick={() => setActiveTab("workspace")}
                  className={`px-3 py-1 rounded-lg text-xs font-semibold transition-all cursor-pointer ${
                    activeTab === "workspace"
                      ? "bg-indigo-500 text-white shadow-md shadow-indigo-500/20"
                      : "bg-slate-800 text-slate-400 hover:text-white"
                  }`}
                >
                  Case Workspace
                </button>
                <button
                  onClick={() => setActiveTab("forum")}
                  className={`px-3 py-1 rounded-lg text-xs font-semibold transition-all cursor-pointer ${
                    activeTab === "forum"
                      ? "bg-indigo-500 text-white shadow-md shadow-indigo-500/20"
                      : "bg-slate-800 text-slate-400 hover:text-white"
                  }`}
                >
                  Peer Forum
                </button>
                <button
                  onClick={() => setActiveTab("ai")}
                  className={`px-3 py-1 rounded-lg text-xs font-semibold transition-all cursor-pointer ${
                    activeTab === "ai"
                      ? "bg-indigo-500 text-white shadow-md shadow-indigo-500/20"
                      : "bg-slate-800 text-slate-400 hover:text-white"
                  }`}
                >
                  AI Consultation
                </button>
              </div>
            </div>

            {activeTab === "workspace" && (
              <div className="space-y-3 font-mono text-xs text-slate-300">
                <div className="bg-slate-900/90 p-3 rounded-xl border border-slate-800 flex justify-between items-center">
                  <div>
                    <span className="text-indigo-400 font-bold">[Case #AX-804]</span> Complex Trauma
                    & BPD Differential
                    <span className="ml-2 text-[10px] bg-green-500/20 text-green-300 px-2 py-0.5 rounded-full">
                      ACTIVE CONSENT
                    </span>
                  </div>
                  <span className="text-slate-500">3 Clinicians Assigned</span>
                </div>
                <div className="bg-slate-900/60 p-3 rounded-xl border border-slate-800/80">
                  <div className="text-slate-400 text-[11px] mb-1">
                    Recent Note by Dr. Sarah Jenkins (LCSW) • 2 hours ago
                  </div>
                  <p className="text-slate-200 font-sans text-xs">
                    "Patient completed 4 weeks of DBT emotion regulation modules. Recommending
                    secondary evaluation for ADHD overlap."
                  </p>
                </div>
                <div className="flex items-center space-x-2 text-[11px] text-slate-400 pt-1">
                  <span className="text-purple-400">🛡️ Audit Logged:</span>
                  <span>Consent verified by Dr. Jenkins. Break-glass emergency status: CLEAR.</span>
                </div>
              </div>
            )}

            {activeTab === "forum" && (
              <div className="space-y-3 font-mono text-xs text-slate-300">
                <div className="bg-slate-900/90 p-3 rounded-xl border border-slate-800">
                  <div className="flex justify-between items-start">
                    <span className="text-purple-400 font-bold">
                      [Peer Thread #142] Treatment-Resistant OCD Protocol
                    </span>
                    <span className="text-slate-500">14 Replies</span>
                  </div>
                  <p className="text-slate-300 font-sans text-xs mt-2">
                    "Seeking peer input on ERP hierarchy progression when client experiences somatic
                    panic symptoms..."
                  </p>
                  <div className="mt-2 flex space-x-2">
                    <span className="bg-slate-800 text-slate-300 text-[10px] px-2 py-0.5 rounded">
                      #OCD
                    </span>
                    <span className="bg-slate-800 text-slate-300 text-[10px] px-2 py-0.5 rounded">
                      #ERP
                    </span>
                    <span className="bg-indigo-900/50 text-indigo-300 text-[10px] px-2 py-0.5 rounded">
                      NPI Verified Author
                    </span>
                  </div>
                </div>
              </div>
            )}

            {activeTab === "ai" && (
              <div className="space-y-3 font-mono text-xs text-slate-300">
                <div className="bg-slate-900/90 p-3 rounded-xl border border-indigo-500/30">
                  <div className="text-indigo-400 font-bold mb-1">
                    🤖 Gemini 2.0 Clinical Assistant Response
                  </div>
                  <p className="text-slate-200 font-sans text-xs leading-relaxed">
                    "Based on DSM-5 clinical criteria for GAD vs. Panic Disorder, examine whether
                    panic attacks are uncue/spontaneous or tied to explicit catastrophic worry
                    triggers. Re-evaluate PHQ-9 item 9 risk indicators before next session."
                  </p>
                </div>
              </div>
            )}
          </div>
        </div>
      </section>

      {/* Feature Benefit Grid */}
      <section id="features" className="py-16 md:py-24 relative z-10 border-t border-slate-800/50">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="text-center max-w-3xl mx-auto mb-16">
            <h2 className="text-xs font-extrabold uppercase tracking-widest text-indigo-400 mb-2">
              Designed for Clinical Excellence
            </h2>
            <p className="text-3xl sm:text-4xl font-extrabold text-white tracking-tight">
              Peer Supervision & Case Management Built for Private Practice
            </p>
            <p className="mt-4 text-slate-400 text-base">
              Axon provides the infrastructure mental health professionals need to consult safely
              without risking HIPAA violations.
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
            <div className="glass-card rounded-2xl p-8 border border-slate-800 flex flex-col justify-between">
              <div>
                <div className="w-12 h-12 rounded-xl bg-indigo-500/10 border border-indigo-500/30 flex items-center justify-center text-2xl text-indigo-400 mb-6">
                  💬
                </div>
                <h3 className="text-xl font-bold text-white mb-3">NPI-Verified Peer Forum</h3>
                <p className="text-slate-400 text-sm leading-relaxed">
                  Discuss complex cases, clinical protocols, and practice administration with
                  licensed peers. Option for anonymous posting.
                </p>
              </div>
              <div className="mt-6 pt-4 border-t border-slate-800/80 text-xs font-semibold text-indigo-400">
                Included in $9/mo Forum Pass →
              </div>
            </div>

            <div className="glass-card rounded-2xl p-8 border border-slate-800 flex flex-col justify-between">
              <div>
                <div className="w-12 h-12 rounded-xl bg-purple-500/10 border border-purple-500/30 flex items-center justify-center text-2xl text-purple-400 mb-6">
                  📂
                </div>
                <h3 className="text-xl font-bold text-white mb-3">Collaborative Case Workspaces</h3>
                <p className="text-slate-400 text-sm leading-relaxed">
                  Multi-clinician case spaces with role-based member permissions, shared case notes,
                  file attachments, and task delegation.
                </p>
              </div>
              <div className="mt-6 pt-4 border-t border-slate-800/80 text-xs font-semibold text-purple-400">
                Included in $29/mo Workspace Pro →
              </div>
            </div>

            <div className="glass-card rounded-2xl p-8 border border-slate-800 flex flex-col justify-between">
              <div>
                <div className="w-12 h-12 rounded-xl bg-sky-500/10 border border-sky-500/30 flex items-center justify-center text-2xl text-sky-400 mb-6">
                  🚨
                </div>
                <h3 className="text-xl font-bold text-white mb-3">
                  Consent & Break-Glass Audit Trail
                </h3>
                <p className="text-slate-400 text-sm leading-relaxed">
                  Track client ROI consents explicitly. Instant emergency break-glass override with
                  mandatory reason logging for compliance audits.
                </p>
              </div>
              <div className="mt-6 pt-4 border-t border-slate-800/80 text-xs font-semibold text-sky-400">
                Audited & Statutory Compliant →
              </div>
            </div>

            <div className="glass-card rounded-2xl p-8 border border-slate-800 flex flex-col justify-between">
              <div>
                <div className="w-12 h-12 rounded-xl bg-indigo-500/10 border border-indigo-500/30 flex items-center justify-center text-2xl text-indigo-400 mb-6">
                  🔎
                </div>
                <h3 className="text-xl font-bold text-white mb-3">National Provider Directory</h3>
                <p className="text-slate-400 text-sm leading-relaxed">
                  Instantly lookup NPI records, credentials, states of licensure, and specialties to
                  build verified referral networks.
                </p>
              </div>
              <div className="mt-6 pt-4 border-t border-slate-800/80 text-xs font-semibold text-indigo-400">
                NPI Registry API Integrated →
              </div>
            </div>

            <div className="glass-card rounded-2xl p-8 border border-slate-800 flex flex-col justify-between">
              <div>
                <div className="w-12 h-12 rounded-xl bg-purple-500/10 border border-purple-500/30 flex items-center justify-center text-2xl text-purple-400 mb-6">
                  🤖
                </div>
                <h3 className="text-xl font-bold text-white mb-3">Gemini Clinical AI Assistant</h3>
                <p className="text-slate-400 text-sm leading-relaxed">
                  Interactive AI clinical chat pre-loaded with case context for quick differential
                  diagnostics and intervention brainstorming.
                </p>
              </div>
              <div className="mt-6 pt-4 border-t border-slate-800/80 text-xs font-semibold text-purple-400">
                Powered by Gemini 2.0 →
              </div>
            </div>

            <div className="glass-card rounded-2xl p-8 border border-slate-800 flex flex-col justify-between">
              <div>
                <div className="w-12 h-12 rounded-xl bg-sky-500/10 border border-sky-500/30 flex items-center justify-center text-2xl text-sky-400 mb-6">
                  🏢
                </div>
                <h3 className="text-xl font-bold text-white mb-3">Group Practice & Org Teams</h3>
                <p className="text-slate-400 text-sm leading-relaxed">
                  Create practice organizations, invite clinicians, define open/closed join
                  policies, and manage cross-functional cases.
                </p>
              </div>
              <div className="mt-6 pt-4 border-t border-slate-800/80 text-xs font-semibold text-sky-400">
                Team Roles & Multi-tenant →
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Interactive ROI Calculator */}
      <section
        id="roi-calculator"
        className="py-16 md:py-24 relative z-10 glass-panel border-t border-b border-slate-800/60"
      >
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="text-center max-w-3xl mx-auto mb-12">
            <span className="text-xs font-extrabold uppercase tracking-widest text-indigo-400 mb-2 block">
              Peer Supervision ROI Impact
            </span>
            <h2 className="text-3xl sm:text-4xl font-extrabold text-white tracking-tight">
              Replace Costly External Consultations with Axon
            </h2>
            <p className="mt-3 text-slate-400 text-base">
              Calculate your financial savings by switching from traditional paid peer supervision
              to Axon Pro.
            </p>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-center max-w-5xl mx-auto">
            <div className="lg:col-span-6 glass-card rounded-2xl p-8 border border-slate-800 space-y-6">
              <div>
                <div className="flex justify-between items-center mb-2">
                  <label
                    htmlFor="supervision-hours"
                    className="text-sm font-semibold text-slate-200"
                  >
                    Peer Consult Hours / Month
                  </label>
                  <span className="text-lg font-bold text-indigo-400">
                    {supervisionHours} hours
                  </span>
                </div>
                <input
                  id="supervision-hours"
                  type="range"
                  min={1}
                  max={20}
                  step={1}
                  value={supervisionHours}
                  onChange={(e) => setSupervisionHours(Number(e.target.value))}
                  className="w-full h-2 bg-slate-800 rounded-lg appearance-none cursor-pointer accent-indigo-400"
                />
                <div className="flex justify-between text-xs text-slate-500 mt-1">
                  <span>1 hr</span>
                  <span>20 hrs</span>
                </div>
              </div>

              <div>
                <div className="flex justify-between items-center mb-2">
                  <label
                    htmlFor="consultation-rate"
                    className="text-sm font-semibold text-slate-200"
                  >
                    Average External Consult Rate ($)
                  </label>
                  <span className="text-lg font-bold text-purple-400">${consultRate}/hr</span>
                </div>
                <input
                  id="consultation-rate"
                  type="range"
                  min={75}
                  max={300}
                  step={25}
                  value={consultRate}
                  onChange={(e) => setConsultRate(Number(e.target.value))}
                  className="w-full h-2 bg-slate-800 rounded-lg appearance-none cursor-pointer accent-purple-400"
                />
                <div className="flex justify-between text-xs text-slate-500 mt-1">
                  <span>$75/hr</span>
                  <span>$300/hr</span>
                </div>
              </div>

              <div className="pt-4 border-t border-slate-800/80 text-xs text-slate-400">
                * Traditional supervisor consultation rates typically average $150–$200/hour in
                North America.
              </div>
            </div>

            <div className="lg:col-span-6 glass-panel rounded-2xl p-8 border border-indigo-500/30 glow-indigo flex flex-col justify-between space-y-6">
              <div>
                <span className="text-xs font-semibold text-indigo-400 uppercase tracking-wide">
                  Calculated Monthly Savings
                </span>
                <div className="mt-4 grid grid-cols-2 gap-4">
                  <div className="bg-slate-900/80 p-4 rounded-xl border border-slate-800">
                    <span className="text-xs text-slate-400 block">Traditional Consult Cost</span>
                    <span className="text-xl font-bold text-red-400 mt-1 block">
                      ${traditionalCost.toLocaleString()}/mo
                    </span>
                  </div>
                  <div className="bg-slate-900/80 p-4 rounded-xl border border-slate-800">
                    <span className="text-xs text-slate-400 block">Net Monthly Savings</span>
                    <span className="text-xl font-bold text-green-400 mt-1 block">
                      ${monthlySavings.toLocaleString()}/mo
                    </span>
                  </div>
                </div>

                <div className="mt-4 bg-slate-900/90 p-5 rounded-xl border border-indigo-500/20 flex items-center justify-between">
                  <div>
                    <span className="text-xs text-slate-400 block">Net ROI Multiplier</span>
                    <span className="text-3xl font-black text-transparent bg-clip-text bg-gradient-to-r from-indigo-400 to-purple-400">
                      {roiMultiplier}x Return
                    </span>
                  </div>
                  <div className="text-right">
                    <span className="text-xs text-slate-400 block">Annual Savings</span>
                    <span className="text-lg font-bold text-white">
                      ${annualSavings.toLocaleString()}/yr
                    </span>
                  </div>
                </div>
              </div>

              <button
                onClick={() => handleCheckout("pro")}
                disabled={checkoutLoading !== null}
                className="w-full py-3.5 text-sm font-bold rounded-xl bg-gradient-to-r from-indigo-500 to-purple-500 text-white hover:from-indigo-400 hover:to-purple-400 transition-all shadow-lg shadow-indigo-500/20 cursor-pointer"
              >
                Start Axon Pro ($29/mo) – Save ${monthlySavings.toLocaleString()}/mo
              </button>
            </div>
          </div>
        </div>
      </section>

      {/* Pricing Tiers Section */}
      <section id="pricing" className="py-16 md:py-24 relative z-10">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 text-center">
          <div className="max-w-3xl mx-auto mb-12">
            <span className="text-xs font-extrabold uppercase tracking-widest text-indigo-400 mb-2 block">
              Transparent Membership Tiers
            </span>
            <h2 className="text-3xl sm:text-5xl font-extrabold text-white tracking-tight">
              Choose the Plan Built for Your Practice
            </h2>
            <p className="mt-4 text-slate-400 text-base">
              Upgrade or switch plans anytime. Powered by secure Stripe Subscriptions.
            </p>

            <div className="mt-8 inline-flex items-center p-1.5 rounded-xl glass-panel border border-slate-800">
              <button
                onClick={() => setBillingCycle("monthly")}
                className={`px-5 py-2 rounded-lg text-xs font-bold transition-all cursor-pointer ${
                  billingCycle === "monthly"
                    ? "bg-indigo-500 text-white shadow-md shadow-indigo-500/20"
                    : "text-slate-400 hover:text-white"
                }`}
              >
                Monthly Billing
              </button>
              <button
                onClick={() => setBillingCycle("annual")}
                className={`px-5 py-2 rounded-lg text-xs font-bold transition-all cursor-pointer flex items-center space-x-1.5 ${
                  billingCycle === "annual"
                    ? "bg-indigo-500 text-white shadow-md shadow-indigo-500/20"
                    : "text-slate-400 hover:text-white"
                }`}
              >
                <span>Annual Billing</span>
                <span className="bg-purple-400/30 text-purple-200 text-[10px] px-2 py-0.5 rounded-full uppercase">
                  Save 17%
                </span>
              </button>
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-8 max-w-4xl mx-auto text-left">
            {/* Tier 1: Forum Pass */}
            <div className="glass-panel rounded-3xl p-8 border border-slate-800 flex flex-col justify-between">
              <div>
                <span className="text-xs font-bold text-slate-400 uppercase tracking-widest block mb-2">
                  Solo Practice Entry
                </span>
                <h3 className="text-2xl font-bold text-white">Clinician Forum Pass</h3>
                <div className="mt-4 flex items-baseline space-x-2">
                  <span className="text-5xl font-black text-white">
                    ${billingCycle === "monthly" ? "9" : "7.50"}
                  </span>
                  <span className="text-slate-400 font-semibold">/ month</span>
                </div>
                <p className="text-xs text-slate-400 mt-1">
                  {billingCycle === "annual"
                    ? "Billed annually as $90/year"
                    : "Billed monthly. Cancel anytime."}
                </p>

                <ul className="mt-8 space-y-3 text-sm text-slate-300">
                  <li className="flex items-center space-x-3">
                    <span className="text-indigo-400 font-bold">✓</span>
                    <span>NPI Verified Peer Forum Threads</span>
                  </li>
                  <li className="flex items-center space-x-3">
                    <span className="text-indigo-400 font-bold">✓</span>
                    <span>Anonymous Consultation Posts</span>
                  </li>
                  <li className="flex items-center space-x-3">
                    <span className="text-indigo-400 font-bold">✓</span>
                    <span>National Provider Directory Search</span>
                  </li>
                  <li className="flex items-center space-x-3">
                    <span className="text-indigo-400 font-bold">✓</span>
                    <span>Topic Tagging & Thread Bookmarking</span>
                  </li>
                </ul>
              </div>

              <div className="mt-8">
                <button
                  onClick={() => handleCheckout("standard")}
                  disabled={checkoutLoading !== null}
                  className="w-full py-3.5 text-sm font-bold rounded-xl glass-card text-white hover:border-indigo-500/50 transition-all cursor-pointer"
                >
                  {checkoutLoading === "standard" ? "Redirecting..." : "Get Forum Pass - $9/mo"}
                </button>
              </div>
            </div>

            {/* Tier 2: Case Workspace Pro */}
            <div className="glass-panel rounded-3xl p-8 border border-indigo-500/40 glow-indigo flex flex-col justify-between relative overflow-hidden">
              <div className="absolute top-0 right-0 bg-gradient-to-l from-indigo-500 to-purple-500 text-white font-bold text-[10px] px-3 py-1 rounded-bl-xl uppercase tracking-wider">
                Full Clinical Suite
              </div>

              <div>
                <span className="text-xs font-bold text-indigo-400 uppercase tracking-widest block mb-2">
                  Group Practice & Intensive Care
                </span>
                <h3 className="text-2xl font-bold text-white">Case Workspace Pro</h3>
                <div className="mt-4 flex items-baseline space-x-2">
                  <span className="text-5xl font-black text-white">
                    ${billingCycle === "monthly" ? "29" : "24"}
                  </span>
                  <span className="text-slate-400 font-semibold">/ month</span>
                </div>
                <p className="text-xs text-slate-400 mt-1">
                  {billingCycle === "annual"
                    ? "Billed annually as $288/year"
                    : "Billed monthly. Cancel anytime."}
                </p>

                <ul className="mt-8 space-y-3 text-sm text-slate-200">
                  <li className="flex items-center space-x-3">
                    <span className="text-indigo-400 font-bold">✓</span>
                    <span>Everything in Forum Pass</span>
                  </li>
                  <li className="flex items-center space-x-3">
                    <span className="text-indigo-400 font-bold">✓</span>
                    <span>Multi-Clinician Collaborative Workspaces</span>
                  </li>
                  <li className="flex items-center space-x-3">
                    <span className="text-indigo-400 font-bold">✓</span>
                    <span>Secure Case Notes & File Attachments</span>
                  </li>
                  <li className="flex items-center space-x-3">
                    <span className="text-indigo-400 font-bold">✓</span>
                    <span>Patient Consent & Break-Glass Audit Trail</span>
                  </li>
                  <li className="flex items-center space-x-3">
                    <span className="text-indigo-400 font-bold">✓</span>
                    <span>Gemini 2.0 AI Clinical Consultation Assistant</span>
                  </li>
                  <li className="flex items-center space-x-3">
                    <span className="text-indigo-400 font-bold">✓</span>
                    <span>Organization & Team Role Management</span>
                  </li>
                </ul>
              </div>

              <div className="mt-8">
                <button
                  onClick={() => handleCheckout("pro")}
                  disabled={checkoutLoading !== null}
                  className="w-full py-3.5 text-sm font-bold rounded-xl bg-gradient-to-r from-indigo-500 via-purple-500 to-sky-400 text-white hover:opacity-95 transition-all shadow-lg shadow-indigo-500/25 cursor-pointer"
                >
                  {checkoutLoading === "pro" ? "Redirecting..." : "Get Workspace Pro - $29/mo"}
                </button>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* FAQ */}
      <section
        id="faq"
        className="py-16 md:py-24 relative z-10 glass-panel border-t border-slate-800/60"
      >
        <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="text-center mb-12">
            <h2 className="text-3xl font-extrabold text-white tracking-tight">
              Frequently Asked Questions
            </h2>
            <p className="text-slate-400 mt-2 text-sm">
              Everything you need to know about Axon security & peer collaboration.
            </p>
          </div>

          <div className="space-y-4">
            <div className="glass-card rounded-xl p-6 border border-slate-800">
              <h3 className="text-base font-bold text-white mb-2">
                How does NPI verification work?
              </h3>
              <p className="text-slate-400 text-sm leading-relaxed">
                When clinicians sign up, their credentials and state licensure are validated against
                the NPPES registry to ensure that only authorized healthcare providers enter
                discussion forums.
              </p>
            </div>

            <div className="glass-card rounded-xl p-6 border border-slate-800">
              <h3 className="text-base font-bold text-white mb-2">
                What is "Break-Glass" audit logging?
              </h3>
              <p className="text-slate-400 text-sm leading-relaxed">
                In emergency or critical consultation scenarios where patient consent status needs
                immediate bypass, clinicians can activate break-glass mode. Every action is recorded
                in immutable audit events (`axon_audit_events`).
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer className="py-12 border-t border-slate-800/80 text-slate-500 text-xs text-center z-10 relative">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 space-y-4">
          <div className="flex items-center justify-center space-x-2">
            <div className="w-6 h-6 rounded-lg bg-indigo-500 flex items-center justify-center text-white font-bold text-xs">
              A
            </div>
            <span className="font-bold text-slate-300">Axon Clinician Platform</span>
          </div>
          <p>
            © {new Date().getFullYear()} McMillan General Services. Built for licensed healthcare
            professionals.
          </p>
        </div>
      </footer>
    </div>
  );
}
