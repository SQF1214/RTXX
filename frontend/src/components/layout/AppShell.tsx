import { Outlet } from "react-router-dom";
import { useState } from "react";
import { Sidebar } from "@/components/layout/Sidebar";
import { Topbar } from "@/components/layout/Topbar";

export function AppShell() {
  const [sidebarHidden, setSidebarHidden] = useState(false);

  return (
    <div className="flex h-full w-full overflow-hidden">
      {!sidebarHidden ? <Sidebar /> : null}
      <div className="flex h-full min-w-0 flex-1 flex-col">
        <Topbar
          sidebarHidden={sidebarHidden}
          onToggleSidebar={() => setSidebarHidden((prev) => !prev)}
        />
        <main className="min-h-0 min-w-0 flex-1 overflow-hidden bg-muted/20">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
