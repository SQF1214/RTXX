import { FormEvent, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  Bell,
  Check,
  ClipboardCheck,
  Pencil,
  Plus,
  Radio,
  Settings,
  Trash2,
  X,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  createMaintainedType,
  deleteMaintainedType,
  fetchMaintainedTypes,
  type MaintainedType,
  type MaintainedTypeKind,
  updateMaintainedType,
} from "@/features/system-settings/api";
import { ChecklistTemplatesTab } from "@/features/system-settings/ChecklistTemplatesTab";

export function SystemSettingsPage() {
  const [tab, setTab] = useState<"sensor" | "alert" | "checklist">("sensor");
  const tabs = [
    { id: "sensor" as const, label: "Sensor Types", icon: Radio },
    { id: "alert" as const, label: "Alert Types", icon: Bell },
    {
      id: "checklist" as const,
      label: "Checklist Templates",
      icon: ClipboardCheck,
    },
  ];
  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <header className="shrink-0 border-b bg-background px-6 py-4">
        <h1 className="flex items-center gap-2 text-xl font-semibold text-slate-800">
          <Settings className="h-5 w-5 text-blue-600" />
          Alarm & Sensor Settings
        </h1>
        <p className="mt-1 text-sm text-muted-foreground">
          Maintain Sensor Types, Alert Types, and alarm-handling checklists.
        </p>
      </header>
      <div className="flex shrink-0 gap-1 border-b bg-background px-6 pt-2">
        {tabs.map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            type="button"
            onClick={() => setTab(id)}
            className={`flex items-center gap-1.5 border-b-2 px-3 py-2 text-sm font-medium ${
              tab === id
                ? "border-primary text-primary"
                : "border-transparent text-muted-foreground"
            }`}
          >
            <Icon className="h-4 w-4" />
            {label}
          </button>
        ))}
      </div>
      <main className="min-h-0 flex-1 overflow-y-auto p-6">
        {tab === "sensor" ? (
          <MaintainedTypeTable
            kind="sensor-types"
            title="Sensor Types"
            emptyText="No Sensor Types configured."
          />
        ) : null}
        {tab === "alert" ? (
          <MaintainedTypeTable
            kind="alert-types"
            title="Alert Types"
            emptyText="No Alert Types configured."
          />
        ) : null}
        {tab === "checklist" ? <ChecklistTemplatesTab /> : null}
      </main>
    </div>
  );
}

