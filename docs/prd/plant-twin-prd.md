# Plant Digital Twin PRD

## 1. Document Purpose

This PRD describes the current implemented state of the **Plant Digital Twin**
module: a 2.5D factory-layout editor that traces a real CAD plant drawing. The
backdrop is the original **vector PDF**, rendered with a level-of-detail (LOD)
strategy so it stays crisp when zoomed in. The module stores **one shared layout
per plant** in the backend and binds placed machines to real **Master Data**
machine records.

When this module's requirements change, this document must be updated in the same
change set so it continues to describe the actual product behavior.

## 2. Product Scope

### In Scope

- A 2.5D plant-layout editor rendered with Three.js / react-three-fiber.
- The real CAD plant drawing shown flat on the ground as a tracing backdrop,
  rendered from a **vector PDF** via pdf.js and re-rasterized at higher DPI as
  the camera zooms in.
- One **shared layout per plant**, persisted in the backend and visible to every
  user (no per-user copies).
- A **plant selector** to choose which plant's layout to view/edit.
- Placement of machine blocks **bound to Master Data machines**, picked from an
  HPT-grouped dropdown; the same master machine cannot be placed twice in a
  layout. A placed machine renders as its mapped **3D model** when its Master
  Data `machine_type` is set, otherwise as a plain block.
- **Copy / paste** of a placed machine (toolbar buttons or Cmd/Ctrl+C/V): a paste
  creates an unbound copy that reuses the source's 3D model, size, colour and
  rotation; it must be **re-bound** to a real master machine before it can be saved.
- **Re-binding** a placement to a different master machine from the Inspector
  (changing its machine id and 3D model), preserving the on-site scale.
- Placement and editing of buildings (areas) on top of the backdrop.
- Rotation, uniform scaling and drag-to-move of placed machines.
- A floating **status label** on every machine that adapts to the **global zoom**
  level: a bare status dot when zoomed out, the dot + machine name when zoomed in
  (all machines toggle together, independent of view angle). Clicking the tag
  opens a closable **status board** (看板) with KPIs and active alarms; several
  boards can be open at once. The zoom tiers keep name tags from stacking.
  *Status/alarm data is demo-only* (deterministic placeholder) until live
  telemetry is wired in.
- A collapsible **plant performance board** overlay (top-right of the scene)
  showing a demo snapshot of plant-wide KPIs — per-HPT performance, overall OEE,
  inventory and quality — each compared against its target, with an on-target
  count. It can be opened, collapsed and closed. *All figures are demo-only*
  (static placeholders) and not linked to live system data.
- Camera navigation (pan / orbit / zoom) and explicit **Save Layout** to the
  backend.

### Out of Scope in Current Implementation

- Access control / permissions: any authenticated user can view and edit any
  plant's layout (planned, not implemented).
- Layout import/export files.
- **Live** machine status / alarms: the status labels and boards show a
  deterministic **demo** status (red/amber/green), not real telemetry (planned).
- Multi-page PDFs: only the **first page** of the PDF is rendered.
- Tiled (per-region) super-resolution: the whole page is rendered at one DPI
  level at a time, capped by the GPU texture limit.

## 3. Technology

| Library | Version |
| --- | --- |
| three | ^0.169.0 |
| @react-three/fiber | ^8.17.10 |
| @react-three/drei | ^9.114.3 |
| pdfjs-dist | ^4.10.38 |

The CAD backdrop source is a **per-plant** static PDF served from
`frontend/public/` by filename convention (`/plant-layout-<plantId>.pdf`, e.g.
`/plant-layout-1.pdf`, ~16 MB each). Each plant shows its own drawing; a plant
with no PDF file renders no backdrop (the request 404s and is handled silently)
instead of borrowing another plant's layout. The pdf.js web worker is bundled by
Vite and loaded lazily with the route. All other scene objects are Three.js
box primitives or the parametric machine models.

### Machine 3D model mapping

Each placed machine is rendered from its Master Data `machine_type`:

