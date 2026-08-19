import { useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ChevronRight, Cog, Copy, MapPin, Plus, Save, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  assignMachineStructure,
  createStructureTemplate,
  deleteMachineStructure,
  deleteStructureTemplate,
  fetchMachineStructure,
  fetchStructureTemplates,
  type HptItem,
  type MachineItem,
  type MachineStructurePayload,
  type MachineStructureTemplate,
  type StructureFunctionLocation,
  updateMachineStructure,
  updateStructureTemplate,
} from "@/features/master-data/api";

const emptyTemplate: MachineStructurePayload = {
  name: "",
  description: "",
  function_locations: [],
};

function cloneLocations(
  locations: StructureFunctionLocation[],
): StructureFunctionLocation[] {
  return locations.map((location) => ({
    id: location.id,
    name: location.name,
    display_order: location.display_order,
    equipments: location.equipments.map((equipment) => ({
      id: equipment.id,
      name: equipment.name,
      display_order: equipment.display_order,
    })),
  }));
}

function templateDraft(template: MachineStructureTemplate): MachineStructurePayload {
  return {
    name: template.name,
    description: template.description ?? "",
    function_locations: cloneLocations(template.function_locations),
  };
}

export function StructureTemplateManager({ hpt }: { hpt: HptItem }) {
  const queryClient = useQueryClient();
  const [selectedId, setSelectedId] = useState<number | "new" | null>(null);
  const [expandedId, setExpandedId] = useState<number | "new" | null>(null);
  const [draft, setDraft] = useState<MachineStructurePayload>(emptyTemplate);
  const [message, setMessage] = useState("");
  const query = useQuery({
    queryKey: ["machine-structure-templates", hpt.id],
    queryFn: () => fetchStructureTemplates(hpt.id),
  });
  const templates = query.data ?? [];
  const selected = templates.find((template) => template.id === selectedId) ?? null;

  useEffect(() => {
    if (selectedId === "new") return;
    const next = templates.find((template) => template.id === selectedId) ?? templates[0];
    if (next) {
      setSelectedId(next.id);
      setDraft(templateDraft(next));
    } else {
      setSelectedId(null);
      setDraft(emptyTemplate);
    }
  }, [selectedId, templates]);

  const saveMutation = useMutation({
    mutationFn: () =>
      selected
        ? updateStructureTemplate(selected.id, draft)
        : createStructureTemplate(hpt.id, draft),
    onSuccess: async (template) => {
      await queryClient.invalidateQueries({
        queryKey: ["machine-structure-templates", hpt.id],
      });
      setSelectedId(template.id);
      setExpandedId(template.id);
      setMessage("Template saved.");
    },
    onError: (error) => setMessage(error instanceof Error ? error.message : "Save failed."),
  });
  const deleteMutation = useMutation({
    mutationFn: (id: number) => deleteStructureTemplate(id),
    onSuccess: async () => {
      setSelectedId(null);
      setExpandedId(null);
      await queryClient.invalidateQueries({
        queryKey: ["machine-structure-templates", hpt.id],
      });
      setMessage("Template deleted. Assigned Machine snapshots were kept.");
    },
  });

  return (
    <section className="rounded-md border bg-background">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b px-4 py-3">
        <div>
          <h3 className="text-sm font-semibold">Machine Structure Templates</h3>
          <p className="mt-1 text-xs text-muted-foreground">
            HPT-level Mixer → Function Location → Equipment snapshots.
          </p>
        </div>
        <Button
          size="sm"
          variant="outline"
          onClick={() => {
            setSelectedId("new");
            setExpandedId("new");
            setDraft(emptyTemplate);
            setMessage("");
          }}
        >
          <Plus className="mr-1 h-4 w-4" />
          New Template
        </Button>
      </div>
      <div className="p-4">
        {query.isLoading ? (
          <div className="text-xs text-muted-foreground">Loading templates...</div>
        ) : null}
        {templates.length === 0 && selectedId !== "new" && !query.isLoading ? (
          <div className="rounded-md border border-dashed p-8 text-center text-sm text-muted-foreground">
            No structure template exists for this HPT.
          </div>
        ) : null}
        <div className="space-y-1">
          {templates.map((template) => {
            const expanded = expandedId === template.id;
            return (
              <div key={template.id}>
                <button
                  type="button"
                  onClick={() => {
                    if (expanded) {
                      setExpandedId(null);
                      return;
                    }
                    setSelectedId(template.id);
                    setExpandedId(template.id);
                    setDraft(templateDraft(template));
                    setMessage("");
                  }}
                  className={`flex w-full items-center gap-2 rounded-md px-2 py-2 text-left text-sm transition-colors hover:bg-accent ${
                    selectedId === template.id ? "bg-accent font-medium" : ""
                  }`}
                >
                  <ChevronRight
                    className={`h-4 w-4 shrink-0 text-muted-foreground transition-transform ${
                      expanded ? "rotate-90" : ""
                    }`}
                  />
                  <Copy className="h-4 w-4 shrink-0 text-muted-foreground" />
                  <span className="min-w-0 flex-1 truncate">{template.name}</span>
                  <span className="shrink-0 rounded-sm bg-slate-100 px-1.5 py-0.5 text-[11px] text-slate-600">
                    {template.function_locations.length} FL ·{" "}
                    {template.function_locations.reduce(
                      (sum, location) => sum + location.equipments.length,
                      0,
                    )}{" "}
                    Equipment
                  </span>
                </button>
                {expanded && selectedId === template.id ? (
                  <div className="ml-4 border-l pl-3 pt-2">
                    <TemplateEditor
                      draft={draft}
                      selected={selected}
                      message={message}
                      savePending={saveMutation.isPending}
                      deletePending={deleteMutation.isPending}
                      onDraftChange={setDraft}
                      onSave={() => saveMutation.mutate()}
                      onDelete={() => {
                        if (selected && confirm(`Delete template "${selected.name}"?`)) {
                          deleteMutation.mutate(selected.id);
                        }
                      }}
                    />
                  </div>
                ) : null}
              </div>
            );
          })}
          {selectedId === "new" ? (
            <div>
              <button
                type="button"
                onClick={() => setExpandedId(expandedId === "new" ? null : "new")}
                className="flex w-full items-center gap-2 rounded-md bg-accent px-2 py-2 text-left text-sm font-medium"
              >
                <ChevronRight
                  className={`h-4 w-4 shrink-0 text-muted-foreground transition-transform ${
                    expandedId === "new" ? "rotate-90" : ""
                  }`}
                />
                <Copy className="h-4 w-4 shrink-0 text-muted-foreground" />
                New Template
              </button>
              {expandedId === "new" ? (
                <div className="ml-4 border-l pl-3 pt-2">
                  <TemplateEditor
                    draft={draft}
                    selected={null}
                    message={message}
                    savePending={saveMutation.isPending}
                    deletePending={false}
                    onDraftChange={setDraft}
                    onSave={() => saveMutation.mutate()}
                    onDelete={() => undefined}
                  />
                </div>
              ) : null}
            </div>
          ) : null}
        </div>
      </div>
    </section>
  );
}

