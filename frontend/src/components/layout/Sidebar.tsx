import { useState } from "react";
import { NavLink, useLocation } from "react-router-dom";
import { Activity, AlertTriangle, ChevronDown, ClipboardList, Database, FileSearch, Factory, GitBranch, Layers3, LayoutDashboard, Network, RefreshCw, Settings, Users } from "lucide-react";
import { cn } from "@/lib/utils";

const goodyearLogo = new URL("../../assets/goodyearlogo.png", import.meta.url).href;

type NavEntry = {
  to?: string;
  label: string;
  icon: typeof LayoutDashboard;
  end?: boolean;
  children?: NavEntry[];
};

const NAV_ITEMS = [
  { to: "/plant-digital-twin", label: "Plant Digital Twin", icon: Network },
  { to: "/plant-digital-twin-v2", label: "Plant Digital Twin (PDF)", icon: Network },
  { to: "/dashboard", label: "Dashboard", icon: LayoutDashboard },
  { to: "/simulator", label: "Data Connection & Setting", icon: Activity },
  { to: "/master-data", label: "Machine Master Data", icon: Database },
  { to: "/user-roles", label: "User & Roles", icon: Users },
  { to: "/settings", label: "System Settings", icon: Settings },
];

const CLOSE_LOOP_ITEMS: NavEntry[] = [
  { to: "/close-loop", label: "Warning & Alerts", icon: AlertTriangle, end: true },
  {
    label: "Why-Why Analysis",
    icon: GitBranch,
    children: [{ to: "/close-loop/why-why", label: "RE Why-Why", icon: GitBranch }],
  },
  { to: "/close-loop/investigation", label: "Investigation Report", icon: FileSearch },
];

const KPI_ITEMS = [
  { to: "/kpi-record/plant", label: "Plant KPI", icon: Factory },
  { to: "/kpi-record/mu", label: "MU & HPT KPI", icon: Layers3 },
];

export function Sidebar() {
  const location = useLocation();
  const closeLoopActive = location.pathname.startsWith("/close-loop");
  const kpiActive = location.pathname.startsWith("/kpi-record");
  const [closeLoopOpen, setCloseLoopOpen] = useState(closeLoopActive);
  const [kpiOpen, setKpiOpen] = useState(kpiActive);

  return (
    <aside className="flex h-full w-64 flex-col border-r border-[#e2e8f0] bg-white">
      <div className="flex h-16 items-center border-b border-[#141D42] bg-[#141D42] px-3">
        <img src={goodyearLogo} alt="Goodyear" className="h-full max-h-14 w-full object-contain" />
      </div>
      <nav className="flex-1 overflow-y-auto overflow-x-hidden py-4">
        <div className="px-6 pb-2 text-[11px] font-semibold uppercase tracking-[0.06em] text-slate-400">Main Menu</div>

        {NAV_ITEMS.slice(0, 3).map((item) => (
          <NavItem key={item.to} {...item} />
        ))}

        <NavDropdown
          label="Close Loop Management"
          icon={RefreshCw}
          active={closeLoopActive}
          open={closeLoopOpen}
          onToggle={() => setCloseLoopOpen((v) => !v)}
          items={CLOSE_LOOP_ITEMS}
        />

        <NavDropdown
          label="Manual Data Entry"
          icon={ClipboardList}
          active={kpiActive}
          open={kpiOpen}
          onToggle={() => setKpiOpen((v) => !v)}
          items={KPI_ITEMS}
        />

        <div className="pt-1">
          {NAV_ITEMS.slice(3).map((item) => (
            <NavItem key={item.to} {...item} />
          ))}
        </div>
      </nav>
      <div className="border-t p-3 text-xs text-muted-foreground">v0.1.0</div>
    </aside>
  );
}

function NavDropdown({
  label,
  icon: Icon,
  active,
  open,
  onToggle,
  items,
}: {
  label: string;
  icon: typeof LayoutDashboard;
  active: boolean;
  open: boolean;
  onToggle: () => void;
  items: NavEntry[];
}) {
  return (
    <div className="pt-1">
      <button
        type="button"
        onClick={onToggle}
        className={cn(
          "flex min-h-[42px] w-full items-center gap-[10px] border-l-4 border-transparent px-5 text-left text-[14px] font-medium transition-colors",
          active
            ? "border-l-[#004ea8] bg-[#f8fafc] text-[#004ea8]"
            : "text-slate-600 hover:bg-[#f8fafc] hover:text-slate-900"
        )}
      >
        <Icon className="h-4 w-4 shrink-0" />
        {label}
        <ChevronDown
          className={cn(
            "ml-auto h-3.5 w-3.5 shrink-0 transition-transform",
            open ? "rotate-0" : "-rotate-90"
          )}
        />
      </button>
      {open ? (
        <div>
          {items.map((item) =>
            item.children ? (
              <NavSubDropdown key={item.label} label={item.label} icon={item.icon} entries={item.children} />
            ) : (
              <NavItem key={item.to} {...item} to={item.to!} indentLevel={1} />
            )
          )}
        </div>
      ) : null}
    </div>
  );
}

function NavSubDropdown({
  label,
  icon: Icon,
  entries,
}: {
  label: string;
  icon: typeof LayoutDashboard;
  entries: NavEntry[];
}) {
  const location = useLocation();
  const childActive = entries.some((c) => c.to && location.pathname.startsWith(c.to));
  const [open, setOpen] = useState(childActive);
  return (
    <div>
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        className={cn(
          "flex min-h-[42px] w-full items-center gap-[10px] border-l-4 border-transparent pl-14 pr-5 text-left text-[13px] font-medium transition-colors",
          childActive
            ? "border-l-[#004ea8] bg-[#f8fafc] text-[#004ea8]"
            : "text-slate-600 hover:bg-[#f8fafc] hover:text-slate-900"
        )}
      >
        <Icon className="h-4 w-4 shrink-0" />
        {label}
        <ChevronDown
          className={cn(
            "ml-auto h-3.5 w-3.5 shrink-0 transition-transform",
            open ? "rotate-0" : "-rotate-90"
          )}
        />
      </button>
      {open ? (
        <div>
          {entries.map((item) => (
            <NavItem key={item.to} {...item} to={item.to!} indentLevel={2} />
          ))}
        </div>
      ) : null}
    </div>
  );
}

function NavItem({
  to,
  label,
  icon: Icon,
  indentLevel = 0,
  end = false,
}: {
  to: string;
  label: string;
  icon: typeof LayoutDashboard;
  indentLevel?: 0 | 1 | 2;
  end?: boolean;
}) {
  return (
    <NavLink
      to={to}
      end={end}
      className={({ isActive }) =>
        cn(
          "flex min-h-[42px] items-center gap-[10px] border-l-4 border-transparent px-5 text-left text-[14px] font-medium transition-colors",
          indentLevel === 1 ? "pl-14 text-[13px] font-medium" : "",
          indentLevel === 2 ? "pl-[88px] text-[13px] font-medium" : "",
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
