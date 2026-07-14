import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Check, Plus, Tag, Trash2, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  FormCategory,
  createFormCategory,
  deleteFormCategory,
  listFormCategories,
  updateFormCategory,
} from "@/features/manual-forms/api";

const PRESET_COLORS = ["#2563eb", "#dc2626", "#16a34a", "#d97706", "#7c3aed", "#0891b2", "#64748b"];

/** Modal for creating, renaming, recoloring, and deleting form categories. */
export function CategoryManager({ onClose }: { onClose: () => void }) {
  const qc = useQueryClient();
  const [newName, setNewName] = useState("");
  const [newColor, setNewColor] = useState(PRESET_COLORS[0]);

  const { data: categories = [] } = useQuery({
    queryKey: ["form-categories"],
    queryFn: listFormCategories,
  });

  const invalidate = () => {
    qc.invalidateQueries({ queryKey: ["form-categories"] });
    qc.invalidateQueries({ queryKey: ["manual-forms"] });
  };

  const createMut = useMutation({
    mutationFn: () =>
      createFormCategory({ name: newName.trim(), color: newColor, display_order: categories.length }),
    onSuccess: () => {
      setNewName("");
      invalidate();
    },
  });

  return (
    <div className="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto bg-black/40 p-6">
      <div className="relative my-8 w-full max-w-lg rounded-lg bg-background p-6 shadow-xl">
        <button
          type="button"
          className="absolute right-4 top-4 rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
          onClick={onClose}
        >
          <X className="h-5 w-5" />
        </button>
        <div className="mb-4 flex items-center gap-2">
          <Tag className="h-5 w-5 text-slate-500" />
          <h2 className="text-lg font-semibold">Manage Categories</h2>
        </div>

        <ul className="mb-4 divide-y rounded-md border">
          {categories.length === 0 ? (
            <li className="p-4 text-sm text-muted-foreground">No categories yet.</li>
          ) : (
            categories.map((cat) => <CategoryRow key={cat.id} category={cat} onChanged={invalidate} />)
          )}
        </ul>

        <div className="rounded-md border p-3">
          <div className="mb-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
            New category
          </div>
          <div className="flex items-center gap-2">
            <ColorPicker value={newColor} onChange={setNewColor} />
            <Input
              value={newName}
              onChange={(e) => setNewName(e.target.value)}
              placeholder="e.g. Maintenance"
              onKeyDown={(e) => {
                if (e.key === "Enter" && newName.trim()) createMut.mutate();
              }}
            />
            <Button
              size="sm"
              disabled={!newName.trim() || createMut.isPending}
              onClick={() => createMut.mutate()}
            >
              <Plus className="mr-1 h-4 w-4" />
              Add
            </Button>
          </div>
          {createMut.isError ? (
            <p className="mt-2 text-sm text-destructive">{(createMut.error as Error).message}</p>
          ) : null}
        </div>
      </div>
    </div>
  );
}

function CategoryRow({ category, onChanged }: { category: FormCategory; onChanged: () => void }) {
  const [editing, setEditing] = useState(false);
  const [name, setName] = useState(category.name);
  const [color, setColor] = useState(category.color ?? PRESET_COLORS[0]);

  const saveMut = useMutation({
    mutationFn: () => updateFormCategory(category.id, { name: name.trim(), color }),
    onSuccess: () => {
      setEditing(false);
      onChanged();
    },
  });
  const deleteMut = useMutation({
    mutationFn: () => deleteFormCategory(category.id),
    onSuccess: onChanged,
  });

  if (editing) {
    return (
      <li className="flex items-center gap-2 p-2">
        <ColorPicker value={color} onChange={setColor} />
        <Input value={name} onChange={(e) => setName(e.target.value)} className="h-9" />
        <Button size="sm" disabled={!name.trim() || saveMut.isPending} onClick={() => saveMut.mutate()}>
          <Check className="h-4 w-4" />
        </Button>
        <Button size="sm" variant="ghost" onClick={() => setEditing(false)}>
          <X className="h-4 w-4" />
        </Button>
      </li>
    );
  }

  return (
    <li className="flex items-center gap-3 px-3 py-2 text-sm">
      <span
        className="h-3 w-3 shrink-0 rounded-full"
        style={{ backgroundColor: category.color ?? "#94a3b8" }}
      />
      <span className="font-medium">{category.name}</span>
      <span className="text-xs text-muted-foreground">
        {category.form_count} form{category.form_count === 1 ? "" : "s"}
      </span>
      <div className="ml-auto flex items-center gap-1">
        <Button size="sm" variant="ghost" className="h-8 px-2 text-xs" onClick={() => setEditing(true)}>
          Edit
        </Button>
        <button
          type="button"
          className="rounded p-1.5 text-slate-400 hover:bg-slate-100 hover:text-destructive"
          onClick={() => {
            if (confirm(`Delete category "${category.name}"? Forms keep their data but become uncategorized.`))
              deleteMut.mutate();
          }}
        >
          <Trash2 className="h-4 w-4" />
        </button>
      </div>
    </li>
  );
}

function ColorPicker({ value, onChange }: { value: string; onChange: (c: string) => void }) {
  return (
    <div className="flex shrink-0 items-center gap-1">
      {PRESET_COLORS.map((c) => (
        <button
          key={c}
          type="button"
          onClick={() => onChange(c)}
          className="h-5 w-5 rounded-full border-2 transition-transform hover:scale-110"
          style={{ backgroundColor: c, borderColor: value === c ? "#0f172a" : "transparent" }}
          aria-label={`Color ${c}`}
        />
      ))}
    </div>
  );
}
