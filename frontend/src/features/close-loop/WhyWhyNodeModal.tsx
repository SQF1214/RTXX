import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Loader2, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Field, TextArea } from "@/features/close-loop/AlarmShared";
import { fetchMasterData } from "@/features/master-data/api";
import {
  ComponentNode,
  EquipmentNode,
  FailureModeNode,
  MachineNode,
  MachineTypeNode,
  NODE_KIND_LABEL,
  WhyWhyNodeKind,
  createComponent,
  createEquipment,
  createFailureMode,
  createMachine,
  createMachineType,
  updateComponent,
  updateEquipment,
  updateFailureMode,
  updateMachine,
  updateMachineType,
} from "@/features/close-loop/whyWhyReportApi";

export type NodeModalRequest =
  | { action: "create"; kind: WhyWhyNodeKind; parentId: number | null; parentLabel?: string }
  | { action: "edit"; kind: WhyWhyNodeKind; node: SelectedNodeData };

type SelectedNodeData = MachineTypeNode | MachineNode | ComponentNode | EquipmentNode | FailureModeNode;

const KIND_NEEDS_CODE: WhyWhyNodeKind[] = ["machine", "equipment"];
const KIND_HAS_DESCRIPTION: WhyWhyNodeKind[] = ["failure-mode"];

function nameLabelFor(kind: WhyWhyNodeKind): string {
  return kind === "failure-mode" ? "Failure mode" : "Name";
}
function initialValues(req: NodeModalRequest) {
  if (req.action === "create") {
    return { code: "", name: "", description: "", sortOrder: "0", hptId: "" };
  }
  const n = req.node;
  let code = "";
  let name = "";
  let description = "";
  let hptId = "";
  switch (req.kind) {
    case "machine-type":
      name = (n as MachineTypeNode).name;
      hptId = (n as MachineTypeNode).hpt_id != null ? String((n as MachineTypeNode).hpt_id) : "";
      break;
    case "component":
      name = (n as ComponentNode).name;
      break;
    case "machine":
    case "equipment": {
      const e = n as MachineNode | EquipmentNode;
      code = e.code;
      name = e.name ?? "";
      break;
    }
    case "failure-mode": {
      const fm = n as FailureModeNode;
      name = fm.failure_mode;
      description = fm.description ?? "";
      break;
    }
  }
  return { code, name, description, sortOrder: String(n.sort_order ?? 0), hptId };
}