- `machine_type` is a per-machine field stored in Master Data, one of
  `mixing`, `extruder`, `calendar`, `assembly`, `curing`, or empty.
- When set, the twin renders the matching detailed parametric model
  (`MachineModel`), non-uniformly scaled to fit the placement's
  `width × height × depth` footprint.
- When empty (or an unknown value), the machine falls back to a plain block.
- On placement, a machine with a known type defaults its footprint to the
  model's native size × the default 1.5× scale; existing placements keep their
  stored size. The Inspector resizes model-backed machines with a single uniform
  **Scale** that keeps native proportions, so width/depth/height stay locked to
  the catalog footprint × scale.
- The mapping is resolved server-side: `machine_type` is returned on the layout
  and machine-options responses (read-only, not part of the save payload).

### Machine status label & board (demo)

Every placed machine carries a floating, screen-aligned **status label** rendered
as HTML (`drei <Html>`), not a textured plane — so there is no dark backdrop and
the typography stays crisp at any zoom:

- The label has **two zoom tiers**, driven by the **global orbit zoom** (the
  camera-to-target distance, shared by all machines — *not* each machine's own
  distance), so every machine shows or hides its name **together**, regardless of
  view angle:
  - **Zoomed out** (orbit distance beyond ~620 m): only a bare coloured **status
    dot** renders on every machine, no names — so name tags never pile up.
  - **Zoomed in** (orbit distance within ~620 m): every machine's **pill** shows
    the status dot + the machine name.
- The dot is green (running), amber (warning), red (fault) or grey (idle);
  warning/fault dots pulse. The selected machine's pill turns blue.
- The detailed **status board** (看板) is **opened on demand by clicking** the
  machine's tag (the name pill, or the bare status dot when far). Clicking again
  or the board's **close (×)** button dismisses it. Boards are **independent per
  machine**, so several can be open at once. The board shows: a status badge, a
  2×2 KPI grid (OEE, Output, Cycle, Temp) and an **active alarms** list (code +
  description, severity-coloured) or "No active alarms".
- The label container is non-interactive (`pointer-events: none`) so it never
  blocks selecting or dragging the machine underneath; only the tag button and
  the open board itself are clickable (`pointer-events: auto`).
- **Status/alarm values are demo-only**: a deterministic placeholder derived from
  the placement id (stable per machine), defined in `machineStatus.ts`. This is
  the integration point for real telemetry (WebSocket / query) later — the board
  UI already consumes the `MachineStatusDemo` shape.

### Plant performance board (demo)

A floating **plant performance board** sits in the **top-right** of the scene as
an HTML overlay (`PlantPerformancePanel`), giving an at-a-glance plant-wide
summary independent of any single machine:

- It starts as a compact **"Plant Performance"** button; clicking it opens the
  panel. The panel can be **collapsed** (chevron, keeps just the header) or
  **closed** (×, back to the button).
- **Target compliance summary**: a count of how many KPIs currently meet their
  target (e.g. "6 / 8 KPIs on target"), green when all pass, amber otherwise.
- **Headline KPIs** (value + target, direction-aware pass/fail): overall **OEE**,
  **Quality FPY**, and **Inventory** coverage (lower-is-better).
- **Per-HPT performance**: a row per HPT (Mixing, Extrusion, Calendering,
  Assembly, Curing) with its performance %, a progress bar coloured by
  pass/fail, and a tick marking the target position on the bar.
- Each metric is evaluated against its target **direction-aware** (higher-is-
  better for OEE/quality/performance, lower-is-better for inventory days).
- **All values are static demo placeholders** defined in
  `PlantPerformancePanel.tsx` — the board is **not linked to live system data**.

### Copy / paste & re-binding

- A selected machine can be **copied** (Inspector button or Cmd/Ctrl+C) into a
  per-session clipboard capturing its size, colour, rotation and 3D model type.
- **Paste** (Inspector button, the top-of-Inspector button when a clipboard
  exists, or Cmd/Ctrl+V) drops a new copy near the source. The copy is **unbound**
  (no master machine) and labelled "Unassigned copy"; it renders from the copied
  model type.
