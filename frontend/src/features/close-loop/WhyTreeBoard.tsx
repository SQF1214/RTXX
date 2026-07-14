import { useEffect, useLayoutEffect, useMemo, useRef, useState } from "react";
import { useMutation } from "@tanstack/react-query";
import { Loader2, Maximize2, Minus, Plus, Trash2, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Field, TextArea } from "@/features/close-loop/AlarmShared";
import { PhotoGallery } from "@/features/close-loop/WhyWhyPhotos";
import {
  TaskInput,
  WhyNode,
  createWhyNode,
  deleteNodePhoto,
  deleteWhyNode,
  updateWhyNode,
  uploadNodePhoto,
} from "@/features/close-loop/whyWhyReportApi";

const WHY_LEVEL_MAX = 6;
const WHY_DEFAULT_COLUMNS = 5;
const LAYOUT_COLUMN_COUNT = 5;

const HEADER_H = 40;
const CONTENT_PAD_Y = 10;
const COL_GAP = 8;
const COL_INNER_PAD = 12;
const BOX_H = 116;
const ROW_GAP = 14;

type PositionedNode = WhyNode & {
  posX: number;
  posY: number;
  boxW: number;
  hasSubtree: boolean;
  subtreeCollapsed: boolean;
  taskCount: number;
};

type Layout = {
  colW: number;
  canvasW: number;
  canvasH: number;
  levels: number[];
  nodes: PositionedNode[];
};

type ModalState =
  | { mode: "create"; parentId: number | null; level: number }
  | { mode: "edit"; node: WhyNode }
  | null;

function sortNodes(arr: WhyNode[]): WhyNode[] {
  return [...arr].sort((a, b) => (a.sort_order - b.sort_order) || (a.id - b.id));
}

function buildChildrenMap(nodes: WhyNode[]): Map<string, WhyNode[]> {
  const map = new Map<string, WhyNode[]>();
  for (const n of nodes) {
    const pid = n.parent_id == null ? "" : String(n.parent_id);
    if (!map.has(pid)) map.set(pid, []);
    map.get(pid)!.push(n);
  }
  for (const [k, arr] of map.entries()) map.set(k, sortNodes(arr));
  return map;
}

