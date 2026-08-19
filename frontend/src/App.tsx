import type { ReactNode } from "react";
import { lazy, Suspense } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import { LoginPage } from "@/features/auth/LoginPage";
import { useAuthStore } from "@/features/auth/store";
import { AppShell } from "@/components/layout/AppShell";
import { MasterDataPage } from "@/features/master-data/MasterDataPage";
import { CloseLoopPage } from "@/features/close-loop/CloseLoopPage";
import { AlarmDetailPage } from "@/features/close-loop/AlarmDetailDialog";
import { InvestigationReportPage } from "@/features/close-loop/InvestigationReportPage";
import { InvestigationReportListPage } from "@/features/close-loop/InvestigationReportListPage";
import { WhyWhyAnalysisPage } from "@/features/close-loop/WhyWhyAnalysisPage";
import { WhyWhyTrackingPage } from "@/features/close-loop/WhyWhyTrackingPage";
import { KpiCountermeasureAnalysisPage } from "@/features/close-loop/KpiCountermeasureAnalysisPage";
import { UserRolesPage } from "@/features/user-roles/UserRolesPage";
import { UserInstructionPage } from "@/features/user-instruction/UserInstructionPage";
import { AlertHandlingAnalysisPage } from "@/features/dashboard/AlertHandlingAnalysisPage";
import { MachineCategoryDashboardPage } from "@/features/dashboard/MachineCategoryDashboardPage";
import { SystemSettingsPage } from "@/features/system-settings/SystemSettingsPage";
import { TeamShiftArrangementPage } from "@/features/team-shift-arrangement/TeamShiftArrangementPage";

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
        <Route index element={<Navigate to="/plant-machine-status-overview" replace />} />
        <Route
          path="dashboard"
          element={<Navigate to="/dashboard/alert-analysis" replace />}
        />
        <Route
          path="dashboard/alert-analysis"
          element={<AlertHandlingAnalysisPage />}
        />
        <Route
          path="dashboard/mixer"
          element={<MachineCategoryDashboardPage category="mixer" />}
        />
        <Route
          path="dashboard/extruder"
          element={<MachineCategoryDashboardPage category="extruder" />}
        />
        <Route
          path="dashboard/calendar"
          element={<MachineCategoryDashboardPage category="calendar" />}
        />
        <Route path="close-loop" element={<CloseLoopPage />} />
        <Route path="close-loop/alarms/:alarmId" element={<AlarmDetailPage />} />
        <Route path="close-loop/why-why" element={<WhyWhyAnalysisPage />} />
        <Route path="close-loop/why-why-tracking" element={<WhyWhyTrackingPage />} />
        <Route path="close-loop/investigation" element={<InvestigationReportListPage />} />
        <Route path="close-loop/analysis" element={<KpiCountermeasureAnalysisPage />} />
        <Route path="user-instruction" element={<UserInstructionPage />} />
        <Route path="close-loop/alarms/:alarmId/investigation" element={<InvestigationReportPage />} />
        <Route
          path="plant-machine-status-overview"
          element={
            <Suspense fallback={<div className="flex h-full items-center justify-center text-sm text-slate-400">Loading plant view…</div>}>
              <PlantTwinPage />
            </Suspense>
          }
        />
        <Route path="master-data" element={<MasterDataPage />} />
        <Route
          path="team-shift-arrangement"
          element={<TeamShiftArrangementPage />}
        />
        <Route path="user-roles" element={<UserRolesPage />} />
        <Route
          path="settings"
          element={<Navigate to="/settings/alarm-sensor" replace />}
        />
        <Route
          path="settings/alarm-sensor"
          element={<SystemSettingsPage />}
        />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
