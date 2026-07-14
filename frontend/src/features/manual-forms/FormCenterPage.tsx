import { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { ClipboardList, LayoutGrid, MapPin, Tag } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { cn } from "@/lib/utils";
import { fetchMasterData } from "@/features/master-data/api";
import { ManualForm, listFormCategories } from "@/features/manual-forms/api";
import { BUILTIN_FORMS } from "@/features/manual-forms/builtins";
import { formScopeKey, subtreeScopeKeys } from "@/features/manual-forms/scope";
import { CategoryManager } from "@/features/manual-forms/components/CategoryManager";

const UNCATEGORIZED = -1;

type CardForm = ManualForm & { route: string };

export function FormCenterPage() {
  const navigate = useNavigate();
  const [activeCat, setActiveCat] = useState<number | "all">("all");
  const [plantId, setPlantId] = useState<number | null>(null);
  const [muId, setMuId] = useState<number | null>(null);
  const [hptId, setHptId] = useState<number | null>(null);
  const [machineId, setMachineId] = useState<number | null>(null);
  const [search, setSearch] = useState("");
  const [showCategories, setShowCategories] = useState(false);

  // The flexible custom-form builder was removed. The catalog is now populated by
  // built-in, category-based forms (see builtins.ts).
  const isLoading = false;
  const { data: categories = [] } = useQuery({
    queryKey: ["form-categories"],
    queryFn: listFormCategories,
  });
  const { data: hierarchy } = useQuery({
    queryKey: ["master-data", ""],
    queryFn: () => fetchMasterData(""),
  });

  const plants = hierarchy?.items ?? [];

  const forms: CardForm[] = useMemo(() => {
    const resolveScope = (
      b: (typeof BUILTIN_FORMS)[number],
    ): { kind: "plant" | "hpt"; id: number; label: string } | null => {
      if (b.hptName) {
        for (const p of plants)
          for (const mu of p.manufacturing_units)
            for (const h of mu.hpts)
              if (h.name.toLowerCase() === b.hptName!.toLowerCase())
                return { kind: "hpt", id: h.id, label: `${mu.name} / ${h.name}` };
        return null;
      }
      if (b.plantName) {
        const p = plants.find((pl) => pl.name.toLowerCase() === b.plantName!.toLowerCase());
        return p ? { kind: "plant", id: p.id, label: p.name } : null;
      }
      return null;
    };
    return BUILTIN_FORMS.map((b, i) => {
      const cat = categories.find((c) => c.name.toLowerCase() === b.categoryName.toLowerCase());
      const scope = resolveScope(b);
      return {
        id: i + 1,
        name: b.name,
        description: b.description,
        category_id: cat?.id ?? null,
        category_name: cat?.name ?? b.categoryName,
        category_color: cat?.color ?? null,
        owner_kind: scope?.kind ?? null,
        owner_id: scope?.id ?? null,
        owner_scope_label: scope?.label ?? null,
        is_active: true,
        route: b.route,
      };
    });
  }, [categories, plants]);
  const mus = plants.find((p) => p.id === plantId)?.manufacturing_units ?? [];
  const hpts = mus.find((m) => m.id === muId)?.hpts ?? [];
  const machines = hpts.find((h) => h.id === hptId)?.machines ?? [];

  const setPlant = (id: number | null) => {
    setPlantId(id);
    setMuId(null);
    setHptId(null);
    setMachineId(null);
  };
  const setMu = (id: number | null) => {
    setMuId(id);
    setHptId(null);
    setMachineId(null);
  };
  const setHpt = (id: number | null) => {
    setHptId(id);
    setMachineId(null);
  };
  const clearScope = () => setPlant(null);
  const hasScope = plantId !== null;

  const allowedScope = useMemo(() => {
    if (machineId !== null) return subtreeScopeKeys(hierarchy, "machine", machineId);
    if (hptId !== null) return subtreeScopeKeys(hierarchy, "hpt", hptId);
    if (muId !== null) return subtreeScopeKeys(hierarchy, "mu", muId);
    if (plantId !== null) return subtreeScopeKeys(hierarchy, "plant", plantId);
    return null;
  }, [hierarchy, plantId, muId, hptId, machineId]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return forms.filter((f) => {
      if (activeCat !== "all") {
        const cat = f.category_id ?? UNCATEGORIZED;
        if (cat !== activeCat) return false;
      }
      if (allowedScope) {
        const key = formScopeKey(f);
        if (!key || !allowedScope.has(key)) return false;
      }
      if (q && !f.name.toLowerCase().includes(q) && !(f.description ?? "").toLowerCase().includes(q))
        return false;
      return true;
    });
  }, [forms, activeCat, allowedScope, search]);

  const countFor = (catId: number | "all") =>
    catId === "all"
      ? forms.length
      : forms.filter((f) => (f.category_id ?? UNCATEGORIZED) === catId).length;

  const hasUncategorized = forms.some((f) => f.category_id == null);

  return (
    <div className="flex h-full min-h-0 flex-col bg-slate-50">
      <header className="flex flex-wrap items-center gap-3 border-b bg-background px-6 py-4">
        <div className="flex items-center gap-2">
          <LayoutGrid className="h-5 w-5 text-slate-500" />
          <h1 className="text-xl font-semibold">Form Center</h1>
        </div>
        <div className="ml-auto flex items-center gap-2">
          <Input
            className="h-9 w-56"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search templates…"
          />
          <Button variant="outline" onClick={() => setShowCategories(true)}>
            <Tag className="mr-1 h-4 w-4" />
            Categories
          </Button>
        </div>
      </header>

      <div className="flex flex-wrap items-center gap-2 border-b bg-background px-6 py-3">
        <CategoryChip label="All" count={countFor("all")} active={activeCat === "all"} onClick={() => setActiveCat("all")} />
        {categories.map((c) => (
          <CategoryChip
            key={c.id}
            label={c.name}
            color={c.color}
            count={countFor(c.id)}
            active={activeCat === c.id}
            onClick={() => setActiveCat(c.id)}
          />
        ))}
        {hasUncategorized ? (
          <CategoryChip
            label="Uncategorized"
            count={countFor(UNCATEGORIZED)}
            active={activeCat === UNCATEGORIZED}
            onClick={() => setActiveCat(UNCATEGORIZED)}
          />
        ) : null}
        <div className="ml-auto flex items-center gap-1.5">
          <MapPin className="h-4 w-4 shrink-0 text-slate-400" />
          <ScopeSelect
            value={plantId}
            placeholder="All plants"
            options={plants.map((p) => ({ id: p.id, label: p.name }))}
            onChange={setPlant}
          />
          <ScopeSelect
            value={muId}
            placeholder="All MUs"
            options={mus.map((m) => ({ id: m.id, label: m.name }))}
            onChange={setMu}
            disabled={plantId === null}
          />
          <ScopeSelect
            value={hptId}
            placeholder="All HPTs"
            options={hpts.map((h) => ({ id: h.id, label: h.name }))}
            onChange={setHpt}
            disabled={muId === null}
          />
          <ScopeSelect
            value={machineId}
            placeholder="All machines"
            options={machines.map((m) => ({
              id: m.id,
              label: m.machine_id + (m.name ? ` · ${m.name}` : ""),
            }))}
            onChange={setMachineId}
            disabled={hptId === null}
          />
          {hasScope ? (
            <Button variant="ghost" size="sm" className="h-8 px-2" onClick={clearScope}>
              Clear
            </Button>
          ) : null}
        </div>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto p-6">
        {isLoading ? (
          <p className="text-sm text-muted-foreground">Loading…</p>
        ) : filtered.length === 0 ? (
          <div className="flex h-full min-h-64 flex-col items-center justify-center gap-3 rounded-md border border-dashed text-center text-sm text-muted-foreground">
            <ClipboardList className="h-10 w-10 opacity-30" />
            <div>No forms here yet.</div>
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
            {filtered.map((form) => (
              <FormCard key={form.id} form={form} onOpen={() => navigate(form.route)} />
            ))}
          </div>
        )}
      </div>

      {showCategories ? <CategoryManager onClose={() => setShowCategories(false)} /> : null}
    </div>
  );
}

