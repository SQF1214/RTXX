import { WhyWhyReportWorkspace } from "@/features/close-loop/WhyWhyReportWorkspace";

/**
 * Standalone Why-Why Report workspace (master-data driven, versioned reports).
 * Reachable from the sidebar "Why-Why Analysis" entry at /close-loop/why-why.
 */
export function WhyWhyAnalysisPage() {
  return <WhyWhyReportWorkspace />;
}