function MaintainedTypeTable({
  kind,
  title,
  emptyText,
}: {
  kind: MaintainedTypeKind;
  title: string;
  emptyText: string;
}) {
  const queryClient = useQueryClient();
  const queryKey = ["maintained-types", kind];
  const query = useQuery({
    queryKey,
    queryFn: () => fetchMaintainedTypes(kind),
  });
  const [newName, setNewName] = useState("");
  const [editing, setEditing] = useState<MaintainedType | null>(null);
  const [editName, setEditName] = useState("");
  const [message, setMessage] = useState("");

  const invalidate = () => queryClient.invalidateQueries({ queryKey });
  const createMutation = useMutation({
    mutationFn: () => createMaintainedType(kind, newName.trim()),
    onSuccess: async () => {
      await invalidate();
      setNewName("");
      setMessage(`${title.slice(0, -1)} added.`);
    },
    onError: (error) =>
      setMessage(error instanceof Error ? error.message : "Create failed."),
  });
  const updateMutation = useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: { name?: string; is_active?: boolean };
    }) => updateMaintainedType(kind, id, payload),
    onSuccess: async () => {
      await invalidate();
      setEditing(null);
      setMessage(`${title.slice(0, -1)} updated.`);
    },
    onError: (error) =>
      setMessage(error instanceof Error ? error.message : "Update failed."),
  });
  const deleteMutation = useMutation({
    mutationFn: (id: number) => deleteMaintainedType(kind, id),
    onSuccess: async () => {
      await invalidate();
      setMessage(`${title.slice(0, -1)} deleted.`);
    },
    onError: (error) =>
      setMessage(error instanceof Error ? error.message : "Delete failed."),
  });

  function create(event: FormEvent) {
    event.preventDefault();
    if (newName.trim()) createMutation.mutate();
  }

  return (
    <section className="overflow-hidden rounded-lg border bg-background shadow-sm">
      <div className="border-b px-4 py-3">
        <h2 className="text-sm font-semibold text-slate-800">{title}</h2>
      </div>
      <form onSubmit={create} className="flex gap-2 border-b bg-slate-50 p-4">
        <Input
          value={newName}
          onChange={(event) => setNewName(event.target.value)}
          placeholder={`New ${title.slice(0, -1)} name`}
          maxLength={64}
        />
        <Button
          type="submit"
          size="sm"
          disabled={!newName.trim() || createMutation.isPending}
        >
          <Plus className="mr-1 h-4 w-4" />
          Add
        </Button>
      </form>
      <div className="overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="bg-slate-50 text-xs text-muted-foreground">
            <tr>
              <th className="px-4 py-2 text-left">Type Name</th>
              <th className="px-4 py-2 text-left">Status</th>
              <th className="px-4 py-2 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y">
            {(query.data ?? []).map((item) => (
              <tr key={item.id}>
                <td className="px-4 py-2">
                  {editing?.id === item.id ? (
                    <Input
                      value={editName}
                      onChange={(event) => setEditName(event.target.value)}
                      className="h-8"
                      maxLength={64}
                    />
                  ) : (
                    <span className="font-medium text-slate-700">{item.name}</span>
                  )}
                </td>
                <td className="px-4 py-2">
                  <button
                    type="button"
                    onClick={() =>
                      updateMutation.mutate({
                        id: item.id,
                        payload: { is_active: !item.is_active },
                      })
                    }
                    className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${
                      item.is_active
                        ? "bg-emerald-50 text-emerald-700"
                        : "bg-slate-100 text-slate-500"
                    }`}
                  >
                    {item.is_active ? "Active" : "Inactive"}
                  </button>
                </td>
                <td className="px-4 py-2">
                  <div className="flex justify-end gap-1">
                    {editing?.id === item.id ? (
                      <>
                        <Button
                          type="button"
                          size="sm"
                          variant="ghost"
                          disabled={!editName.trim() || updateMutation.isPending}
                          onClick={() =>
                            updateMutation.mutate({
                              id: item.id,
                              payload: { name: editName.trim() },
                            })
                          }
                        >
                          <Check className="h-4 w-4 text-emerald-600" />
                        </Button>
                        <Button
                          type="button"
                          size="sm"
                          variant="ghost"
                          onClick={() => setEditing(null)}
                        >
                          <X className="h-4 w-4" />
                        </Button>
                      </>
                    ) : (
                      <>
                        <Button
                          type="button"
                          size="sm"
                          variant="ghost"
                          onClick={() => {
                            setEditing(item);
                            setEditName(item.name);
                          }}
                        >
                          <Pencil className="h-4 w-4" />
                        </Button>
                        <Button
                          type="button"
                          size="sm"
                          variant="ghost"
                          disabled={deleteMutation.isPending}
                          onClick={() => {
                            if (confirm(`Delete type "${item.name}"?`)) {
                              deleteMutation.mutate(item.id);
                            }
                          }}
                        >
                          <Trash2 className="h-4 w-4 text-red-600" />
                        </Button>
                      </>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {query.isLoading ? (
        <div className="p-6 text-center text-sm text-muted-foreground">
          Loading...
        </div>
      ) : null}
      {!query.isLoading && (query.data?.length ?? 0) === 0 ? (
        <div className="p-6 text-center text-sm text-muted-foreground">
          {emptyText}
        </div>
      ) : null}
      {message ? (
        <div className="border-t px-4 py-2 text-xs text-muted-foreground">
          {message}
        </div>
      ) : null}
    </section>
  );
}