export function WhyTreeBoard({
  reportId,
  nodes,
  tasks,
  disabled,
  onChanged,
}: {
  reportId: number;
  nodes: WhyNode[];
  tasks: Pick<TaskInput, "why_node_id">[];
  disabled: boolean;
  onChanged: () => void;
}) {
  const wrapRef = useRef<HTMLDivElement>(null);
  const [containerW, setContainerW] = useState(0);
  const [collapsed, setCollapsed] = useState<Set<number>>(new Set());
  const [modal, setModal] = useState<ModalState>(null);
  const [fullscreen, setFullscreen] = useState(false);

  // Track container width for responsive columns.
  useEffect(() => {
    const el = wrapRef.current;
    if (!el) return;
    const update = () => setContainerW(el.clientWidth);
    update();
    const ro = new ResizeObserver(update);
    ro.observe(el);
    return () => ro.disconnect();
  }, [fullscreen]);

  // Prune collapsed set when nodes disappear.
  useEffect(() => {
    setCollapsed((prev) => {
      const valid = new Set(nodes.map((n) => n.id));
      let changed = false;
      const next = new Set<number>();
      for (const id of prev) {
        if (valid.has(id)) next.add(id);
        else changed = true;
      }
      return changed ? next : prev;
    });
  }, [nodes]);

  const hasRoot = nodes.some((n) => n.parent_id == null);

  const taskCountByNode = useMemo(() => {
    const m = new Map<number, number>();
    for (const t of tasks) {
      if (t.why_node_id != null) m.set(t.why_node_id, (m.get(t.why_node_id) ?? 0) + 1);
    }
    return m;
  }, [tasks]);

  const layout = useMemo<Layout>(
    () => computeLayout(nodes, collapsed, containerW, taskCountByNode),
    [nodes, collapsed, containerW, taskCountByNode],
  );

  const toggleCollapse = (id: number) =>
    setCollapsed((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });

  const board = (
    <div className={fullscreen ? "flex h-full min-h-0 flex-col" : ""}>
      <div className="mb-2 flex items-center justify-between">
        <span className="text-xs text-muted-foreground">
          {hasRoot ? "Click a box to edit · use › to add a deeper Why" : "Start by adding the root cause (Why 1)."}
        </span>
        <div className="flex items-center gap-2">
          {!disabled ? (
            <Button
              size="sm"
              disabled={hasRoot}
              title={hasRoot ? "A root Why already exists" : ""}
              onClick={() => setModal({ mode: "create", parentId: null, level: 1 })}
            >
              <Plus className="mr-1 h-4 w-4" />
              Add root Why
            </Button>
          ) : null}
          <Button size="sm" variant="outline" onClick={() => setFullscreen((v) => !v)}>
            {fullscreen ? <X className="mr-1 h-4 w-4" /> : <Maximize2 className="mr-1 h-4 w-4" />}
            {fullscreen ? "Exit" : "Fullscreen"}
          </Button>
        </div>
      </div>

      {nodes.length === 0 ? (
        <div className="rounded-md border border-dashed bg-slate-50 p-10 text-center text-sm text-muted-foreground">
          No Why nodes yet.
        </div>
      ) : (
        <div
          ref={wrapRef}
          className={
            "relative overflow-auto rounded-md border bg-slate-50 " +
            (fullscreen ? "min-h-0 flex-1" : "max-h-[560px]")
          }
        >
          <div className="relative" style={{ width: layout.canvasW, height: layout.canvasH + HEADER_H }}>
            {/* Column headers */}
            <div className="sticky top-0 z-10" style={{ height: HEADER_H }}>
              {layout.levels.map((lv) => (
                <div
                  key={`h-${lv}`}
                  className="absolute flex items-center justify-between rounded-t-md border-b border-slate-200 bg-white/90 px-3 backdrop-blur"
                  style={{
                    left: (lv - 1) * (layout.colW + COL_GAP),
                    width: layout.colW,
                    height: HEADER_H,
                  }}
                >
                  <span className="text-sm font-semibold text-slate-700">Why {lv}</span>
                  <span className="rounded-full bg-[#e0f2fe] px-2 text-[10px] font-bold text-[#004ea8]">L{lv}</span>
                </div>
              ))}
            </div>

            {/* Column backgrounds */}
            {layout.levels.map((lv) => (
              <div
                key={`bg-${lv}`}
                className="absolute bg-slate-100/40"
                style={{
                  left: (lv - 1) * (layout.colW + COL_GAP),
                  top: HEADER_H,
                  width: layout.colW,
                  height: layout.canvasH,
                }}
              />
            ))}

            {/* Connectors */}
            <Connectors layout={layout} />

            {/* Nodes */}
            {layout.nodes.map((node) => (
              <NodeBox
                key={node.id}
                node={node}
                disabled={disabled}
                onOpen={() => setModal({ mode: "edit", node })}
                onAddChild={() =>
                  setModal({ mode: "create", parentId: node.id, level: Math.min(WHY_LEVEL_MAX, node.level + 1) })
                }
                onToggle={() => toggleCollapse(node.id)}
              />
            ))}
          </div>
        </div>
      )}

      {modal ? (
        <WhyNodeModal
          reportId={reportId}
          state={modal}
          disabled={disabled}
          onClose={() => setModal(null)}
          onChanged={onChanged}
        />
      ) : null}
    </div>
  );

  if (fullscreen) {
    return (
      <div className="fixed inset-0 z-40 flex flex-col bg-white p-4">
        <div className="mb-2 flex items-center justify-between">
          <h3 className="text-base font-semibold text-slate-800">5-Why Analysis</h3>
        </div>
        {board}
      </div>
    );
  }

  return board;
}