- An unbound copy shows an amber warning and is **re-bound** by selecting an
  unplaced master machine in the same **Add Machine** picker (which switches to
  "Assign Machine ID" mode while an unbound copy is selected). Binding updates
  the machine id / HPT / unit / model and keeps the current on-site scale.
- **Save is blocked** while any placement is still unbound; the toolbar shows
  "Bind pasted copies before saving". There is no standalone "Add 3D Model"
  action — 3D models exist only on the place-machine path.

## 4. PDF Backdrop & Level of Detail

- The active plant's PDF first page is loaded with pdf.js and rasterized into an
  offscreen `<canvas>`, which is used as a Three.js `CanvasTexture`. Switching
  plant reloads the matching `plant-layout-<plantId>.pdf` and clears the previous
  drawing.
- **Caching for fast re-entry:** the downloaded PDF bytes, the parsed pdf.js
  document proxy, and the first low-res rasterized canvas are each cached at
  module scope, keyed by URL, and kept alive for the whole session. Re-visiting
  the twin reuses the parsed document and repaints the backdrop instantly from
  the cached raster instead of re-downloading, re-parsing (~16 MB) or
  re-rendering; higher-DPI levels still render on demand as the camera zooms.
- The static PDF is served by nginx with `Cache-Control: public, no-cache`, so a
  full page reload revalidates via ETag (a tiny 304) rather than re-downloading
  the file, while an updated drawing is still picked up immediately.
- The page is stretched to fill the configured site footprint (so a mismatched
  aspect ratio is slightly distorted).
- A transparent PDF background is painted white so the drawing reads as paper.
- **LOD:** on each throttled frame check (~4×/sec) the component estimates how
  many texels are needed across the site width to match one screen pixel, then
  picks the smallest render width from a fixed ladder
  (`1024 → 16384 px`, capped by `gl.capabilities.maxTextureSize`, hard-capped at
  8192). When the level changes, the page is re-rendered at that DPI and the old
  texture is disposed. Because the source is vector, zooming in yields a sharper
  raster.
- Texture filtering uses mipmaps, linear min/mag filtering and max anisotropy.

## 5. Site & Scale

- Default site footprint: **1000 m (X / width) × 750 m (Z / depth)**, editable in
  the Inspector (range 50–5000 m).
- Grid overlay: 10 m cells, 50 m sections.
- Snap step when snapping is enabled: **5 m**.
- Camera zoom distance range: **20 m – 2400 m** (close zoom lets PDF detail be
  inspected).

## 6. Persistence & Backend API

- Layout state is stored **server-side**, one row per plant in the
  `plant_layouts` table (`plant_id` unique, layout as a JSONB `data` blob,
  `updated_by_id`, timestamps). Migration `0023_add_plant_layout`.
- The frontend Zustand store is **not** persisted to `localStorage`; it is
  hydrated from the backend per selected plant and tracks a `dirty` flag.
- Saving is **explicit** via the *Save Layout* button (no auto-save); the button
  is enabled only when there are unsaved changes.
- Default backdrop opacity is **0.95**.