export function WhyWhyNodeModal({
  request,
  onClose,
}: {
  request: NodeModalRequest;
  onClose: () => void;
}) {
  const qc = useQueryClient();
  const init = initialValues(request);
  const [code, setCode] = useState(init.code);
  const [name, setName] = useState(init.name);
  const [description, setDescription] = useState(init.description);
  const [sortOrder, setSortOrder] = useState(init.sortOrder);
  const [hptId, setHptId] = useState(init.hptId);

  const isMachineType = request.kind === "machine-type";
  const { data: masterData } = useQuery({
    queryKey: ["whywhy-md-hpts"],
    queryFn: () => fetchMasterData(""),
    enabled: isMachineType,
  });
  const hptOptions =
    masterData?.items.flatMap((p) =>
      p.manufacturing_units.flatMap((mu) =>
        mu.hpts.map((h) => ({ id: h.id, label: `${p.code} / ${mu.code} / ${h.code} · ${h.name}` })),
      ),
    ) ?? [];

  const needsCode = KIND_NEEDS_CODE.includes(request.kind);
  const hasDescription = KIND_HAS_DESCRIPTION.includes(request.kind);

  const mut = useMutation({
    mutationFn: async () => {
      const trimmedName = name.trim();
      const trimmedCode = code.trim() || null;
      const sort = Number(sortOrder) || 0;
      const desc = description.trim() || null;

      if (request.action === "create") {
        const pid = request.parentId;
        switch (request.kind) {
          case "machine-type":
            return createMachineType({
              code: trimmedCode,
              name: trimmedName,
              hpt_id: hptId ? Number(hptId) : null,
              sort_order: sort,
            });
          case "machine":
            return createMachine(pid!, { code: trimmedCode ?? "", name: trimmedName || null, sort_order: sort });
          case "component":
            return createComponent(pid!, { code: trimmedCode, name: trimmedName, sort_order: sort });
          case "equipment":
            return createEquipment(pid!, { code: trimmedCode ?? "", name: trimmedName || null, sort_order: sort });
          case "failure-mode":
            return createFailureMode(pid!, { code: trimmedCode, failure_mode: trimmedName, description: desc, sort_order: sort });
        }
      } else {
        const id = request.node.id;
        switch (request.kind) {
          case "machine-type":
            return updateMachineType(id, {
              code: trimmedCode,
              name: trimmedName,
              hpt_id: hptId ? Number(hptId) : null,
              sort_order: sort,
            });
          case "machine":
            return updateMachine(id, { code: trimmedCode ?? "", name: trimmedName || null, sort_order: sort });
          case "component":
            return updateComponent(id, { code: trimmedCode, name: trimmedName, sort_order: sort });
          case "equipment":
            return updateEquipment(id, { code: trimmedCode ?? "", name: trimmedName || null, sort_order: sort });
          case "failure-mode":
            return updateFailureMode(id, { code: trimmedCode, failure_mode: trimmedName, description: desc, sort_order: sort });
        }
      }
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["whywhy-tree"] });
      onClose();
    },
  });

  const valid = needsCode ? code.trim().length > 0 : name.trim().length > 0;
  const title =
    (request.action === "create" ? "New " : "Edit ") + NODE_KIND_LABEL[request.kind];

  return (
    <div
      className="fixed inset-0 z-50 grid place-items-center bg-slate-900/40 p-4"
    >
      <div
        className="w-full max-w-md rounded-lg border bg-background shadow-xl"
      >
        <div className="flex items-center justify-between border-b px-5 py-3">
          <h3 className="text-base font-semibold text-slate-800">{title}</h3>
          <button
            type="button"
            onClick={onClose}
            className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <form
          className="space-y-4 px-5 py-4"
          onSubmit={(e) => {
            e.preventDefault();
            if (valid && !mut.isPending) mut.mutate();
          }}
        >
          {request.action === "create" && request.parentLabel ? (
            <p className="rounded-md bg-slate-50 px-3 py-2 text-xs text-muted-foreground">
              Under: <span className="font-medium text-slate-700">{request.parentLabel}</span>
            </p>
          ) : null}

          {needsCode ? (
            <Field label="Code" required>
              <Input autoFocus value={code} onChange={(e) => setCode(e.target.value)} placeholder="e.g. EQ-001" />
            </Field>
          ) : (
            <Field label="Code">
              <Input autoFocus value={code} onChange={(e) => setCode(e.target.value)} placeholder="Optional code" />
            </Field>
          )}

          <Field label={nameLabelFor(request.kind)} required={!needsCode}>
            <Input
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder={nameLabelFor(request.kind)}
            />
          </Field>

          {hasDescription ? (
            <Field label="Description">
              <TextArea value={description} onChange={setDescription} rows={3} placeholder="Optional description" />
            </Field>
          ) : null}

          {isMachineType ? (
            <Field label="Mapped HPT (approval routing)">
              <select
                value={hptId}
                onChange={(e) => setHptId(e.target.value)}
                className="h-9 w-full rounded-md border border-input bg-background px-2 text-sm outline-none focus:border-[#004ea8]"
              >
                <option value="">— not mapped —</option>
                {hptOptions.map((o) => (
                  <option key={o.id} value={o.id}>
                    {o.label}
                  </option>
                ))}
              </select>
              <p className="mt-1 text-xs text-muted-foreground">
                Reports under this mixer are approved by users scoped to this HPT (and its MU / Plant).
              </p>
            </Field>
          ) : null}

          <Field label="Sort order">
            <Input
              type="number"
              value={sortOrder}
              onChange={(e) => setSortOrder(e.target.value)}
              className="w-28"
            />
          </Field>

          <div className="flex justify-end gap-2 pt-1">
            <Button type="button" variant="outline" onClick={onClose} disabled={mut.isPending}>
              Cancel
            </Button>
            <Button type="submit" disabled={!valid || mut.isPending}>
              {mut.isPending ? <Loader2 className="mr-1 h-4 w-4 animate-spin" /> : null}
              {request.action === "create" ? "Create" : "Save"}
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
}
