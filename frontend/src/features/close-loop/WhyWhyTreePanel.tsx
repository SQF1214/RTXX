import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { ChevronDown, ChevronRight, Cpu, Layers, Loader2, Plus, Settings2, Wrench, Zap } from "lucide-react";
import { cn } from "@/lib/utils";
import {
  ComponentNode,
  EquipmentNode,
  FailureModeNode,
  MachineNode,
  MachineTypeNode,
  SelectedTreeNode,
  getTree,
  treeNodeKey,
} from "@/features/close-loop/whyWhyReportApi";

export function WhyWhyTreePanel({
  selectedKey,
  onSelect,
  onAddRoot,
}: {
  selectedKey: string | null;
  onSelect: (sel: SelectedTreeNode) => void;
  onAddRoot: () => void;
}) {
  const { data, isLoading } = useQuery({ queryKey: ["whywhy-tree"], queryFn: getTree });
  const [expanded, setExpanded] = useState<Record<string, boolean>>({});

  const toggle = (key: string) => setExpanded((e) => ({ ...e, [key]: !e[key] }));
  const isOpen = (key: string) => expanded[key] ?? false;
  const expandAll = (keys: string[]) =>
    setExpanded((e) => {
      const next = { ...e };
      for (const k of keys) next[k] = true;
      return next;
    });

  const shared: RowShared = { isOpen, toggle, expandAll, selectedKey, onSelect };

  return (
    <div className="flex h-full min-h-0 flex-col">
      <div className="flex items-center justify-between border-b px-3 py-2">
        <span className="flex items-center gap-1.5 text-sm font-semibold text-slate-700">
          <Settings2 className="h-4 w-4 text-[#004ea8]" />
          Master Data
        </span>
        <button
          type="button"
          onClick={onAddRoot}
          className="inline-flex items-center gap-1 rounded-md border border-slate-200 px-2 py-1 text-xs text-slate-600 hover:bg-slate-50"
        >
          <Plus className="h-3.5 w-3.5" />
          Machine
        </button>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto p-2 text-sm">
        {isLoading ? (
          <div className="flex items-center gap-2 px-2 py-4 text-muted-foreground">
            <Loader2 className="h-4 w-4 animate-spin" /> Loading…
          </div>
        ) : !data || data.items.length === 0 ? (
          <p className="px-2 py-6 text-center text-xs text-muted-foreground">
            No machines yet. Click “+ Machine” to start.
          </p>
        ) : (
          data.items.map((mt) => <MachineTypeRow key={mt.id} node={mt} s={shared} />)
        )}
      </div>
    </div>
  );
}

interface RowShared {
  isOpen: (k: string) => boolean;
  toggle: (k: string) => void;
  expandAll: (keys: string[]) => void;
  selectedKey: string | null;
  onSelect: (sel: SelectedTreeNode) => void;
}

function machineTypeSubtreeKeys(node: MachineTypeNode): string[] {
  const keys = [treeNodeKey("machine-type", node.id)];
  for (const m of node.machines) keys.push(...machineSubtreeKeys(m));
  return keys;
}

function machineSubtreeKeys(node: MachineNode): string[] {
  const keys = [treeNodeKey("machine", node.id)];
  for (const c of node.components) keys.push(...componentSubtreeKeys(c));
  return keys;
}

function componentSubtreeKeys(node: ComponentNode): string[] {
  const keys = [treeNodeKey("component", node.id)];
  for (const eq of node.equipments) keys.push(...equipmentSubtreeKeys(eq));
  return keys;
}

function equipmentSubtreeKeys(node: EquipmentNode): string[] {
  return [treeNodeKey("equipment", node.id)];
}

function StatBadges({ fmCount, open }: { fmCount: number; open: number }) {
  return (
    <span className="flex shrink-0 items-center gap-1">
      {fmCount > 0 ? (
        <span className="rounded-full bg-slate-100 px-1.5 text-[10px] font-semibold text-slate-500" title={`${fmCount} failure mode(s)`}>
          FM {fmCount}
        </span>
      ) : null}
      {open > 0 ? (
        <span className="rounded-full bg-amber-100 px-1.5 text-[10px] font-semibold text-amber-700" title={`${open} unapproved report(s)`}>
          {open}
        </span>
      ) : null}
    </span>
  );
}

function NodeRow({
  depth,
  icon,
  label,
  hasChildren,
  open,
  active,
  onToggle,
  onClick,
  onDoubleClick,
  trailing,
}: {
  depth: number;
  icon?: React.ReactNode;
  label: React.ReactNode;
  hasChildren: boolean;
  open?: boolean;
  active?: boolean;
  onToggle?: () => void;
  onClick: () => void;
  onDoubleClick?: () => void;
  trailing?: React.ReactNode;
}) {
  return (
    <div
      onDoubleClick={onDoubleClick}
      className={cn(
        "flex items-center gap-1 rounded-md px-1 py-1 hover:bg-slate-50",
        active && "bg-[#eff6ff] hover:bg-[#eff6ff]",
      )}
      style={{ paddingLeft: depth * 14 + 4 }}
    >
      {hasChildren ? (
        <button
          type="button"
          onClick={onToggle}
          className="shrink-0 rounded p-0.5 text-slate-400 hover:text-slate-700"
        >
          {open ? <ChevronDown className="h-3.5 w-3.5" /> : <ChevronRight className="h-3.5 w-3.5" />}
        </button>
      ) : (
        <span className="w-[18px] shrink-0" />
      )}
      {icon ? <span className="shrink-0 text-slate-400">{icon}</span> : null}
      <button
        type="button"
        onClick={onClick}
        className={cn("flex-1 truncate text-left", active ? "font-medium text-[#004ea8]" : "text-slate-700")}
      >
        {label}
      </button>
      {trailing}
    </div>
  );
}

