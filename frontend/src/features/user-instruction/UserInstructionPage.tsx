import {
  ArrowRight,
  BellRing,
  CheckCircle2,
  Cpu,
  Database,
  Gauge,
  GitBranch,
  LineChart,
  Radio,
  Rocket,
  ShieldCheck,
  Sparkles,
  Workflow,
} from "lucide-react";

type Stage = {
  n: number;
  icon: typeof Database;
  title: string;
  what: string;
  idea: string;
};

const STAGES: Stage[] = [
  {
    n: 1,
    icon: Database,
    title: "Equipment Master Data",
    what: "Model the plant as a living hierarchy — Plant → Manufacturing Unit → HPT → Machine.",
    idea: "One authoritative structure that every downstream module scopes to. No duplicated org models, no drift.",
  },
  {
    n: 2,
    icon: Radio,
    title: "Data Connection",
    what: "Onboard any signal, any source: manual entry forms, simulated series, or live Plant Data Hub MQTT topic subscriptions.",
    idea: "A source-agnostic data model. Manual, machine, and computed values are first-class citizens treated identically everywhere else.",
  },
  {
    n: 3,
    icon: Gauge,
    title: "Alarm Thresholds",
    what: "Per data point, define two-level yellow (warning) and red (critical) bands — for manual, automatic, and computed roll-up / aggregation KPIs alike.",
    idea: "Severity is intrinsic to the data, not bolted on later. The same limits drive live streaming and on-demand evaluation.",
  },
  {
    n: 4,
    icon: Workflow,
    title: "Handling Workflow Policy",
    what: "Decide up front how each severity must be handled — a quick acknowledge, an investigation report, or a full Why-Why analysis — and add rules that automatically escalate when a problem repeats (e.g. 3 red readings within the last 10).",
    idea: "The right response is agreed and configured before anything goes wrong, so when an alarm fires there is no debate about what to do next.",
  },
  {
    n: 5,
    icon: BellRing,
    title: "Alarm Generation",
    what: "When a value crosses a threshold the system opens an alarm and keeps it as a single living record — tracking its severity, how many times it has breached, and whether the reading has recovered.",
    idea: "A repeating or fluctuating issue stays one alarm instead of flooding the team with duplicates, so the real problems never get buried.",
  },
  {
    n: 6,
    icon: Sparkles,
    title: "Rule-Driven Follow-up",
    what: "Each alarm surfaces the exact action the policy demands as a single button — no guessing which flow to run.",
    idea: "The system routes accountability automatically. Operators act; they don't deliberate over process.",
  },
  {
    n: 7,
    icon: GitBranch,
    title: "Why-Why & Countermeasures",
    what: "Launch a structured 5-Why root-cause analysis linked to the alarm, then attach countermeasures with owners, levels, and a verification lifecycle.",
    idea: "Every fix is traceable to a root cause and a specific alarm — a searchable institutional memory of how problems were solved.",
  },
  {
    n: 8,
    icon: CheckCircle2,
    title: "Close the Loop",
    what: "The alarm auto-closes only once its Why-Why report is completed — approved through the flow and every countermeasure verified.",
    idea: "No premature closure. 'Done' means proven-done, with a full audit trail from detection to resolution.",
  },
  {
    n: 9,
    icon: LineChart,
    title: "Effectiveness Analysis",
    what: "Overlay countermeasures on the KPI trend and compare the before / after averages to quantify whether the fix actually moved the metric.",
    idea: "Closing the loop on the loop — did the countermeasure work? Evidence, not opinion, drives continuous improvement.",
  },
];

