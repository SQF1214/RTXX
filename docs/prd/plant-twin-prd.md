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
  layout.
- Placement and editing of buildings (areas) on top of the backdrop.
- Placement of detailed parametric 3D machine models, with uniform scale,
  rotation and drag-to-move.
- Camera navigation (pan / orbit / zoom) and explicit **Save Layout** to the
  backend.

### Out of Scope in Current Implementation

- Access control / permissions: any authenticated user can view and edit any
  plant's layout (planned, not implemented).
- Layout import/export files.
- Real-time machine status visualization.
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

## 4. PDF Backdrop & Level of Detail

- The active plant's PDF first page is loaded with pdf.js and rasterized into an
  offscreen `<canvas>`, which is used as a Three.js `CanvasTexture`. Switching
  plant reloads the matching `plant-layout-<plantId>.pdf` and clears the previous
  drawing.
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
  machine dropdown → *Place machine*); default block 20 × 20 × 12 m. Already-
  placed machines are excluded from the dropdown; duplicates are blocked client-
  and server-side.
- Add building/area (default 120 × 90 m).
- Add one of the five detailed machine models (Mixing, Extruder, Calender,
  Assembly, Curing) at a default 3× scale.
- Drag to move; rotate machines/models in ±15° steps; scale models 0.2×–20×.
- Edit machine visual props (width/depth/height/color); machine identity is
  read-only (from Master Data). Lock / unlock and remove any object.
- Inspector panel: machine picker, Add 3D Model buttons, site width/depth, quick
  stats, and the selected-object edit form.
- Grid snapping toggle (5 m alignment).
- **Save Layout** button (shows an "Unsaved changes" indicator) and Reset View.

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
- Inspector (edit mode): Master Data machine picker, Add 3D Model buttons, site
  dimensions, and the selected-object editor (machine identity read-only).

## 9. Implementation Notes

- Frontend lives in `features/plant-twin/`: the page, Zustand store, API client,
  and the `scene/` components (CAD PDF backdrop with zoom-aware LOD, ground,
  scene blocks, and the detailed parametric machine models).
- The layout is a backend-persisted, shared-per-plant resource, and placed
  machines are bound to Master Data.

## 10. Current Limitations

- No access control: any authenticated user can edit any plant's layout.
- Last write wins; there is no concurrent-edit locking or conflict resolution.
- No import/export of layout files.
- No live machine-status overlay.
- Only the first PDF page is rendered; multi-page drawings are not supported.
- Whole-page LOD only (no per-region tiling); maximum sharpness is bounded by the
  GPU texture limit (capped at 8192 px on the long edge).
- The PDF is stretched to the configured site footprint; a mismatched aspect
  ratio is slightly distorted.