function NodeBox({
  node,
  disabled,
  onOpen,
  onAddChild,
  onToggle,
}: {
  node: PositionedNode;
  disabled: boolean;
  onOpen: () => void;
  onAddChild: () => void;
  onToggle: () => void;
}) {
  const canAddChild = !disabled && node.level < WHY_LEVEL_MAX;
  return (
    <div className="absolute" style={{ left: node.posX, top: node.posY, width: node.boxW }}>
      <div
        role="button"
        tabIndex={0}
        onClick={onOpen}
        className={
          "relative flex cursor-pointer flex-col overflow-hidden rounded-md border bg-white shadow-sm transition-shadow hover:shadow-md " +
          (node.is_root_cause
            ? "border-rose-300 ring-1 ring-rose-200"
            : node.is_irrelevant
              ? "border-amber-200"
              : "border-slate-200")
        }
        style={{ height: BOX_H }}
      >
        {node.is_irrelevant ? (
          <svg
            className="pointer-events-none absolute inset-0 h-full w-full text-amber-400/70"
            viewBox="0 0 100 100"
            preserveAspectRatio="none"
            aria-hidden
          >
            <line x1="0" y1="0" x2="100" y2="100" stroke="currentColor" strokeWidth="1.5" />
          </svg>
        ) : null}

        {node.taskCount > 0 ? (
          <span className="absolute right-1.5 top-1.5 z-10 rounded-full bg-[#004ea8] px-1.5 text-[10px] font-bold text-white">
            {node.taskCount > 99 ? "99+" : node.taskCount}
          </span>
        ) : null}

        <div className="flex items-start gap-1 px-3 pt-2">
          <div className="min-w-0 flex-1 truncate text-sm font-semibold text-slate-800" title={node.title}>
            {node.title || `Why ${node.level}`}
          </div>
          {canAddChild ? (
            <button
              type="button"
              title="Add deeper Why"
              onMouseDown={(e) => e.stopPropagation()}
              onClick={(e) => {
                e.stopPropagation();
                onAddChild();
              }}
              className="shrink-0 rounded border border-slate-200 px-1.5 text-sm font-bold leading-5 text-slate-500 hover:bg-[#eff6ff] hover:text-[#004ea8]"
            >
              ›
            </button>
          ) : null}
        </div>

        <div className="mx-3 my-1 border-t border-dashed border-slate-200" />

        <div className="flex-1 overflow-hidden px-3 text-xs text-slate-500">
          <p className="line-clamp-2">{node.description || "No description"}</p>
        </div>

        <div className="flex items-center justify-between px-3 pb-2 text-[10px] font-semibold">
          <span className={node.is_root_cause ? "text-rose-600" : node.is_irrelevant ? "text-amber-600" : "text-transparent"}>
            {node.is_root_cause ? "Root cause" : node.is_irrelevant ? "Irrelevant" : "."}
          </span>
        </div>
      </div>

      {node.hasSubtree ? (
        <button
          type="button"
          title={node.subtreeCollapsed ? "Expand subtree" : "Collapse subtree"}
          onClick={onToggle}
          className="absolute -right-3 top-1/2 z-10 grid h-5 w-5 -translate-y-1/2 place-items-center rounded-full border border-slate-300 bg-white text-slate-500 shadow-sm hover:bg-slate-50"
        >
          {node.subtreeCollapsed ? <Plus className="h-3 w-3" /> : <Minus className="h-3 w-3" />}
        </button>
      ) : null}
    </div>
  );
}

function Connectors({ layout }: { layout: Layout }) {
  const byId = new Map(layout.nodes.map((n) => [n.id, n]));
  const paths: string[] = [];
  for (const child of layout.nodes) {
    if (child.parent_id == null) continue;
    const parent = byId.get(child.parent_id);
    if (!parent) continue;
    const x1 = parent.posX + parent.boxW;
    const y1 = parent.posY + BOX_H / 2;
    const x2 = child.posX;
    const y2 = child.posY + BOX_H / 2;
    const dx = Math.max(40, (x2 - x1) * 0.5);
    paths.push(`M ${x1} ${y1} C ${x1 + dx} ${y1}, ${x2 - dx} ${y2}, ${x2} ${y2}`);
  }
  return (
    <svg
      className="pointer-events-none absolute left-0 z-0"
      style={{ top: HEADER_H, width: layout.canvasW, height: layout.canvasH }}
      width={layout.canvasW}
      height={layout.canvasH}
    >
      {paths.map((d, i) => (
        <path key={i} d={d} fill="none" stroke="rgba(148,163,184,0.9)" strokeWidth={2} />
      ))}
    </svg>
  );
}