const PRINCIPLES: { icon: typeof ShieldCheck; title: string; body: string }[] = [
  {
    icon: Database,
    title: "Single source of truth",
    body: "A hierarchy-scoped master data model anchors every KPI, alarm, and analysis to the same organizational reality.",
  },
  {
    icon: Radio,
    title: "Source-agnostic ingestion",
    body: "Manual forms, MQTT topics, and computed roll-ups share one pipeline — new sources plug in without reworking downstream logic.",
  },
  {
    icon: Workflow,
    title: "Governance as configuration",
    body: "Response playbooks and escalation live as editable policy, so best practice is enforced consistently and evolves without code.",
  },
  {
    icon: BellRing,
    title: "Signal, not noise",
    body: "Edge-triggered deduplication and two-level severity keep attention on what matters and prevent alarm fatigue.",
  },
  {
    icon: ShieldCheck,
    title: "Accountability by design",
    body: "Approval flows and countermeasure verification put a human in the loop with enforced, role-scoped sign-off.",
  },
  {
    icon: LineChart,
    title: "End-to-end traceability",
    body: "KPI → alarm → root cause → countermeasure → measured outcome. Every link is captured and navigable.",
  },
];

const ROADMAP: string[] = [
  "Real-time push over WebSocket to replace polling for instant shop-floor awareness.",
  "ML-driven anomaly detection and adaptive thresholds that learn each asset's normal behavior.",
  "Countermeasure recommendation engine that mines historical Why-Why reports for proven fixes.",
  "CMMS / Work Order integration so countermeasures dispatch and close maintenance jobs.",
  "Countermeasure ROI & cost tracking to prioritize by financial impact.",
  "Cross-plant benchmarking and executive roll-up dashboards.",
  "Mobile-first operator experience for capture and verification at the machine.",
  "Hardened SSO, RBAC, and full audit logging for enterprise deployment.",
];

