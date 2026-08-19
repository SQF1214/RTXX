import { useEffect, useState } from "react";
import { NavLink, useLocation } from "react-router-dom";
import { Activity, AlertTriangle, BarChart3, BookOpen, CalendarDays, ChevronDown, ClipboardList, Database, Factory, FileSearch, Gauge, GitBranch, LayoutDashboard, Network, RefreshCw, Settings, Users } from "lucide-react";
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
  { to: "/plant-machine-status-overview", label: "Plant Machine Status Overview", icon: Network },
  { to: "/master-data", label: "Machine Master Data", icon: Database },
  {
    to: "/team-shift-arrangement",
    label: "Team Shift Arrangement",
    icon: CalendarDays,
  },
  { to: "/user-roles", label: "User & Roles", icon: Users },
  { to: "/user-instruction", label: "User Instruction", icon: BookOpen },
];

const CLOSE_LOOP_ITEMS: NavEntry[] = [
  { to: "/close-loop", label: "Warning & Alerts", icon: AlertTriangle, end: true },
  {
    label: "Why-Why Analysis",
    icon: GitBranch,
    children: [
      { to: "/close-loop/why-why", label: "Why-Why", icon: GitBranch },
      { to: "/close-loop/why-why-tracking", label: "Why-Why Tracking", icon: ClipboardList },
    ],
  },
  { to: "/close-loop/investigation", label: "Investigation Report", icon: FileSearch },
  { to: "/close-loop/analysis", label: "KPI History & Countermeasures", icon: Activity },
];

const DASHBOARD_ITEMS: NavEntry[] = [
  {
    to: "/dashboard/alert-analysis",
    label: "Alert Handling Analysis",
    icon: BarChart3,
  },
  { to: "/dashboard/mixer", label: "Mixer", icon: Factory },
  { to: "/dashboard/extruder", label: "Extruder", icon: Gauge },
  { to: "/dashboard/calendar", label: "Calendar", icon: CalendarDays },
];

const SYSTEM_SETTINGS_ITEMS: NavEntry[] = [
  {
    to: "/settings/alarm-sensor",
    label: "Alarm & Sensor Settings",
    icon: Settings,
  },
];

export function Sidebar() {
  const location = useLocation();
  const dashboardActive = location.pathname.startsWith("/dashboard");
  const closeLoopActive = location.pathname.startsWith("/close-loop");
  const systemSettingsActive = location.pathname.startsWith("/settings");
  const [dashboardOpen, setDashboardOpen] = useState(dashboardActive);
  const [closeLoopOpen, setCloseLoopOpen] = useState(closeLoopActive);
  const [systemSettingsOpen, setSystemSettingsOpen] = useState(
    systemSettingsActive,
  );

  // Keep a group expanded whenever the user navigates into one of its routes,
  // so the open state never desyncs from the active route (which otherwise made
  // the first click on the header a no-op).
  useEffect(() => {
    if (closeLoopActive) setCloseLoopOpen(true);
  }, [closeLoopActive]);
  useEffect(() => {
    if (dashboardActive) setDashboardOpen(true);
  }, [dashboardActive]);
  useEffect(() => {
    if (systemSettingsActive) setSystemSettingsOpen(true);
  }, [systemSettingsActive]);

  return (
    <aside className="flex h-full w-64 flex-col border-r border-[#e2e8f0] bg-white">
      <div className="flex h-16 items-center border-b border-[#141D42] bg-[#141D42] px-3">
        <img src={goodyearLogo} alt="Goodyear" className="h-full max-h-14 w-full object-contain" />
      </div>
      <nav className="flex-1 overflow-y-auto overflow-x-hidden py-4">
        <div className="px-6 pb-2 text-[11px] font-semibold uppercase tracking-[0.06em] text-slate-400">Main Menu</div>

        <NavDropdown
          label="Dashboard"
          icon={LayoutDashboard}
          active={dashboardActive}
          open={dashboardOpen}
          onToggle={() => setDashboardOpen((value) => !value)}
          items={DASHBOARD_ITEMS}
        />

        {NAV_ITEMS.slice(0, 1).map((item) => (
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

        <div className="pt-1">
          {NAV_ITEMS.slice(1, 4).map((item) => (
            <NavItem key={item.to} {...item} />
          ))}
          <NavDropdown
            label="System Settings"
            icon={Settings}
            active={systemSettingsActive}
            open={systemSettingsOpen}
            onToggle={() => setSystemSettingsOpen((value) => !value)}
            items={SYSTEM_SETTINGS_ITEMS}
          />
          {NAV_ITEMS.slice(4).map((item) => (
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
          {items.map((item) => (
            <NavEntryNode key={item.to || item.label} entry={item} level={1} />
          ))}
        </div>
      ) : null}
    </div>
  );
}

function NavEntryNode({ entry, level }: { entry: NavEntry; level: 1 | 2 | 3 }) {
  const location = useLocation();
  const hasChildren = !!entry.children && entry.children.length > 0;
  const selfActive = !!entry.to && location.pathname === entry.to;
  const childActive = hasChildren ? isEntryActive(entry.children!, location.pathname) : false;
  const active = selfActive || childActive;
  const [open, setOpen] = useState(active);

  useEffect(() => {
    if (active) setOpen(true);
  }, [active]);

  if (!hasChildren && entry.to) {
    return <NavItem to={entry.to} label={entry.label} icon={entry.icon} indentLevel={level} end={entry.end} />;
  }

  const Icon = entry.icon;

  return (
    <div>
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        className={cn(
          "flex min-h-[42px] w-full items-center gap-[10px] border-l-4 border-transparent pr-5 text-left text-[13px] font-medium transition-colors",
          level === 1 ? "pl-14" : level === 2 ? "pl-[88px]" : "pl-[122px] text-[12px]",
          active
            ? "border-l-[#004ea8] bg-[#f8fafc] text-[#004ea8]"
            : "text-slate-600 hover:bg-[#f8fafc] hover:text-slate-900"
        )}
      >
        <Icon className="h-4 w-4 shrink-0" />
        {entry.to ? (
          <NavLink to={entry.to} className="truncate" onClick={(e) => e.stopPropagation()}>
            {entry.label}
          </NavLink>
        ) : (
          <span className="truncate">{entry.label}</span>
        )}
        <ChevronDown
          className={cn(
            "ml-auto h-3.5 w-3.5 shrink-0 transition-transform",
            open ? "rotate-0" : "-rotate-90"
          )}
        />
      </button>
      {open && hasChildren ? (
        <div>
          {entry.children!.map((child) => (
            <NavEntryNode
              key={child.to || child.label}
              entry={child}
              level={level === 1 ? 2 : 3}
            />
          ))}
        </div>
      ) : null}
    </div>
  );
}

function isEntryActive(entries: NavEntry[], pathname: string): boolean {
  for (const entry of entries) {
    if (entry.to && pathname.startsWith(entry.to)) return true;
    if (entry.children && isEntryActive(entry.children, pathname)) return true;
  }
  return false;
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
  indentLevel?: 0 | 1 | 2 | 3;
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
          indentLevel === 3 ? "pl-[122px] text-[12px] font-medium" : "",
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