function TemplateEditor({
  draft,
  selected,
  message,
  savePending,
  deletePending,
  onDraftChange,
  onSave,
  onDelete,
}: {
  draft: MachineStructurePayload;
  selected: MachineStructureTemplate | null;
  message: string;
  savePending: boolean;
  deletePending: boolean;
  onDraftChange: (draft: MachineStructurePayload) => void;
  onSave: () => void;
  onDelete: () => void;
}) {
  return (
    <div className="pb-3">
      <div className="mb-3 grid gap-2 sm:grid-cols-2">
        <Input
          value={draft.name}
          onChange={(event) =>
            onDraftChange({ ...draft, name: event.target.value })
          }
          placeholder="Template name"
        />
        <Input
          value={draft.description ?? ""}
          onChange={(event) =>
            onDraftChange({ ...draft, description: event.target.value })
          }
          placeholder="Description"
        />
      </div>
      <StructureEditor
        locations={draft.function_locations}
        onChange={(functionLocations) =>
          onDraftChange({ ...draft, function_locations: functionLocations })
        }
      />
      <div className="mt-3 flex flex-wrap items-center gap-2">
        <Button
          size="sm"
          disabled={
            savePending ||
            draft.name.trim().length < 2 ||
            !structureIsValid(draft.function_locations)
          }
          onClick={onSave}
        >
          <Save className="mr-1 h-4 w-4" />
          Save Template
        </Button>
        {selected ? (
          <Button
            size="sm"
            variant="destructive"
            disabled={deletePending}
            onClick={onDelete}
          >
            <Trash2 className="mr-1 h-4 w-4" />
            Delete
          </Button>
        ) : null}
        {message ? (
          <span className="text-xs text-muted-foreground">{message}</span>
        ) : null}
      </div>
    </div>
  );
}