export function UserInstructionPage() {
  return (
    <div className="h-full min-h-0 overflow-auto bg-slate-50">
      {/* Hero */}
      <div className="relative overflow-hidden bg-gradient-to-br from-[#0b1533] via-[#141D42] to-[#004ea8] px-8 py-14 text-white">
        <div className="pointer-events-none absolute -right-24 -top-24 h-72 w-72 rounded-full bg-white/5 blur-2xl" />
        <div className="pointer-events-none absolute -bottom-24 left-1/3 h-72 w-72 rounded-full bg-[#004ea8]/30 blur-3xl" />
        <div className="relative mx-auto max-w-6xl">
          <div className="inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/10 px-3 py-1 text-xs font-medium uppercase tracking-[0.2em] text-white/80">
            <Sparkles className="h-3.5 w-3.5" /> Prototype Walkthrough
          </div>
          <h1 className="mt-5 text-4xl font-bold leading-tight sm:text-5xl">
            Digital Daily Management System
          </h1>
          <p className="mt-2 text-xl font-light text-white/80">
            A closed-loop platform for continuous improvement.
          </p>
          <p className="mt-6 max-w-3xl text-sm leading-relaxed text-white/70">
            From modeling the plant, to connecting data of every kind, to detecting problems,
            driving the right analysis, and proving the fix worked — this prototype turns raw
            machine signals into a governed, auditable improvement cycle.
          </p>
          <div className="mt-8 flex flex-wrap gap-6 text-sm">
            <HeroStat icon={Cpu} label="Assets & KPIs" value="Modeled" />
            <HeroStat icon={Radio} label="Data Sources" value="Manual · MQTT · Computed" />
            <HeroStat icon={GitBranch} label="Every Alarm" value="Traced to a Root Cause" />
            <HeroStat icon={CheckCircle2} label="Closed Loop" value="Countermeasure Verified" />
          </div>
        </div>
      </div>

      <div className="mx-auto max-w-6xl px-8 py-12">
        {/* Journey stepper */}
        <SectionHeading eyebrow="The Journey" title="Nine stages, one closed loop" />
        <div className="mb-14 flex flex-wrap items-center gap-2">
          {STAGES.map((s, i) => (
            <div key={s.n} className="flex items-center gap-2">
              <div className="flex items-center gap-2 rounded-full border border-slate-200 bg-white px-3 py-1.5 shadow-sm">
                <span className="flex h-5 w-5 items-center justify-center rounded-full bg-[#004ea8] text-[11px] font-bold text-white">
                  {s.n}
                </span>
                <span className="text-xs font-medium text-slate-700">{s.title}</span>
              </div>
              {i < STAGES.length - 1 ? <ArrowRight className="h-4 w-4 text-slate-300" /> : null}
            </div>
          ))}
        </div>

        {/* Stage cards */}
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {STAGES.map((s) => (
            <div
              key={s.n}
              className="group relative overflow-hidden rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition-shadow hover:shadow-md"
            >
              <div className="absolute right-4 top-4 text-5xl font-black text-slate-100 transition-colors group-hover:text-[#004ea8]/10">
                {String(s.n).padStart(2, "0")}
              </div>
              <div className="relative">
                <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#004ea8]/10 text-[#004ea8]">
                  <s.icon className="h-5 w-5" />
                </div>
                <h3 className="mt-4 text-base font-semibold text-slate-800">{s.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-slate-600">{s.what}</p>
                <div className="mt-3 border-t border-dashed border-slate-200 pt-3">
                  <p className="text-[11px] font-semibold uppercase tracking-wide text-[#004ea8]">
                    Design idea
                  </p>
                  <p className="mt-1 text-xs leading-relaxed text-slate-500">{s.idea}</p>
                </div>
              </div>
            </div>
          ))}
        </div>

        {/* Design principles */}
        <div className="mt-16">
          <SectionHeading eyebrow="Why it's built this way" title="Design principles" />
          <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
            {PRINCIPLES.map((p) => (
              <div key={p.title} className="rounded-xl border border-slate-200 bg-white p-5">
                <div className="flex items-center gap-2">
                  <p.icon className="h-4 w-4 text-[#004ea8]" />
                  <h4 className="text-sm font-semibold text-slate-800">{p.title}</h4>
                </div>
                <p className="mt-2 text-xs leading-relaxed text-slate-500">{p.body}</p>
              </div>
            ))}
          </div>
        </div>

        {/* Roadmap */}
        <div className="mt-16">
          <SectionHeading eyebrow="Where it goes next" title="Enhancement roadmap" />
          <div className="rounded-2xl border border-slate-200 bg-gradient-to-br from-white to-slate-50 p-6">
            <div className="mb-4 flex items-center gap-2 text-[#004ea8]">
              <Rocket className="h-5 w-5" />
              <span className="text-sm font-semibold">From prototype to production platform</span>
            </div>
            <ul className="grid gap-3 sm:grid-cols-2">
              {ROADMAP.map((r) => (
                <li key={r} className="flex items-start gap-2 text-sm text-slate-600">
                  <ArrowRight className="mt-0.5 h-4 w-4 shrink-0 text-[#004ea8]" />
                  <span>{r}</span>
                </li>
              ))}
            </ul>
          </div>
        </div>

        <p className="mt-12 text-center text-xs text-slate-400">
          This is an explanatory overview of the current prototype. Flows, thresholds, and analytics
          shown throughout the app are fully interactive.
        </p>
      </div>
    </div>
  );
}

function HeroStat({ icon: Icon, label, value }: { icon: typeof Cpu; label: string; value: string }) {
  return (
    <div className="flex items-center gap-3">
      <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-white/10">
        <Icon className="h-5 w-5 text-white/90" />
      </div>
      <div>
        <div className="text-[11px] uppercase tracking-wide text-white/50">{label}</div>
        <div className="text-sm font-semibold text-white/90">{value}</div>
      </div>
    </div>
  );
}

function SectionHeading({ eyebrow, title }: { eyebrow: string; title: string }) {
  return (
    <div className="mb-6">
      <div className="text-xs font-semibold uppercase tracking-[0.2em] text-[#004ea8]">{eyebrow}</div>
      <h2 className="mt-1 text-2xl font-bold text-slate-800">{title}</h2>
    </div>
  );
}
