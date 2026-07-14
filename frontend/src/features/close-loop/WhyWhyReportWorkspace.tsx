import { useEffect, useMemo, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  FileText,
  GitBranch,
  Loader2,
  Pencil,
  Plus,
  Settings,
  Trash2,
  Zap,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { formatTime } from "@/features/close-loop/AlarmShared";
import { WhyWhyTreePanel } from "@/features/close-loop/WhyWhyTreePanel";
import { WhyWhyReportDetail } from "@/features/close-loop/WhyWhyReportDetail";
import { WhyWhyApprovalSettings } from "@/features/close-loop/WhyWhyApprovalSettings";
import { WhyWhyNodeModal, NodeModalRequest } from "@/features/close-loop/WhyWhyNodeModal";
import {
  CHILD_KIND,
  EquipmentNode,
  FailureModeNode,
  NODE_KIND_LABEL,
  ReportListItem,
  SelectedTreeNode,
  WhyWhyNodeKind,
  createReport,
  deleteComponent,
  deleteEquipment,
  deleteFailureMode,
  deleteMachine,
  deleteMachineType,
  findTreeNode,
  getTree,
  listReports,
  treeNodeKey,
  treeNodeLabel,
} from "@/features/close-loop/whyWhyReportApi";

type SelectionRef = { kind: WhyWhyNodeKind; id: number };

function deleteNodeApi(kind: WhyWhyNodeKind, id: number) {
  switch (kind) {
    case "machine-type":
      return deleteMachineType(id);
    case "machine":
      return deleteMachine(id);
    case "component":
      return deleteComponent(id);
    case "equipment":
      return deleteEquipment(id);
    case "failure-mode":
      return deleteFailureMode(id);
  }
}

export function WhyWhyReportWorkspace() {
  const qc = useQueryClient();
  const { data: tree } = useQuery({ queryKey: ["whywhy-tree"], queryFn: getTree });
  const [selection, setSelection] = useState<SelectionRef | null>(null);
  const [openReportId, setOpenReportId] = useState<number | null>(null);
  const [modal, setModal] = useState<NodeModalRequest | null>(null);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<SelectedTreeNode | null>(null);

  // Deep-link: /close-loop/why-why?report=<id> opens that report directly
  // (used when starting a Why-Why analysis from an alarm event).
  const [searchParams, setSearchParams] = useSearchParams();
  useEffect(() => {
    const rid = searchParams.get("report");
    if (rid) {
      setOpenReportId(Number(rid));
      const next = new URLSearchParams(searchParams);
      next.delete("report");
      setSearchParams(next, { replace: true });
    }
  }, [searchParams, setSearchParams]);

  const selected = useMemo<SelectedTreeNode | null>(
    () => (selection ? findTreeNode(tree, selection.kind, selection.id) : null),
    [tree, selection],
  );

  const handleSelect = (sel: SelectedTreeNode) => {
    setSelection({ kind: sel.kind, id: sel.node.id });
    setOpenReportId(null);
  };

  const delMut = useMutation({
    mutationFn: ({ kind, id }: SelectionRef) => deleteNodeApi(kind, id),
    onSuccess: (_res, vars) => {
      qc.invalidateQueries({ queryKey: ["whywhy-tree"] });
      if (selection && selection.kind === vars.kind && selection.id === vars.id) {
        setSelection(null);
        setOpenReportId(null);
      }
    },
  });

  const confirmDelete = (sel: SelectedTreeNode) => {
    setDeleteTarget(sel);
  };

  const selectedKey = selection ? treeNodeKey(selection.kind, selection.id) : null;

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <div className="border-b bg-background px-6 py-4">
        <div className="flex items-start justify-between gap-3">
          <div>
            <h1 className="flex items-center gap-2 text-xl font-semibold text-slate-800">
              <GitBranch className="h-5 w-5 text-[#004ea8]" />
              Why-Why Report
            </h1>
            <p className="mt-1 text-sm text-muted-foreground">
              Structured 5-Why root-cause analysis per equipment failure mode.
            </p>
          </div>
          <Button variant="outline" size="sm" onClick={() => setSettingsOpen(true)}>
            <Settings className="mr-1 h-4 w-4" /> Approval settings
          </Button>
        </div>
      </div>

      <div className="flex min-h-0 flex-1">
        <aside className="w-72 shrink-0 border-r bg-white">
          <WhyWhyTreePanel
            selectedKey={selectedKey}
            onSelect={handleSelect}
            onAddRoot={() => setModal({ action: "create", kind: "machine-type", parentId: null })}
          />
        </aside>

        <main className="min-w-0 flex-1 overflow-hidden">
          {openReportId != null ? (
            <WhyWhyReportDetail reportId={openReportId} onBack={() => setOpenReportId(null)} />
          ) : selected?.kind === "failure-mode" ? (
            <ReportListPanel
              failureMode={selected.node}
              onOpenReport={setOpenReportId}
              onEdit={() => setModal({ action: "edit", kind: "failure-mode", node: selected.node })}
              onDelete={() => confirmDelete(selected)}
            />
          ) : selected ? (
            <NodeDetailPanel
              selected={selected}
              onSelectChild={handleSelect}
              onAddChild={() => {
                const childKind = CHILD_KIND[selected.kind];
                if (childKind) {
                  setModal({
                    action: "create",
                    kind: childKind,
                    parentId: selected.node.id,
                    parentLabel: treeNodeLabel(selected.kind, selected.node),
                  });
                }
              }}
              onEdit={() => setModal({ action: "edit", kind: selected.kind, node: selected.node })}
              onDelete={() => confirmDelete(selected)}
            />
          ) : (
            <div className="grid h-full place-items-center p-10 text-center text-sm text-muted-foreground">
              <div>
                <GitBranch className="mx-auto mb-3 h-10 w-10 text-slate-300" />
                Select a node from the tree to manage it, or a failure mode to view its Why-Why reports.
              </div>
            </div>
          )}
        </main>
      </div>

      {modal ? <WhyWhyNodeModal request={modal} onClose={() => setModal(null)} /> : null}
      {settingsOpen ? <WhyWhyApprovalSettings onClose={() => setSettingsOpen(false)} /> : null}
      {deleteTarget ? (
        <DeleteNodeModal
          target={deleteTarget}
          pending={delMut.isPending}
          onCancel={() => setDeleteTarget(null)}
          onConfirm={() => {
            delMut.mutate(
              { kind: deleteTarget.kind, id: deleteTarget.node.id },
              { onSuccess: () => setDeleteTarget(null) },
            );
          }}
        />
      ) : null}
    </div>
  );
}