export function MachineStructureEditor({
  machine,
  hpt,
}: {
  machine: MachineItem;
  hpt: HptItem;
}) {
  const queryClient = useQueryClient();
  const [templateId, setTemplateId] = useState("");
  const [locations, setLocations] = useState<StructureFunctionLocation[]>([]);
  const [message, setMessage] = useState("");
  const templatesQuery = useQuery({
    queryKey: ["machine-structure-templates", hpt.id],
    queryFn: () => fetchStructureTemplates(hpt.id),
  });
  const structureQuery = useQuery({
    queryKey: ["machine-structure", machine.id],
    queryFn: () => fetchMachineStructure(machine.id),
  });
  const structure = structureQuery.data;

  useEffect(() => {
    setLocations(cloneLocations(structure?.function_locations ?? []));
  }, [structure]);
  useEffect(() => {
    const templates = templatesQuery.data ?? [];
    if (!templateId && templates[0]) setTemplateId(String(templates[0].id));
  }, [templateId, templatesQuery.data]);

  const assignMutation = useMutation({
    mutationFn: () => assignMachineStructure(machine.id, Number(templateId)),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({
          queryKey: ["machine-structure", machine.id],
        }),
        queryClient.invalidateQueries({ queryKey: ["master-data"] }),
      ]);
      setMessage("Template assigned as an independent Machine snapshot.");
    },
    onError: (error) => setMessage(error instanceof Error ? error.message : "Assign failed."),
  });
  const saveMutation = useMutation({
    mutationFn: () => updateMachineStructure(machine.id, locations),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({
          queryKey: ["machine-structure", machine.id],
        }),
        queryClient.invalidateQueries({ queryKey: ["master-data"] }),
      ]);
      setMessage("Machine customization saved.");
    },
    onError: (error) => setMessage(error instanceof Error ? error.message : "Save failed."),
  });
  const removeMutation = useMutation({
    mutationFn: () => deleteMachineStructure(machine.id),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({
          queryKey: ["machine-structure", machine.id],
        }),
        queryClient.invalidateQueries({ queryKey: ["master-data"] }),
      ]);
      setMessage("Machine structure removed.");
    },
  });

  return (
    <section className="rounded-md border bg-background">
      <div className="border-b px-4 py-3">
        <h3 className="text-sm font-semibold">Machine Structure</h3>
        <p className="mt-1 text-xs text-muted-foreground">
          Assign an HPT template, then customize this Mixer independently.
        </p>
      </div>
      <div className="p-4">
        <div className="flex flex-wrap items-end gap-2">
          <label className="min-w-64 text-xs font-medium">
            HPT Template
            <select
              value={templateId}
              onChange={(event) => setTemplateId(event.target.value)}
              className="mt-1 block h-9 w-full rounded-md border bg-white px-3 text-sm"
            >
              {(templatesQuery.data ?? []).map((template) => (
                <option key={template.id} value={template.id}>
                  {template.name}
                </option>
              ))}
            </select>
          </label>
          <Button
            size="sm"
            variant="outline"
            disabled={!templateId || assignMutation.isPending}
            onClick={() => {
              if (
                !structure ||
                confirm(
                  "Replace this Machine's current customized structure? Equipment sensor maintenance under the current structure will also be deleted.",
                )
              ) {
                assignMutation.mutate();
              }
            }}
          >
            <Copy className="mr-1 h-4 w-4" />
            {structure ? "Reassign Template" : "Assign Template"}
          </Button>
        </div>
        {structure ? (
          <>
            <div className="my-3 rounded-md bg-slate-50 px-3 py-2 text-xs text-muted-foreground">
              Source: {structure.source_template_name} · assigned{" "}
              {new Date(structure.assigned_at).toLocaleString()}
            </div>
            <StructureEditor locations={locations} onChange={setLocations} />
            <div className="mt-3 flex flex-wrap items-center gap-2">
              <Button
                size="sm"
                disabled={saveMutation.isPending || !structureIsValid(locations)}
                onClick={() => saveMutation.mutate()}
              >
                <Save className="mr-1 h-4 w-4" />
                Save Machine Customization
              </Button>
              <Button
                size="sm"
                variant="destructive"
                disabled={removeMutation.isPending}
                onClick={() => {
                  if (
                    confirm(
                      `Remove the structure assigned to ${machine.machine_id}? Equipment sensor maintenance will also be deleted.`,
                    )
                  ) {
                    removeMutation.mutate();
                  }
                }}
              >
                <Trash2 className="mr-1 h-4 w-4" />
                Remove Structure
              </Button>
            </div>
          </>
        ) : (
          <div className="mt-4 rounded-md border border-dashed p-6 text-center text-sm text-muted-foreground">
            No structure template has been assigned to this Machine.
          </div>
        )}
        {message ? <div className="mt-3 text-xs text-muted-foreground">{message}</div> : null}
      </div>
    </section>
  );
}