// --------------------------------------------------------------------------- //
// Tidy-tree layout (ported from the source whywhy board)
// --------------------------------------------------------------------------- //
function computeLayout(
  allNodes: WhyNode[],
  collapsed: Set<number>,
  containerW: number,
  taskCountByNode: Map<number, number>,
): Layout {
  // Visible nodes: hidden if any ancestor is collapsed.
  const byId = new Map(allNodes.map((n) => [n.id, n]));
  const isHidden = (n: WhyNode): boolean => {
    let p = n.parent_id == null ? null : byId.get(n.parent_id) ?? null;
    while (p) {
      if (collapsed.has(p.id)) return true;
      p = p.parent_id == null ? null : byId.get(p.parent_id) ?? null;
    }
    return false;
  };
  const visible = allNodes.filter((n) => !isHidden(n));

  // Levels: at least 5 columns, extend to deepest present level (cap 6).
  let maxLv = WHY_DEFAULT_COLUMNS;
  for (const n of allNodes) maxLv = Math.max(maxLv, Math.min(WHY_LEVEL_MAX, n.level));
  const levels = Array.from({ length: maxLv }, (_, i) => i + 1);

  // Column width derived as if always 5 columns.
  const targetTotalGap = COL_GAP * (LAYOUT_COLUMN_COUNT - 1);
  const baseMaxColW = 360;
  const minColW = 240;
  const fitColW = containerW > 0 ? Math.floor((containerW - targetTotalGap) / LAYOUT_COLUMN_COUNT) : baseMaxColW;
  let colW = Math.max(minColW, Math.min(baseMaxColW, fitColW));
  const boxW = Math.max(200, colW - COL_INNER_PAD * 2);

  const childrenMap = buildChildrenMap(visible);
  const getChildren = (id: number) => childrenMap.get(String(id)) ?? [];
  const fullChildrenMap = buildChildrenMap(allNodes);

  const roots = sortNodes(visible.filter((n) => n.parent_id == null && n.level === 1));
  const root = roots[0] ?? visible.find((n) => n.level === 1) ?? null;

  const pos = new Map<number, { x: number; y: number }>();
  for (const n of visible) {
    const lv = Math.min(WHY_LEVEL_MAX, Math.max(1, n.level));
    pos.set(n.id, { x: (lv - 1) * (colW + COL_GAP) + COL_INNER_PAD, y: 0 });
  }

  const subtreeHMemo = new Map<number, number>();
  const subtreeHeight = (id: number): number => {
    if (subtreeHMemo.has(id)) return subtreeHMemo.get(id)!;
    const kids = getChildren(id);
    let h = BOX_H;
    if (kids.length) {
      h = kids.map((k) => subtreeHeight(k.id)).reduce((a, b) => a + b, 0) + ROW_GAP * (kids.length - 1);
      h = Math.max(h, BOX_H);
    }
    subtreeHMemo.set(id, h);
    return h;
  };

  const assignY = (id: number, topY: number) => {
    const kids = getChildren(id);
    if (!kids.length) {
      const old = pos.get(id) ?? { x: 0, y: 0 };
      pos.set(id, { x: old.x, y: topY });
      return;
    }
    let cursor = topY;
    for (const k of kids) {
      assignY(k.id, cursor);
      cursor += subtreeHeight(k.id) + ROW_GAP;
    }
    const myY = topY + (subtreeHeight(id) - BOX_H) / 2;
    const old = pos.get(id) ?? { x: 0, y: 0 };
    pos.set(id, { x: old.x, y: myY });
  };

  if (root) {
    subtreeHeight(root.id);
    assignY(root.id, 0);
  } else {
    // Fallback: stack each level independently.
    const byLevel = new Map<number, WhyNode[]>(levels.map((lv) => [lv, []]));
    for (const n of visible) byLevel.get(Math.min(WHY_LEVEL_MAX, Math.max(1, n.level)))?.push(n);
    for (const lv of levels) {
      let y = 0;
      for (const n of sortNodes(byLevel.get(lv) ?? [])) {
        const old = pos.get(n.id) ?? { x: 0, y: 0 };
        pos.set(n.id, { x: old.x, y });
        y += BOX_H + ROW_GAP;
      }
    }
  }

  // Normalize vertical offset.
  let minTop = Infinity;
  for (const n of visible) {
    const p = pos.get(n.id);
    if (p) minTop = Math.min(minTop, p.y);
  }
  const shift = (Number.isFinite(minTop) ? CONTENT_PAD_Y - minTop : CONTENT_PAD_Y);
  let canvasH = 0;
  for (const n of visible) {
    const p = pos.get(n.id);
    if (!p) continue;
    p.y += shift;
    canvasH = Math.max(canvasH, p.y + BOX_H);
  }
  canvasH += CONTENT_PAD_Y;

  const canvasW = levels.length * colW + (levels.length - 1) * COL_GAP;

  const positioned: PositionedNode[] = sortNodes(visible).map((n) => {
    const p = pos.get(n.id) ?? { x: 0, y: 0 };
    const fullKids = fullChildrenMap.get(String(n.id)) ?? [];
    return {
      ...n,
      posX: p.x,
      posY: p.y + HEADER_H,
      boxW,
      hasSubtree: fullKids.length > 0,
      subtreeCollapsed: collapsed.has(n.id),
      taskCount: taskCountByNode.get(n.id) ?? 0,
    };
  });

  return { colW, canvasW, canvasH: Math.max(canvasH, BOX_H + CONTENT_PAD_Y * 2), levels, nodes: positioned };
}