function DeleteNodeModal({
  target,
  pending,
  onCancel,
  onConfirm,
}: {
  target: SelectedTreeNode;
  pending: boolean;
  onCancel: () => void;
  onConfirm: () => void;
}) {
  const label = treeNodeLabel(target.kind, target.node);
  const reportCount = (target.node as { report_count?: number }).report_count ?? 0;
  const blocked = reportCount > 0;
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
      <div className="w-full max-w-md rounded-lg bg-white p-5 shadow-xl">
        <h3 className="text-base font-semibold text-slate-800">Delete {NODE_KIND_LABEL[target.kind]}</h3>
        {blocked ? (
          <p className="mt-2 text-sm text-slate-600">
            <span className="font-medium">“{label}”</span> has {reportCount} related Why-Why report(s) in its subtree.
            Please delete those reports first.
          </p>
        ) : (
          <p className="mt-2 text-sm text-slate-600">
            Delete <span className="font-medium">“{label}”</span> and all of its children? This cannot be undone.
          </p>
        )}
        <div className="mt-4 flex justify-end gap-2">
          <Button variant="outline" size="sm" onClick={onCancel} disabled={pending}>
            {blocked ? "Close" : "Cancel"}
          </Button>
          {!blocked ? (
            <Button size="sm" className="bg-red-600 hover:bg-red-700" disabled={pending} onClick={onConfirm}>
              {pending ? <Loader2 className="mr-1 h-4 w-4 animate-spin" /> : null}
              Delete
            </Button>
          ) : null}
        </div>
      </div>
    </div>
  );
}