function MachineTypeRow({ node, s }: { node: MachineTypeNode; s: RowShared }) {
  const key = treeNodeKey("machine-type", node.id);
  const open = s.isOpen(key);
  return (
    <div>
      <NodeRow
        depth={0}
        icon={<Layers className="h-4 w-4" />}
        label={node.name || node.code}
        hasChildren={node.machines.length > 0}
        open={open}
        active={s.selectedKey === key}
        onToggle={() => s.toggle(key)}
        onDoubleClick={() => s.expandAll(machineTypeSubtreeKeys(node))}
        onClick={() => s.onSelect({ kind: "machine-type", node })}
        trailing={<StatBadges fmCount={node.failure_mode_count} open={node.open_report_count} />}
      />
      {open ? node.machines.map((m) => <MachineRow key={m.id} node={m} s={s} />) : null}
    </div>
  );
}

function MachineRow({ node, s }: { node: MachineNode; s: RowShared }) {
  const key = treeNodeKey("machine", node.id);
  const open = s.isOpen(key);
  const label = node.name || node.code;
  return (
    <div>
      <NodeRow
        depth={1}
        icon={<Cpu className="h-4 w-4" />}
        label={label}
        hasChildren={node.components.length > 0}
        open={open}
        active={s.selectedKey === key}
        onToggle={() => s.toggle(key)}
        onDoubleClick={() => s.expandAll(machineSubtreeKeys(node))}
        onClick={() => s.onSelect({ kind: "machine", node })}
        trailing={<StatBadges fmCount={node.failure_mode_count} open={node.open_report_count} />}
      />
      {open ? node.components.map((c) => <ComponentRow key={c.id} node={c} s={s} />) : null}
    </div>
  );
}

function ComponentRow({ node, s }: { node: ComponentNode; s: RowShared }) {
  const key = treeNodeKey("component", node.id);
  const open = s.isOpen(key);
  return (
    <div>
      <NodeRow
        depth={2}
        icon={<Wrench className="h-4 w-4" />}
        label={node.name || node.code}
        hasChildren={node.equipments.length > 0}
        open={open}
        active={s.selectedKey === key}
        onToggle={() => s.toggle(key)}
        onDoubleClick={() => s.expandAll(componentSubtreeKeys(node))}
        onClick={() => s.onSelect({ kind: "component", node })}
        trailing={<StatBadges fmCount={node.failure_mode_count} open={node.open_report_count} />}
      />
      {open ? node.equipments.map((eq) => <EquipmentRow key={eq.id} node={eq} s={s} />) : null}
    </div>
  );
}

function EquipmentRow({ node, s }: { node: EquipmentNode; s: RowShared }) {
  const key = treeNodeKey("equipment", node.id);
  const open = s.isOpen(key);
  const label = node.name || node.code;
  return (
    <div>
      <NodeRow
        depth={3}
        icon={<Cpu className="h-4 w-4" />}
        label={label}
        hasChildren={node.failure_modes.length > 0}
        open={open}
        active={s.selectedKey === key}
        onToggle={() => s.toggle(key)}
        onDoubleClick={() => s.expandAll(equipmentSubtreeKeys(node))}
        onClick={() => s.onSelect({ kind: "equipment", node })}
        trailing={<StatBadges fmCount={node.failure_mode_count} open={node.open_report_count} />}
      />
      {open ? node.failure_modes.map((fm) => <FailureModeRow key={fm.id} node={fm} s={s} />) : null}
    </div>
  );
}

function FailureModeRow({ node, s }: { node: FailureModeNode; s: RowShared }) {
  const key = treeNodeKey("failure-mode", node.id);
  return (
    <NodeRow
      depth={4}
      icon={<Zap className="h-4 w-4" />}
      label={node.failure_mode}
      hasChildren={false}
      active={s.selectedKey === key}
      onClick={() => s.onSelect({ kind: "failure-mode", node })}
      trailing={
        node.report_count > 0 ? (
          <span
            className="shrink-0 rounded-full bg-slate-100 px-1.5 text-[10px] font-semibold text-slate-500"
            title={`${node.report_count} report(s), ${node.open_report_count} draft`}
          >
            {node.open_report_count > 0 ? `${node.open_report_count}/${node.report_count}` : node.report_count}
          </span>
        ) : null
      }
    />
  );
}
