import { useEffect, useRef } from "react";
import * as THREE from "three";
import type { OrbitControls as OrbitControlsImpl } from "three-stdlib";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { fetchMasterData } from "@/features/master-data/api";
import {
  fetchV3Layout,
  saveV3Layout,
} from "./api";
import { PlantSceneV3, V3_DEFAULT_CAM } from "./scene/PlantSceneV3";
import { PlantPerformancePanel } from "./scene/PlantPerformancePanel";
import { usePlantTwinStore } from "./store";
import {
  Building2,
  Edit3,
  Grid3x3,
  IconBtn,
  ImageIcon,
  Inspector,
  Loader2,
  Lock,
  Save,
  Tag,
  ZoomIn,
  ZoomOut,
} from "./PlantTwinComponents";

export function PlantTwinPage() {
  const controlsRef = useRef<OrbitControlsImpl | null>(null);
  const queryClient = useQueryClient();

  const plantId = usePlantTwinStore((s) => s.plantId);
  const setPlant = usePlantTwinStore((s) => s.setPlant);
  const hydrate = usePlantTwinStore((s) => s.hydrate);
  const markSaved = usePlantTwinStore((s) => s.markSaved);
  const toMutation = usePlantTwinStore((s) => s.toMutation);
  const dirty = usePlantTwinStore((s) => s.dirty);
  const loaded = usePlantTwinStore((s) => s.loaded);

  const editMode = usePlantTwinStore((s) => s.editMode);
  const toggleEditMode = usePlantTwinStore((s) => s.toggleEditMode);
  const showLabels = usePlantTwinStore((s) => s.showLabels);
  const toggleLabels = usePlantTwinStore((s) => s.toggleLabels);
  const addBuilding = usePlantTwinStore((s) => s.addBuilding);
  const snapEnabled = usePlantTwinStore((s) => s.snapEnabled);
  const toggleSnap = usePlantTwinStore((s) => s.toggleSnap);
  const underlay = usePlantTwinStore((s) => s.underlay);
  const setUnderlayVisible = usePlantTwinStore((s) => s.setUnderlayVisible);
  const setUnderlayOpacity = usePlantTwinStore((s) => s.setUnderlayOpacity);

  // Copy/paste of placed machines (clipboard lives in the store).
  const selection = usePlantTwinStore((s) => s.selection);
  const copyMachine = usePlantTwinStore((s) => s.copyMachine);
  const pasteMachine = usePlantTwinStore((s) => s.pasteMachine);
  const hasUnbound = usePlantTwinStore((s) =>
    s.machines.some((m) => m.master_machine_id <= 0)
  );

  // Cmd/Ctrl+C copies the selected machine, Cmd/Ctrl+V pastes a copy.
  useEffect(() => {
    if (!editMode) return;
    function onKey(e: KeyboardEvent) {
      if (!(e.metaKey || e.ctrlKey)) return;
      const el = document.activeElement as HTMLElement | null;
      if (el && /^(INPUT|TEXTAREA|SELECT)$/.test(el.tagName)) return;
      const key = e.key.toLowerCase();
      if (key === "c" && selection?.kind === "machine") {
        e.preventDefault();
        copyMachine(selection.id);
      } else if (key === "v") {
        e.preventDefault();
        pasteMachine();
      }
    }
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [editMode, selection, copyMachine, pasteMachine]);

  // Plant list (layout is shared per plant).
  const plantsQuery = useQuery({
    queryKey: ["master-data", ""],
    queryFn: () => fetchMasterData(""),
  });
  const plants = plantsQuery.data?.items ?? [];

  // Pick the first plant once the list arrives.
  useEffect(() => {
    if (plantId == null && plants.length > 0) {
      setPlant(plants[0].id);
    }
  }, [plantId, plants, setPlant]);

  // Shared layout for the active plant.
  const layoutQuery = useQuery({
    queryKey: ["v3-layout", plantId],
    queryFn: () => fetchV3Layout(plantId as number),
    enabled: plantId != null,
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
  });

  useEffect(() => {
    if (layoutQuery.data && !dirty) {
      hydrate(layoutQuery.data);
    }
  }, [layoutQuery.data, dirty, hydrate]);

  const saveMutation = useMutation({
    mutationFn: () => saveV3Layout(plantId as number, toMutation()),
    onSuccess: (layout) => {
      queryClient.setQueryData(["v3-layout", plantId], layout);
      hydrate(layout);
      markSaved();
    },
  });

  function handlePlantChange(next: number) {
    if (next === plantId) return;
    if (dirty && !window.confirm("Discard unsaved layout changes for this plant?")) return;
    setPlant(next);
  }

  function dolly(factor: number) {
    const c = controlsRef.current;
    if (!c) return;
    const cam = c.object as THREE.PerspectiveCamera;
    const dir = new THREE.Vector3().subVectors(cam.position, c.target).multiplyScalar(factor);
    const dist = dir.length();
    if (dist < 20 || dist > 2400) return;
    cam.position.copy(c.target.clone().add(dir));
    c.update();
  }

  function resetView() {
    const c = controlsRef.current;
    if (!c) return;
    c.target.set(0, 0, 0);
    c.object.position.copy(V3_DEFAULT_CAM);
    c.update();
  }

  const isLoading = plantId != null && (layoutQuery.isLoading || !loaded);

  return (
    <div className="flex h-full w-full flex-col overflow-hidden">
      {/* Toolbar */}
      <div className="flex flex-wrap items-center gap-2 border-b border-slate-200 bg-white px-4 py-2.5">
        <label className="flex items-center gap-2 text-xs text-slate-500">
          <span className="font-medium text-slate-600">Plant</span>
          <select
            value={plantId ?? ""}
            onChange={(e) => handlePlantChange(Number(e.target.value))}
            disabled={plants.length === 0}
            className="h-9 rounded-md border border-slate-200 bg-white px-2 text-sm text-slate-700 disabled:opacity-50"
          >
            {plants.length === 0 ? <option value="">No plants</option> : null}
            {plants.map((p) => (
              <option key={p.id} value={p.id}>
                {p.name}
              </option>
            ))}
          </select>
        </label>

        <div className="mx-2 h-6 w-px bg-slate-200" />

        <Button
          variant={editMode ? "default" : "outline"}
          size="sm"
          className="gap-1.5"
          onClick={toggleEditMode}
        >
          {editMode ? (
            <><Lock className="h-4 w-4" /> Exit Edit</>
          ) : (
            <><Edit3 className="h-4 w-4" /> Edit Layout</>
          )}
        </Button>

        {/* Site-plan underlay controls — always available. */}
        <div className="mx-2 h-6 w-px bg-slate-200" />
        <Button
          variant={underlay.visible ? "default" : "outline"}
          size="sm"
          className="gap-1.5"
          onClick={() => setUnderlayVisible(!underlay.visible)}
          title="Show or hide the site-plan backdrop"
        >
          <ImageIcon className="h-4 w-4" /> Site Plan
        </Button>
        <Button
          variant={showLabels ? "default" : "outline"}
          size="sm"
          className="gap-1.5"
          onClick={toggleLabels}
          title="Show machine names, or hide them to keep only the status lights"
        >
          <Tag className="h-4 w-4" /> {showLabels ? "Names" : "Lights Only"}
        </Button>
        <label className="flex items-center gap-2 text-xs text-slate-500" title="Site-plan backdrop opacity">
          <span>Opacity</span>
          <input
            type="range"
            min={0}
            max={100}
            value={Math.round(underlay.opacity * 100)}
            onChange={(e) => setUnderlayOpacity(Number(e.target.value) / 100)}
            className="h-1.5 w-24 cursor-pointer accent-slate-700"
          />
        </label>

        {editMode ? (
          <>
            <div className="mx-2 h-6 w-px bg-slate-200" />

            <Button variant="outline" size="sm" className="gap-1.5" onClick={addBuilding}>
              <Building2 className="h-4 w-4" /> Add Building
            </Button>

            <Button
              variant={snapEnabled ? "default" : "outline"}
              size="sm"
              className="gap-1.5"
              onClick={toggleSnap}
              title="Snap to a 5m grid"
            >
              <Grid3x3 className="h-4 w-4" /> Snap
            </Button>

            <div className="ml-auto flex items-center gap-2">
              {hasUnbound ? (
                <span className="text-xs font-medium text-amber-600">
                  Bind pasted copies before saving
                </span>
              ) : dirty ? (
                <span className="text-xs font-medium text-amber-600">Unsaved changes</span>
              ) : null}
              <Button
                variant="default"
                size="sm"
                className="gap-1.5"
                disabled={!dirty || hasUnbound || saveMutation.isPending || plantId == null}
                onClick={() => saveMutation.mutate()}
              >
                {saveMutation.isPending ? (
                  <Loader2 className="h-4 w-4 animate-spin" />
                ) : (
                  <Save className="h-4 w-4" />
                )}
                Save Layout
              </Button>
              <Button variant="outline" size="sm" className="gap-1.5" onClick={resetView}>
                Reset View
              </Button>
            </div>
          </>
        ) : (
          <div className="ml-auto flex items-center gap-2">
            <Button variant="outline" size="sm" className="gap-1.5" onClick={resetView}>
              Reset View
            </Button>
          </div>
        )}
      </div>

      {/* Canvas + inspector */}
      <div className="relative flex min-h-0 flex-1">
        <div className="relative min-w-0 flex-1">
          <PlantSceneV3 controlsRef={controlsRef} />

          <PlantPerformancePanel />

          {isLoading ? (
            <div className="pointer-events-none absolute inset-0 flex items-center justify-center bg-white/40">
              <span className="flex items-center gap-2 rounded-md bg-white/90 px-3 py-2 text-sm text-slate-600 shadow">
                <Loader2 className="h-4 w-4 animate-spin" /> Loading layout…
              </span>
            </div>
          ) : null}

          {saveMutation.isError ? (
            <div className="absolute left-3 top-3 rounded-md bg-rose-50 px-3 py-2 text-xs text-rose-700 shadow">
              Failed to save layout. Please try again.
            </div>
          ) : null}

          {/* Help hint */}
          <div className="pointer-events-none absolute bottom-3 left-3 rounded-md bg-white/85 px-3 py-2 text-[11px] leading-relaxed text-slate-600 shadow-sm backdrop-blur">
            {editMode ? (
              <>
                <div><b>Left-drag</b> a block to move it</div>
                <div><b>Left-drag</b> empty space to pan · <b>Right-drag</b> to orbit</div>
                <div><b>Scroll</b> or the buttons to zoom — the site plan sharpens as you zoom in</div>
              </>
            ) : (
              <>
                <div><b>Left-drag</b> to pan · <b>Right-drag</b> to orbit</div>
                <div><b>Scroll</b> or the buttons to zoom — the site plan sharpens as you zoom in</div>
              </>
            )}
          </div>

          {/* Zoom controls */}
          <div className="absolute bottom-3 right-3 flex flex-col gap-1.5">
            <IconBtn title="Zoom in" onClick={() => dolly(0.82)}>
              <ZoomIn className="h-4 w-4" />
            </IconBtn>
            <IconBtn title="Zoom out" onClick={() => dolly(1.22)}>
              <ZoomOut className="h-4 w-4" />
            </IconBtn>
          </div>
        </div>

        {editMode ? <Inspector /> : null}
      </div>
    </div>
  );
}