function ScopeSelect({
  value,
  placeholder,
  options,
  onChange,
  disabled,
}: {
  value: number | null;
  placeholder: string;
  options: { id: number; label: string }[];
  onChange: (id: number | null) => void;
  disabled?: boolean;
}) {
  return (
    <select
      className="h-8 max-w-40 rounded-md border border-input bg-background px-2 text-sm disabled:cursor-not-allowed disabled:bg-slate-50 disabled:text-slate-400"
      value={value ?? ""}
      disabled={disabled}
      onChange={(e) => onChange(e.target.value ? Number(e.target.value) : null)}
    >
      <option value="">{placeholder}</option>
      {options.map((o) => (
        <option key={o.id} value={o.id}>
          {o.label}
        </option>
      ))}
    </select>
  );
}

function CategoryChip({
  label,
  count,
  active,
  color,
  onClick,
}: {
  label: string;
  count: number;
  active: boolean;
  color?: string | null;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        "flex items-center gap-1.5 rounded-full border px-3 py-1 text-sm transition-colors",
        active ? "border-primary bg-primary/5 text-primary" : "border-input hover:bg-slate-50"
      )}
    >
      {color ? <span className="h-2.5 w-2.5 rounded-full" style={{ backgroundColor: color }} /> : null}
      <span className="font-medium">{label}</span>
      <span className={cn("text-xs", active ? "text-primary/70" : "text-muted-foreground")}>{count}</span>
    </button>
  );
}

function FormCard({ form, onOpen }: { form: ManualForm; onOpen: () => void }) {
  return (
    <button
      type="button"
      onClick={onOpen}
      className="flex flex-col rounded-lg border bg-background p-4 text-left shadow-sm transition-shadow hover:shadow-md"
    >
      <div className="mb-2 flex items-start justify-between gap-2">
        <span
          className="inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[11px] font-medium"
          style={{
            backgroundColor: form.category_color ? `${form.category_color}1a` : "#f1f5f9",
            color: form.category_color ?? "#64748b",
          }}
        >
          <span
            className="h-2 w-2 rounded-full"
            style={{ backgroundColor: form.category_color ?? "#94a3b8" }}
          />
          {form.category_name ?? "Uncategorized"}
        </span>
        {!form.is_active ? (
          <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[10px] text-slate-500">Inactive</span>
        ) : null}
      </div>
      <div className="truncate text-base font-semibold">{form.name}</div>
      {form.description ? (
        <p className="mt-0.5 line-clamp-2 text-xs text-muted-foreground">{form.description}</p>
      ) : null}
      {form.owner_scope_label ? (
        <div className="mt-2 inline-flex w-fit items-center gap-1 rounded bg-blue-50 px-1.5 py-0.5 text-[10px] font-medium text-blue-700">
          <MapPin className="h-3 w-3" />
          {form.owner_scope_label}
        </div>
      ) : null}
    </button>
  );
}
