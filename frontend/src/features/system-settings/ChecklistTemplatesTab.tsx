import { FormEvent, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Pencil, Plus, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  createChecklistTemplate,
  deleteChecklistTemplate,
  fetchChecklistTemplates,
  fetchMaintainedTypes,
  type ChecklistTemplate,
  type ChecklistTemplatePayload,
  updateChecklistTemplate,
} from "@/features/system-settings/api";

const emptyDraft: ChecklistTemplatePayload = {
  name: "",
  sensor_type_id: null,
  alert_type_id: null,
  description: null,
  is_active: true,
  items: [{ label: "", is_required: false }],
};

export function ChecklistTemplatesTab() {
  const queryClient = useQueryClient();
  const templatesQuery = useQuery({
    queryKey: ["alarm-checklist-templates"],
    queryFn: fetchChecklistTemplates,
  });
  const sensorTypesQuery = useQuery({
    queryKey: ["maintained-types", "sensor-types"],
    queryFn: () => fetchMaintainedTypes("sensor-types"),
  });
  const alertTypesQuery = useQuery({
    queryKey: ["maintained-types", "alert-types"],
    queryFn: () => fetchMaintainedTypes("alert-types"),
  });
  const [editing, setEditing] = useState<ChecklistTemplate | "new" | null>(null);
  const [draft, setDraft] = useState<ChecklistTemplatePayload>(emptyDraft);
  const [message, setMessage] = useState("");
  const invalidate = () =>
    queryClient.invalidateQueries({ queryKey: ["alarm-checklist-templates"] });

  const saveMutation = useMutation({
    mutationFn: () =>
      editing === "new"
        ? createChecklistTemplate(draft)
        : updateChecklistTemplate(editing!.id, draft),
    onSuccess: async () => {
      await invalidate();
      setEditing(null);
      setDraft(emptyDraft);
      setMessage("Checklist Template saved.");
    },
    onError: (error) =>
      setMessage(error instanceof Error ? error.message : "Save failed."),
  });
  const deleteMutation = useMutation({
    mutationFn: deleteChecklistTemplate,
    onSuccess: async () => {
      await invalidate();
      setMessage("Checklist Template deleted.");
    },
    onError: (error) =>
      setMessage(error instanceof Error ? error.message : "Delete failed."),
  });

  const activeSensorTypes = (sensorTypesQuery.data ?? []).filter(
    (type) => type.is_active,
  );
  const activeAlertTypes = (alertTypesQuery.data ?? []).filter(
    (type) => type.is_active,
  );

  function startEdit(template: ChecklistTemplate) {
    setEditing(template);
    setDraft({
      name: template.name,
      sensor_type_id: template.sensor_type_id,
      alert_type_id: template.alert_type_id,
      description: template.description,
      is_active: template.is_active,
      items: template.items.map((item) => ({
        label: item.label,
        is_required: item.is_required,
      })),
    });
    setMessage("");
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    saveMutation.mutate();
  }

  const canSave =
    draft.name.trim() &&
    (draft.sensor_type_id || draft.alert_type_id) &&
    draft.items.length > 0 &&
    draft.items.every((item) => item.label.trim());

  return (
    <section className="overflow-hidden rounded-lg border bg-background shadow-sm">
      <div className="flex items-center justify-between gap-3 border-b px-4 py-3">
        <div>
          <h2 className="text-sm font-semibold text-slate-800">
            Alarm Checklist Templates
          </h2>
          <p className="mt-1 text-xs text-muted-foreground">
            Scope by Alert Type, Sensor Type, or an exact combination of both.
          </p>
        </div>
        <Button
          size="sm"
          onClick={() => {
            setEditing("new");
            setDraft(emptyDraft);
            setMessage("");
          }}
        >
          <Plus className="mr-1 h-4 w-4" />
          Add Template
        </Button>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="bg-slate-50 text-xs text-muted-foreground">
            <tr>
              <th className="px-4 py-2 text-left">Template</th>
              <th className="px-4 py-2 text-left">Sensor Type Scope</th>
              <th className="px-4 py-2 text-left">Alert Type Scope</th>
              <th className="px-4 py-2 text-center">Items</th>
              <th className="px-4 py-2 text-left">Status</th>
              <th className="px-4 py-2 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y">
            {(templatesQuery.data ?? []).map((template) => (
              <tr key={template.id}>
                <td className="px-4 py-2 font-medium text-slate-700">
                  {template.name}
                </td>
                <td className="px-4 py-2 text-slate-600">
                  {template.sensor_type_name ?? "All Sensor Types"}
                </td>
                <td className="px-4 py-2 text-slate-600">
                  {template.alert_type_name ?? "All Alert Types"}
                </td>
                <td className="px-4 py-2 text-center">{template.items.length}</td>
                <td className="px-4 py-2">
                  <span
                    className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${
                      template.is_active
                        ? "bg-emerald-50 text-emerald-700"
                        : "bg-slate-100 text-slate-500"
                    }`}
                  >
                    {template.is_active ? "Active" : "Inactive"}
                  </span>
                </td>
                <td className="px-4 py-2">
                  <div className="flex justify-end gap-1">
                    <Button
                      size="sm"
                      variant="ghost"
                      onClick={() => startEdit(template)}
                    >
                      <Pencil className="h-4 w-4" />
                    </Button>
                    <Button
                      size="sm"
                      variant="ghost"
                      disabled={deleteMutation.isPending}
                      onClick={() => {
                        if (confirm(`Delete template "${template.name}"?`)) {
                          deleteMutation.mutate(template.id);
                        }
                      }}
                    >
                      <Trash2 className="h-4 w-4 text-red-600" />
                    </Button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {!templatesQuery.isLoading && (templatesQuery.data?.length ?? 0) === 0 ? (
        <div className="p-8 text-center text-sm text-muted-foreground">
          No Checklist Templates configured.
        </div>
      ) : null}

      {editing ? (
        <form onSubmit={submit} className="space-y-4 border-t bg-slate-50 p-4">
          <h3 className="text-sm font-semibold">
            {editing === "new" ? "New Checklist Template" : "Edit Checklist Template"}
          </h3>
          <div className="grid gap-3 md:grid-cols-3">
            <label className="text-xs font-medium">
              Template Name
              <Input
                value={draft.name}
                onChange={(event) =>
                  setDraft({ ...draft, name: event.target.value })
                }
                className="mt-1"
                required
              />
            </label>
            <label className="text-xs font-medium">
              Sensor Type
              <select
                value={draft.sensor_type_id ?? ""}
                onChange={(event) =>
                  setDraft({
                    ...draft,
                    sensor_type_id: event.target.value
                      ? Number(event.target.value)
                      : null,
                  })
                }
                className="mt-1 h-10 w-full rounded-md border bg-background px-3 text-sm"
              >
                <option value="">All Sensor Types</option>
                {activeSensorTypes.map((type) => (
                  <option key={type.id} value={type.id}>
                    {type.name}
                  </option>
                ))}
              </select>
            </label>
            <label className="text-xs font-medium">
              Alert Type
              <select
                value={draft.alert_type_id ?? ""}
                onChange={(event) =>
                  setDraft({
                    ...draft,
                    alert_type_id: event.target.value
                      ? Number(event.target.value)
                      : null,
                  })
                }
                className="mt-1 h-10 w-full rounded-md border bg-background px-3 text-sm"
              >
                <option value="">All Alert Types</option>
                {activeAlertTypes.map((type) => (
                  <option key={type.id} value={type.id}>
                    {type.name}
                  </option>
                ))}
              </select>
            </label>
          </div>
          {!draft.sensor_type_id && !draft.alert_type_id ? (
            <p className="text-xs text-amber-700">
              Select at least one key. The other key may remain “All”.
            </p>
          ) : null}
          <label className="block text-xs font-medium">
            Description
            <textarea
              value={draft.description ?? ""}
              onChange={(event) =>
                setDraft({
                  ...draft,
                  description: event.target.value || null,
                })
              }
              className="mt-1 min-h-16 w-full rounded-md border bg-background px-3 py-2 text-sm"
            />
          </label>

          <div>
            <div className="mb-2 flex items-center justify-between">
              <h4 className="text-xs font-semibold uppercase text-muted-foreground">
                Checklist Items
              </h4>
              <Button
                type="button"
                size="sm"
                variant="outline"
                onClick={() =>
                  setDraft({
                    ...draft,
                    items: [
                      ...draft.items,
                      { label: "", is_required: false },
                    ],
                  })
                }
              >
                <Plus className="mr-1 h-3.5 w-3.5" />
                Add Item
              </Button>
            </div>
            <div className="space-y-2">
              {draft.items.map((item, index) => (
                <div
                  key={index}
                  className="flex items-center gap-2 rounded-md border bg-background p-2"
                >
                  <span className="w-6 text-center text-xs text-muted-foreground">
                    {index + 1}
                  </span>
                  <Input
                    value={item.label}
                    onChange={(event) =>
                      setDraft({
                        ...draft,
                        items: draft.items.map((current, itemIndex) =>
                          itemIndex === index
                            ? { ...current, label: event.target.value }
                            : current,
                        ),
                      })
                    }
                    placeholder="Checklist instruction"
                    maxLength={300}
                    required
                  />
                  <label className="flex shrink-0 items-center gap-1 text-xs">
                    <input
                      type="checkbox"
                      checked={item.is_required}
                      onChange={(event) =>
                        setDraft({
                          ...draft,
                          items: draft.items.map((current, itemIndex) =>
                            itemIndex === index
                              ? {
                                  ...current,
                                  is_required: event.target.checked,
                                }
                              : current,
                          ),
                        })
                      }
                    />
                    Required
                  </label>
                  <Button
                    type="button"
                    size="sm"
                    variant="ghost"
                    disabled={draft.items.length === 1}
                    onClick={() =>
                      setDraft({
                        ...draft,
                        items: draft.items.filter(
                          (_, itemIndex) => itemIndex !== index,
                        ),
                      })
                    }
                  >
                    <Trash2 className="h-4 w-4 text-red-600" />
                  </Button>
                </div>
              ))}
            </div>
          </div>

          <label className="flex items-center gap-2 text-sm">
            <input
              type="checkbox"
              checked={draft.is_active}
              onChange={(event) =>
                setDraft({ ...draft, is_active: event.target.checked })
              }
            />
            Active
          </label>
          <div className="flex gap-2">
            <Button
              type="submit"
              size="sm"
              disabled={!canSave || saveMutation.isPending}
            >
              Save Template
            </Button>
            <Button
              type="button"
              size="sm"
              variant="outline"
              onClick={() => setEditing(null)}
            >
              Cancel
            </Button>
          </div>
        </form>
      ) : null}
      {message ? (
        <div className="border-t px-4 py-2 text-xs text-muted-foreground">
          {message}
        </div>
      ) : null}
    </section>
  );
}