// --------------------------------------------------------------------------- //
// Create / edit modal
// --------------------------------------------------------------------------- //
function WhyNodeModal({
  reportId,
  state,
  disabled,
  onClose,
  onChanged,
}: {
  reportId: number;
  state: NonNullable<ModalState>;
  disabled: boolean;
  onClose: () => void;
  onChanged: () => void;
}) {
  const isEdit = state.mode === "edit";
  const level = isEdit ? state.node.level : state.level;
  const [title, setTitle] = useState(isEdit ? state.node.title : "");
  const [description, setDescription] = useState(isEdit ? state.node.description ?? "" : "");
  const [irrelevant, setIrrelevant] = useState(isEdit ? state.node.is_irrelevant : false);

  const titleRef = useRef<HTMLInputElement>(null);
  useLayoutEffect(() => {
    titleRef.current?.focus();
  }, []);

  const settle = () => {
    onChanged();
    onClose();
  };

  const saveMut = useMutation({
    mutationFn: () => {
      const body = { title: title.trim(), description: description.trim() || null, is_irrelevant: irrelevant };
      if (isEdit) return updateWhyNode(state.node.id, body);
      return createWhyNode(reportId, { parent_id: state.parentId, ...body });
    },
    onSuccess: settle,
  });

  const delMut = useMutation({
    mutationFn: () => deleteWhyNode((state as { node: WhyNode }).node.id),
    onSuccess: settle,
  });

  const valid = title.trim().length > 0;
  const readOnly = disabled;

  return (
    <div className="fixed inset-0 z-50 grid place-items-center bg-slate-900/40 p-4">
      <div className="w-full max-w-md rounded-lg border bg-background shadow-xl">
        <div className="flex items-center justify-between border-b px-5 py-3">
          <h3 className="text-base font-semibold text-slate-800">
            {isEdit ? `Edit Why ${level}` : `Add Why ${level}`}
          </h3>
          <button type="button" onClick={onClose} className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700">
            <X className="h-4 w-4" />
          </button>
        </div>

        <form
          className="space-y-4 px-5 py-4"
          onSubmit={(e) => {
            e.preventDefault();
            if (valid && !readOnly && !saveMut.isPending) saveMut.mutate();
          }}
        >
          <Field label="Level">
            <Input value={`Why ${level}`} readOnly className="w-28 bg-slate-50" />
          </Field>
          <Field label="Cause / why statement" required>
            <Input
              ref={titleRef}
              value={title}
              disabled={readOnly}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Why did this happen?"
            />
          </Field>
          <Field label="Description">
            <TextArea value={description} disabled={readOnly} onChange={setDescription} rows={3} placeholder="Optional detail" />
          </Field>
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              checked={irrelevant}
              disabled={readOnly}
              onChange={(e) => setIrrelevant(e.target.checked)}
            />
            Mark as irrelevant cause
          </label>

          {isEdit ? (
            <Field label="Photos">
              <PhotoGallery
                photos={state.node.photos ?? []}
                disabled={readOnly}
                onUpload={(body) => uploadNodePhoto(state.node.id, body)}
                onDelete={(pid) => deleteNodePhoto(pid)}
                onChanged={onChanged}
              />
            </Field>
          ) : null}

          {saveMut.isError ? <p className="text-sm text-destructive">{(saveMut.error as Error).message}</p> : null}

          <div className="flex items-center justify-between pt-1">
            <div>
              {isEdit && !readOnly ? (
                <Button
                  type="button"
                  variant="outline"
                  className="text-red-600 hover:bg-red-50 hover:text-red-700"
                  disabled={delMut.isPending}
                  onClick={() => {
                    if (window.confirm("Delete this Why node and all of its children?")) delMut.mutate();
                  }}
                >
                  {delMut.isPending ? <Loader2 className="mr-1 h-4 w-4 animate-spin" /> : <Trash2 className="mr-1 h-4 w-4" />}
                  Delete
                </Button>
              ) : null}
            </div>
            <div className="flex gap-2">
              <Button type="button" variant="outline" onClick={onClose} disabled={saveMut.isPending}>
                {readOnly ? "Close" : "Cancel"}
              </Button>
              {!readOnly ? (
                <Button type="submit" disabled={!valid || saveMut.isPending}>
                  {saveMut.isPending ? <Loader2 className="mr-1 h-4 w-4 animate-spin" /> : null}
                  {isEdit ? "Save" : "Add"}
                </Button>
              ) : null}
            </div>
          </div>
        </form>
      </div>
    </div>
  );
}
