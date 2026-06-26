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
import { CloseLoopPage } from "@/features/close-loop/CloseLoopPage";
import { InvestigationReportPage } from "@/features/close-loop/InvestigationReportPage";
import { WhyWhyAnalysisPage } from "@/features/close-loop/WhyWhyAnalysisPage";
import { UserRolesPage } from "@/features/user-roles/UserRolesPage";
import { PlaceholderPage } from "@/components/layout/PlaceholderPage";

const PlantTwinPage = lazy(() =>
  import("@/features/plant-twin/PlantTwinPage").then((m) => ({ default: m.PlantTwinPage }))
);
const PlantTwinPageV2 = lazy(() =>
  import("@/features/plant-twin/PlantTwinPageV2").then((m) => ({ default: m.PlantTwinPageV2 }))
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
        <Route path="close-loop/investigation" element={<PlaceholderPage title="Investigation Report" />} />
        <Route path="close-loop/alarms/:alarmId/investigation" element={<InvestigationReportPage />} />
        <Route path="dashboard" element={<DashboardPage />} />
        <Route
          path="plant-digital-twin"
          element={
            <Suspense fallback={<div className="flex h-full items-center justify-center text-sm text-slate-400">Loading plant view…</div>}>
              <PlantTwinPage />
            </Suspense>
          }
        />
        <Route
          path="plant-digital-twin-v2"
          element={
            <Suspense fallback={<div className="flex h-full items-center justify-center text-sm text-slate-400">Loading plant view (PDF)…</div>}>
              <PlantTwinPageV2 />
            </Suspense>
          }
        />
        <Route path="master-data" element={<MasterDataPage />} />
        <Route path="user-roles" element={<UserRolesPage />} />
        <Route path="kpi-record" element={<Navigate to="/kpi-record/plant" replace />} />
        <Route path="kpi-record/plant" element={<PlantKpiPage />} />
        <Route path="kpi-record/mu" element={<MuKpiPage />} />
        <Route path="simulator" element={<SimulatorPage />} />
        <Route path="settings" element={<PlaceholderPage title="System Settings" />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
