import { useState } from "react";
import { NavLink, useLocation } from "react-router-dom";
import { Activity, ChevronDown, ClipboardList, Cpu, Database, Factory, Layers3, LayoutDashboard, Network, RefreshCw, Settings, Users } from "lucide-react";
import { cn } from "@/lib/utils";

const goodyearLogo = new URL("../../assets/goodyearlogo.png", import.meta.url).href;

const NAV_ITEMS = [
  { to: "/close-loop", label: "Close Loop Management", icon: RefreshCw },
  { to: "/dashboard", label: "Dashboard", icon: LayoutDashboard },
  { to: "/plant-digital-twin", label: "Plant Digital Twin", icon: Network },
  { to: "/master-data", label: "Master Data", icon: Database },
  { to: "/user-roles", label: "User & Roles", icon: Users },
  { to: "/simulator", label: "Data Connection", icon: Activity },
  { to: "/machines", label: "Machines", icon: Cpu },
  { to: "/settings", label: "Settings", icon: Settings },
];

const KPI_ITEMS = [
  { to: "/kpi-record/plant", label: "Plant KPI", icon: Factory },
  { to: "/kpi-record/mu", label: "MU & HPT KPI", icon: Layers3 },
];

export function Sidebar() {
  const location = useLocation();
  const kpiActive = location.pathname.startsWith("/kpi-record");
  const [kpiOpen, setKpiOpen] = useState(kpiActive);

  return (
    <aside className="flex h-full w-64 flex-col border-r border-[#e2e8f0] bg-white">
      <div className="flex h-16 items-center border-b border-[#141D42] bg-[#141D42] px-3">
        <img src={goodyearLogo} alt="Goodyear" className="h-full max-h-14 w-full object-contain" />
      </div>
      <nav className="flex-1 overflow-y-auto overflow-x-hidden py-4">
        <div className="px-6 pb-2 text-[11px] font-semibold uppercase tracking-[0.06em] text-slate-400">Main Menu</div>

        {NAV_ITEMS.slice(0, 2).map((item) => (
          <NavItem key={item.to} {...item} />
        ))}

        <div className="pt-1">
          <button
            type="button"
            onClick={() => setKpiOpen((v) => !v)}
            className={cn(
              "flex min-h-[42px] w-full items-center gap-[10px] border-l-4 border-transparent px-5 text-left text-[14px] font-medium transition-colors",
              kpiActive
                ? "border-l-[#004ea8] bg-[#f8fafc] text-[#004ea8]"
                : "text-slate-600 hover:bg-[#f8fafc] hover:text-slate-900"
            )}
          >
            <ClipboardList className="h-4 w-4 shrink-0" />
            KPI Record
            <ChevronDown
              className={cn(
                "ml-auto h-3.5 w-3.5 shrink-0 transition-transform",
                kpiOpen ? "rotate-0" : "-rotate-90"
              )}
            />
          </button>
          {kpiOpen ? (
            <div>
              {KPI_ITEMS.map((item) => (
                <NavItem key={item.to} {...item} indented />
              ))}
            </div>
          ) : null}
        </div>

        <div className="pt-1">
          {NAV_ITEMS.slice(2).map((item) => (
            <NavItem key={item.to} {...item} />
          ))}
        </div>
      </nav>
      <div className="border-t p-3 text-xs text-muted-foreground">v0.1.0</div>
    </aside>
  );
}

function NavItem({
  to,
  label,
  icon: Icon,
  indented = false,
}: {
  to: string;
  label: string;
  icon: typeof LayoutDashboard;
  indented?: boolean;
}) {
  return (
    <NavLink
      to={to}
      className={({ isActive }) =>
        cn(
          "flex min-h-[42px] items-center gap-[10px] border-l-4 border-transparent px-5 text-left text-[14px] font-medium transition-colors",
          indented ? "pl-14 text-[13px] font-medium" : "",
          isActive
            ? "border-l-[#004ea8] bg-[#f8fafc] text-[#004ea8]"
            : "text-slate-600 hover:bg-[#f8fafc] hover:text-slate-900"
        )
      }
    >
      <Icon className="h-4 w-4 shrink-0" />
      {label}
    </NavLink>
  );
}
