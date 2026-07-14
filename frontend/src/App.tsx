import type { ReactNode } from "react";
import { lazy, Suspense } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import { LoginPage } from "@/features/auth/LoginPage";
import { useAuthStore } from "@/features/auth/store";
import { AppShell } from "@/components/layout/AppShell";
import { DashboardPage } from "@/features/dashboard/DashboardPage";
import { PlantKpiPage } from "@/features/kpi-record/PlantKpiPage";
import { MuKpiPage } from "@/features/kpi-record/MuKpiPage";
import { MasterDataPage } from "@/features/master-data/MasterDataPage";
import { SimulatorPage } from "@/features/simulator/SimulatorPage";
import { FormCenterPage } from "@/features/manual-forms/FormCenterPage";
import { Oee2HptFormPage, Oee2MachineFormPage } from "@/features/manual-forms/OEE2DatabaseFormPage";
import { CloseLoopPage } from "@/features/close-loop/CloseLoopPage";
import { InvestigationReportPage } from "@/features/close-loop/InvestigationReportPage";
import { InvestigationReportListPage } from "@/features/close-loop/InvestigationReportListPage";
import { WhyWhyAnalysisPage } from "@/features/close-loop/WhyWhyAnalysisPage";
import { WhyWhyTrackingPage } from "@/features/close-loop/WhyWhyTrackingPage";
import { KpiCountermeasureAnalysisPage } from "@/features/close-loop/KpiCountermeasureAnalysisPage";
import { UserRolesPage } from "@/features/user-roles/UserRolesPage";
import { UserInstructionPage } from "@/features/user-instruction/UserInstructionPage";
import { PlaceholderPage } from "@/components/layout/PlaceholderPage";

const PlantTwinPage = lazy(() =>
  import("@/features/plant-twin/PlantTwinPage").then((m) => ({ default: m.PlantTwinPage }))
);

function RequireAuth({ children }: { children: ReactNode }) {
  const token = useAuthStore((s) => s.token);
  if (!token) return <Navigate to="/login" replace />;
  return <>{children}</>;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        path="/"
        element={
          <RequireAuth>
            <AppShell />
          </RequireAuth>
        }
      >
        <Route index element={<Navigate to="/dashboard" replace />} />
        <Route path="close-loop" element={<CloseLoopPage />} />
        <Route path="close-loop/why-why" element={<WhyWhyAnalysisPage />} />
        <Route path="close-loop/why-why-tracking" element={<WhyWhyTrackingPage />} />
        <Route path="close-loop/investigation" element={<InvestigationReportListPage />} />
        <Route path="close-loop/analysis" element={<KpiCountermeasureAnalysisPage />} />
        <Route path="user-instruction" element={<UserInstructionPage />} />
        <Route path="close-loop/alarms/:alarmId/investigation" element={<InvestigationReportPage />} />
        <Route path="dashboard" element={<DashboardPage />} />
        <Route
          path="plant-machine-status-overview"
          element={
            <Suspense fallback={<div className="flex h-full items-center justify-center text-sm text-slate-400">Loading plant view…</div>}>
              <PlantTwinPage />
            </Suspense>
          }
        />
        <Route path="master-data" element={<MasterDataPage />} />
        <Route path="user-roles" element={<UserRolesPage />} />
        <Route path="kpi-record" element={<Navigate to="/kpi-record/plant" replace />} />
        <Route path="kpi-record/plant" element={<PlantKpiPage />} />
        <Route path="kpi-record/mu" element={<MuKpiPage />} />
        <Route path="forms" element={<FormCenterPage />} />
        <Route path="forms/oee2-machines" element={<Oee2MachineFormPage />} />
        <Route path="forms/oee2-hpt" element={<Oee2HptFormPage />} />
        <Route path="manual-data-entry" element={<Navigate to="/forms" replace />} />
        <Route path="simulator" element={<SimulatorPage />} />
        <Route path="settings" element={<PlaceholderPage title="System Settings" />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