function StructureEditor({
  locations,
  onChange,
}: {
  locations: StructureFunctionLocation[];
  onChange: (locations: StructureFunctionLocation[]) => void;
}) {
  function updateLocation(index: number, patch: Partial<StructureFunctionLocation>) {
    onChange(
      locations.map((location, currentIndex) =>
        currentIndex === index ? { ...location, ...patch } : location,
      ),
    );
  }

  return (
    <div className="space-y-3">
      {locations.map((location, locationIndex) => (
        <details
          key={location.id ?? `new-${locationIndex}`}
          className="group"
          open={!location.name}
        >
          <summary className="flex cursor-pointer list-none items-center gap-2 rounded-md px-2 py-1.5 text-sm transition-colors hover:bg-accent">
            <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground transition-transform group-open:rotate-90" />
            <MapPin className="h-4 w-4 shrink-0 text-muted-foreground" />
            <span className="min-w-0 flex-1 truncate">
              {location.name || "New Function Location"}
            </span>
            <span className="text-[10px] font-normal text-muted-foreground">
              {location.equipments.length} Equipment
            </span>
          </summary>
          <div className="ml-4 border-l py-2 pl-3">
            <div className="grid gap-2 sm:grid-cols-[minmax(0,1fr)_auto]">
              <Input
                value={location.name}
                onChange={(event) =>
                  updateLocation(locationIndex, { name: event.target.value })
                }
                placeholder="Function Location name"
              />
              <Button
                size="sm"
                variant="ghost"
                onClick={() =>
                  onChange(
                    locations.filter((_, currentIndex) => currentIndex !== locationIndex),
                  )
                }
              >
                <Trash2 className="h-4 w-4 text-red-600" />
              </Button>
            </div>
            <div className="mt-2 space-y-1">
            {location.equipments.map((equipment, equipmentIndex) => (
              <div
                key={equipment.id ?? `new-${equipmentIndex}`}
                className="grid items-center gap-2 rounded-md px-2 py-1 sm:grid-cols-[auto_minmax(0,1fr)_auto]"
              >
                <span className="flex items-center gap-2 text-muted-foreground">
                  <span className="h-4 w-4" />
                  <Cog className="h-4 w-4" />
                </span>
                <Input
                  value={equipment.name}
                  onChange={(event) =>
                    updateLocation(locationIndex, {
                      equipments: location.equipments.map((item, currentIndex) =>
                        currentIndex === equipmentIndex
                          ? { ...item, name: event.target.value }
                          : item,
                      ),
                    })
                  }
                  placeholder="Equipment name"
                />
                <Button
                  size="sm"
                  variant="ghost"
                  onClick={() =>
                    updateLocation(locationIndex, {
                      equipments: location.equipments.filter(
                        (_, currentIndex) => currentIndex !== equipmentIndex,
                      ),
                    })
                  }
                >
                  <Trash2 className="h-4 w-4 text-red-600" />
                </Button>
              </div>
            ))}
            <Button
              size="sm"
              variant="outline"
              className="ml-8 mt-1"
              onClick={() =>
                updateLocation(locationIndex, {
                  equipments: [
                    ...location.equipments,
                    {
                      name: "",
                      display_order: location.equipments.length,
                    },
                  ],
                })
              }
            >
              <Plus className="mr-1 h-3.5 w-3.5" />
              Add Equipment
            </Button>
            </div>
          </div>
        </details>
      ))}
      <Button
        size="sm"
        variant="outline"
        onClick={() =>
          onChange([
            ...locations,
            {
              name: "",
              display_order: locations.length,
              equipments: [],
            },
          ])
        }
      >
        <Plus className="mr-1 h-4 w-4" />
        Add Function Location
      </Button>
    </div>
  );
}

function structureIsValid(locations: StructureFunctionLocation[]) {
  return locations.every(
    (location) =>
      location.name.trim() &&
      location.equipments.every((equipment) => equipment.name.trim()),
  );
}