### API (prefix `/api/v1/plant-twin`, JWT required)

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/machine-options?plant_id=` | Active Master Data machines for the plant, grouped by MU → HPT, for the placement picker. |
| GET | `/layout?plant_id=` | The shared layout for the plant; returns empty defaults (site 1000×750, underlay visible/0.95) if none exists yet. Machine placements are resolved with their `machine_id`, `name`, `hpt_id`, `hpt_name`, `mu_name`; placements whose master machine no longer exists in the plant are dropped. |
| PUT | `/layout?plant_id=` | Replace the plant's layout. Validates that every placed machine belongs to the plant (**422** otherwise) and that no machine is placed twice (**409** otherwise); upserts the row. |

### Master Data binding

- Each machine placement stores `master_machine_id` referencing `machines.id`.
- Identity fields (`machine_id`, `name`, `hpt_name`, `mu_name`) are resolved on
  read from Master Data and are **read-only** in the Inspector; only visual
  properties (size, color, rotation, position, lock) are editable.
- Machines are grouped/classified by their HPT, and the per-HPT machine dropdown
  lists the machine IDs; machines already placed in the layout are excluded.

## 7. Functional Requirements

The editor uses a shared set of scene block components (`MachineBlock`,
`BuildingBlock`, `ModelMesh`, `useObjectDrag`) and layout types.

### 7.1 CAD Backdrop (always available)

- Toggle the CAD PDF backdrop visibility (`CAD PDF` button).
- Adjust backdrop opacity 0–100% (toolbar slider).

### 7.2 Edit Mode (Edit Layout)

- Add a machine bound to Master Data via the Inspector picker (HPT dropdown →
  machine dropdown → *Place machine*). A machine with a mapped 3D model type is
  placed at its catalog footprint × the default 1.5× scale; a typeless machine is
  placed as a plain 20 × 20 × 12 m block. Already-placed machines are excluded
  from the dropdown; duplicates are blocked client- and server-side.
- Add building/area (default 120 × 90 m).
- **Copy / paste** a selected machine (Inspector buttons or Cmd/Ctrl+C/V); the
  pasted copy is unbound and is re-bound by selecting a machine in the **Add
  Machine** picker (it switches to "Assign Machine ID" mode) before saving.
- Drag to move; rotate machines in ±15° steps.
- Edit machine size: model-backed machines use a single uniform **Scale**
  (0.2×–20×) that preserves the catalog's native proportions; typeless block
  machines keep free width/depth/height inputs. Color is editable for both;
  machine identity (Machine ID / HPT / Unit) is shown read-only. Lock / unlock
  and remove any object.
- Inspector panel: machine picker, paste button (when a copy exists), site
  width/depth, quick stats, and the selected-object edit form.
- Grid snapping toggle (5 m alignment).
- **Save Layout** button (shows an "Unsaved changes" indicator; disabled while
  any pasted copy is still unbound) and Reset View.

### 7.3 Browse Mode

- Left-drag to pan, right-drag to orbit, wheel/buttons to zoom (20 m – 2400 m).

## 8. UI Structure

- Route: `/plant-digital-twin`; sidebar entry "Plant Digital Twin".
- Top toolbar: Plant selector, Edit Layout toggle, CAD PDF toggle + opacity
  slider; in edit mode also Add Building, Snap toggle, Save Layout (with unsaved-
  changes indicator), Reset View.
- Main area: 3D canvas with a loading overlay while the layout hydrates, a help
  hint (bottom-left, noting the PDF sharpens on zoom) and zoom buttons
  (bottom-right).
- Inspector (edit mode): Master Data machine picker (doubles as the re-bind
  control for unbound copies), paste-copy button (when a machine has been
  copied), site dimensions, and the selected-object editor (machine identity
  shown read-only).

## 9. Implementation Notes

- Frontend lives in `features/plant-twin/`: the page, Zustand store, API client,
  the `scene/` components (CAD PDF backdrop with zoom-aware LOD, ground, scene
  blocks, and the detailed parametric machine models), and `machineStatus.ts`
  (demo status/alarm source feeding the floating status labels/boards).
- The layout is a backend-persisted, shared-per-plant resource, and placed
  machines are bound to Master Data.

## 10. Current Limitations

- No access control: any authenticated user can edit any plant's layout.
- Last write wins; there is no concurrent-edit locking or conflict resolution.
- No import/export of layout files.
- Machine status labels/boards show **demo** data only; there is no live
  telemetry feed yet.
- Only the first PDF page is rendered; multi-page drawings are not supported.
- Whole-page LOD only (no per-region tiling); maximum sharpness is bounded by the
  GPU texture limit (capped at 8192 px on the long edge).
- The PDF is stretched to the configured site footprint; a mismatched aspect
  ratio is slightly distorted.
