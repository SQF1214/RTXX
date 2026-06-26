import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  FileText,
  GitBranch,
  Loader2,
  Pencil,
  Plus,
  Trash2,
  Zap,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { formatTime } from "@/features/close-loop/AlarmShared";
import { WhyWhyTreePanel } from "@/features/close-loop/WhyWhyTreePanel";
import { WhyWhyReportDetail } from "@/features/close-loop/WhyWhyReportDetail";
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
    const label = treeNodeLabel(sel.kind, sel.node);
    if (window.confirm(`Delete "${label}" and all of its children / reports?`)) {
      delMut.mutate({ kind: sel.kind, id: sel.node.id });
    }
  };

  const selectedKey = selection ? treeNodeKey(selection.kind, selection.id) : null;

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <div className="border-b bg-background px-6 py-4">
        <h1 className="flex items-center gap-2 text-xl font-semibold text-slate-800">
          <GitBranch className="h-5 w-5 text-violet-600" />
          Why-Why Report
        </h1>
        <p className="mt-1 text-sm text-muted-foreground">
          Structured 5-Why root-cause analysis per equipment failure mode.
        </p>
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
            <p className="text-xs font-medium uppercase tracking-wide text-violet-600">{NODE_KIND_LABEL[kind]}</p>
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
                className="flex w-full items-center gap-2 rounded-md border px-3 py-2 text-left text-sm hover:border-violet-300 hover:bg-violet-50/40"
              >
                <Zap className="h-4 w-4 shrink-0 text-violet-500" />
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
          <p className="text-xs font-medium uppercase tracking-wide text-violet-600">Failure Mode</p>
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
  const submitted = report.status === "submitted";
  const { total, done, pending_verification } = report.task_summary;
  return (
    <li>
      <button
        type="button"
        onClick={onOpen}
        className="flex w-full items-center gap-3 rounded-md border bg-white px-4 py-3 text-left hover:border-violet-300 hover:bg-violet-50/40"
      >
        <FileText className="h-5 w-5 shrink-0 text-violet-500" />
        <div className="min-w-0 flex-1">
          <div className="flex items-center gap-2">
            <span className="truncate font-medium text-slate-800">{report.title}</span>
            <span className="shrink-0 rounded bg-slate-100 px-1.5 text-[10px] font-bold text-slate-500">v{report.version}</span>
          </div>
          <div className="mt-0.5 flex flex-wrap items-center gap-x-3 text-xs text-muted-foreground">
            <span>{report.reporter ? `By ${report.reporter}` : "No reporter"}</span>
            <span>Updated {formatTime(report.updated_at)}</span>
            <span>
              Tasks {done}/{total}
              {pending_verification > 0 ? ` · ${pending_verification} pending` : ""}
            </span>
          </div>
        </div>
        <span
          className={
            "shrink-0 rounded-full px-2.5 py-1 text-xs font-semibold " +
            (submitted ? "bg-emerald-100 text-emerald-700" : "bg-slate-100 text-slate-600")
          }
        >
          {submitted ? "Submitted" : "Draft"}
        </span>
      </button>
    </li>
  );
}
