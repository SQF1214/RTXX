import { ChevronLeft, ChevronRight, LogOut } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { useAuthStore } from "@/features/auth/store";

export function Topbar({
  sidebarHidden,
  onToggleSidebar,
}: {
  sidebarHidden: boolean;
  onToggleSidebar: () => void;
}) {
  const user = useAuthStore((s) => s.user);
  const logout = useAuthStore((s) => s.logout);
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate("/login", { replace: true });
  }

  return (
    <header className="flex h-16 items-center justify-between border-b border-[#141D42] bg-[#141D42] px-6 text-white">
      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={onToggleSidebar}
          className="inline-flex h-7 min-w-9 items-center justify-center rounded-md border border-white/25 bg-white/10 px-2 text-white transition hover:bg-white/20"
          aria-label={sidebarHidden ? "Expand sidebar" : "Collapse sidebar"}
          title={sidebarHidden ? "Expand sidebar" : "Collapse sidebar"}
        >
          {sidebarHidden ? <ChevronRight className="h-4 w-4" /> : <ChevronLeft className="h-4 w-4" />}
        </button>
        <div className="text-sm font-semibold tracking-wide text-white/95">
          Real-Time Machine Control System
        </div>
      </div>
      <div className="flex items-center gap-3">
        <span className="text-sm text-white/90">{user?.email ?? "—"}</span>
        <Button
          variant="ghost"
          size="sm"
          onClick={handleLogout}
          className="text-white hover:bg-white/15 hover:text-white"
        >
          <LogOut className="mr-1 h-4 w-4" />
          Log out
        </Button>
      </div>
    </header>
  );
}