function NodeDetailPanel({
  selected,
  onSelectChild,
  onAddChild,
  onEdit,
  onDelete,
}: {
  selected: SelectedTreeNode;
  onSelectChild: (sel: SelectedTreeNode) => void;
  onAddChild: () => void;
  onEdit: () => void;
  onDelete: () => void;
}) {
  const { kind, node } = selected;
  const childKind = CHILD_KIND[kind];
  const code = "code" in node ? node.code : null;
  const name = kind === "machine-type" || kind === "component"
    ? (node as { name: string }).name
    : "name" in node
      ? (node as { name: string | null }).name
      : null;
  const description = "description" in node ? (node as { description: string | null }).description : null;

  return (
    <div className="h-full overflow-y-auto p-6">
      <div className="mx-auto max-w-2xl space-y-4">
        <div className="flex items-start justify-between gap-3 rounded-lg border bg-white p-5">
          <div className="min-w-0">
            <p className="text-xs font-medium uppercase tracking-wide text-[#004ea8]">{NODE_KIND_LABEL[kind]}</p>
            <h2 className="mt-1 truncate text-lg font-semibold text-slate-800">
              {treeNodeLabel(kind, node)}
            </h2>
          </div>
          <div className="flex shrink-0 items-center gap-2">
            {childKind ? (
              <Button size="sm" onClick={onAddChild}>
                <Plus className="mr-1 h-4 w-4" />
                Add {NODE_KIND_LABEL[childKind]}
              </Button>
            ) : null}
            <Button size="sm" variant="outline" onClick={onEdit}>
              <Pencil className="mr-1 h-4 w-4" />
              Edit
            </Button>
            <Button
              size="sm"
              variant="outline"
              className="text-red-600 hover:bg-red-50 hover:text-red-700"
              onClick={onDelete}
            >
              <Trash2 className="mr-1 h-4 w-4" />
              Delete
            </Button>
          </div>
        </div>

        <dl className="grid grid-cols-[120px_1fr] gap-x-4 gap-y-2 rounded-lg border bg-white p-5 text-sm">
          <dt className="text-muted-foreground">Sort order</dt>
          <dd className="text-slate-700">{node.sort_order ?? 0}</dd>
          {code != null ? (
            <>
              <dt className="text-muted-foreground">Code</dt>
              <dd className="text-slate-700">{code || "—"}</dd>
            </>
          ) : null}
          {name != null ? (
            <>
              <dt className="text-muted-foreground">Name</dt>
              <dd className="text-slate-700">{name || "—"}</dd>
            </>
          ) : null}
          {description != null ? (
            <>
              <dt className="text-muted-foreground">Description</dt>
              <dd className="whitespace-pre-wrap text-slate-700">{description || "—"}</dd>
            </>
          ) : null}
        </dl>

        {kind === "equipment" ? (
          <FailureModeList equipment={node as EquipmentNode} onSelectChild={onSelectChild} onAddChild={onAddChild} />
        ) : null}
      </div>
    </div>
  );
}

function FailureModeList({
  equipment,
  onSelectChild,
  onAddChild,
}: {
  equipment: EquipmentNode;
  onSelectChild: (sel: SelectedTreeNode) => void;
  onAddChild: () => void;
}) {
  return (
    <div className="rounded-lg border bg-white p-5">
      <div className="mb-3 flex items-center justify-between">
        <h3 className="text-sm font-semibold text-slate-700">Failure modes</h3>
        <Button size="sm" variant="outline" onClick={onAddChild}>
          <Plus className="mr-1 h-4 w-4" />
          Add
        </Button>
      </div>
      {equipment.failure_modes.length === 0 ? (
        <p className="text-sm text-muted-foreground">No failure modes yet.</p>
      ) : (
        <ul className="space-y-1">
          {equipment.failure_modes.map((fm) => (
            <li key={fm.id}>
              <button
                type="button"
                onClick={() => onSelectChild({ kind: "failure-mode", node: fm })}
                className="flex w-full items-center gap-2 rounded-md border px-3 py-2 text-left text-sm hover:border-[#004ea8]/40 hover:bg-[#eff6ff]"
              >
                <Zap className="h-4 w-4 shrink-0 text-[#004ea8]" />
                <span className="flex-1 truncate text-slate-700">
                  {fm.code ? `${fm.code} · ${fm.failure_mode}` : fm.failure_mode}
                </span>
                {fm.report_count > 0 ? (
                  <span className="shrink-0 rounded-full bg-slate-100 px-2 text-[10px] font-semibold text-slate-500">
                    {fm.report_count}
                  </span>
                ) : null}
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

function ReportListPanel({
  failureMode,
  onOpenReport,
  onEdit,
  onDelete,
}: {
  failureMode: FailureModeNode;
  onOpenReport: (id: number) => void;
  onEdit: () => void;
  onDelete: () => void;
}) {
  const qc = useQueryClient();
  const { data: reports = [], isLoading } = useQuery({
    queryKey: ["whywhy-reports", failureMode.id],
    queryFn: () => listReports(failureMode.id),
  });

  const createMut = useMutation({
    mutationFn: () => createReport(failureMode.id, {}),
    onSuccess: (res) => {
      qc.invalidateQueries({ queryKey: ["whywhy-reports", failureMode.id] });
      qc.invalidateQueries({ queryKey: ["whywhy-tree"] });
      onOpenReport(res.id);
    },
  });

  return (
    <div className="flex h-full min-h-0 flex-col">
      <div className="flex items-center justify-between gap-3 border-b bg-background px-5 py-3">
        <div className="min-w-0">
          <p className="text-xs font-medium uppercase tracking-wide text-[#004ea8]">Failure Mode</p>
          <h2 className="truncate text-base font-semibold text-slate-800">
            {failureMode.code ? `${failureMode.code} · ${failureMode.failure_mode}` : failureMode.failure_mode}
          </h2>
          {failureMode.description ? (
            <p className="truncate text-xs text-muted-foreground">{failureMode.description}</p>
          ) : null}
        </div>
        <div className="flex shrink-0 items-center gap-2">
          <Button size="sm" variant="outline" onClick={onEdit}>
            <Pencil className="mr-1 h-4 w-4" />
            Edit
          </Button>
          <Button
            size="sm"
            variant="outline"
            className="text-red-600 hover:bg-red-50 hover:text-red-700"
            onClick={onDelete}
          >
            <Trash2 className="mr-1 h-4 w-4" />
            Delete
          </Button>
          <Button size="sm" disabled={createMut.isPending} onClick={() => createMut.mutate()}>
            {createMut.isPending ? <Loader2 className="mr-1 h-4 w-4 animate-spin" /> : <Plus className="mr-1 h-4 w-4" />}
            New report
          </Button>
        </div>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto p-5">
        {isLoading ? (
          <div className="flex items-center gap-2 text-sm text-muted-foreground">
            <Loader2 className="h-4 w-4 animate-spin" /> Loading…
          </div>
        ) : reports.length === 0 ? (
          <div className="rounded-md border border-dashed bg-white p-10 text-center text-sm text-muted-foreground">
            No reports yet. Click “New report” to start a Why-Why analysis.
          </div>
        ) : (
          <ul className="space-y-2">
            {reports.map((r) => (
              <ReportCard key={r.id} report={r} onOpen={() => onOpenReport(r.id)} />
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}

function ReportCard({ report, onOpen }: { report: ReportListItem; onOpen: () => void }) {
  const statusMeta = REPORT_STATUS_META[report.status_display] ??
    REPORT_STATUS_META[report.status] ?? { label: report.status, className: "bg-slate-100 text-slate-600" };
  const actionMeta = ACTION_META[report.action_key] ?? null;
  const { total, done, pending_verification, latest_completed_at, latest_planned_due_date } = report.task_summary;
  return (
    <li>
      <button
        type="button"
        onClick={onOpen}
        className="flex w-full items-center gap-3 rounded-md border bg-white px-4 py-3 text-left hover:border-[#004ea8]/40 hover:bg-[#eff6ff]"
      >
        <FileText className="h-5 w-5 shrink-0 text-[#004ea8]" />
        <div className="min-w-0 flex-1">
          <div className="flex items-center gap-2">
            <span className="truncate font-medium text-slate-800">{report.title}</span>
            <span className="shrink-0 rounded bg-slate-100 px-1.5 text-[10px] font-bold text-slate-500">v{report.version}</span>
            {actionMeta ? (
              <span className={"shrink-0 rounded-full px-1.5 py-0.5 text-[10px] font-medium " + actionMeta.className}>
                {actionMeta.label}
              </span>
            ) : null}
          </div>
          <div className="mt-0.5 flex flex-wrap items-center gap-x-3 text-xs text-muted-foreground">
            <span>{report.reporter ? `By ${report.reporter}` : "No reporter"}</span>
            <span>Updated {formatTime(report.updated_at)}</span>
            <span>
              Tasks {done}/{total}
              {pending_verification > 0 ? ` · ${pending_verification} pending` : ""}
            </span>
            {latest_planned_due_date ? <span>Latest plan {latest_planned_due_date}</span> : null}
            {latest_completed_at ? <span>Latest done {latest_completed_at.slice(0, 10)}</span> : null}
          </div>
        </div>
        <span className={"shrink-0 rounded-full px-2.5 py-1 text-xs font-semibold " + statusMeta.className}>
          {statusMeta.label}
        </span>
      </button>
    </li>
  );
}

const REPORT_STATUS_META: Record<string, { label: string; className: string }> = {
  draft: { label: "Draft", className: "bg-slate-100 text-slate-600" },
  pending_approval: { label: "Pending approval", className: "bg-amber-100 text-amber-700" },
  approved: { label: "Approved", className: "bg-emerald-100 text-emerald-700" },
  completed: { label: "Completed", className: "bg-emerald-100 text-emerald-700" },
  revision_required: { label: "Revision required", className: "bg-red-100 text-red-700" },
};

const ACTION_META: Record<string, { label: string; className: string }> = {
  none: { label: "No action", className: "bg-slate-100 text-slate-500" },
  overdue: { label: "Overdue", className: "bg-red-100 text-red-700" },
  done: { label: "Done", className: "bg-emerald-100 text-emerald-700" },
  pending_verification: { label: "Pending verify", className: "bg-amber-100 text-amber-700" },
  progress: { label: "In progress", className: "bg-blue-100 text-blue-700" },
};
