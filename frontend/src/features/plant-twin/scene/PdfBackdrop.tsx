import { useEffect, useMemo, useRef, useState } from "react";
import { useFrame, useThree } from "@react-three/fiber";
import * as THREE from "three";
import { DoubleSide } from "three";
import type { OrbitControls as OrbitControlsImpl } from "three-stdlib";
import * as pdfjsLib from "pdfjs-dist";
import type { PDFDocumentProxy, PDFPageProxy } from "pdfjs-dist";
// Vite resolves `?url` to the emitted asset URL for the pdf.js web worker.
import pdfWorkerUrl from "pdfjs-dist/build/pdf.worker.min.mjs?url";

pdfjsLib.GlobalWorkerOptions.workerSrc = pdfWorkerUrl;

/**
 * Per-plant CAD drawing served from `frontend/public/`, by filename convention
 * (`plant-layout-<plantId>.pdf`). Each plant has its own drawing; plants without
 * one simply render no backdrop instead of borrowing another plant's layout.
 */
function pdfUrlForPlant(plantId: number): string {
  return `/plant-layout-${plantId}.pdf`;
}

/**
 * Fetch the PDF bytes once per plant and share the result across mounts. pdf.js'
 * URL transport issues range requests and aborts streams as it re-renders,
 * which proved fragile behind nginx; loading the whole file into an ArrayBuffer
 * ourselves (a single 200 response) is reliable.
 */
const pdfBytesByUrl = new Map<string, Promise<ArrayBuffer>>();
function loadPdfBytes(url: string): Promise<ArrayBuffer> {
  let promise = pdfBytesByUrl.get(url);
  if (!promise) {
    promise = fetch(url)
      .then((res) => {
        if (!res.ok) throw new Error(`PDF request failed: ${res.status}`);
        return res.arrayBuffer();
      })
      .catch((err) => {
        // Allow a later mount to retry instead of caching the failure.
        pdfBytesByUrl.delete(url);
        throw err;
      });
    pdfBytesByUrl.set(url, promise);
  }
  return promise;
}

/**
 * Parse the PDF document once per plant and keep it alive for the whole session.
 * Re-parsing a ~16 MB vector CAD file on every visit to the twin is the main
 * cause of the slow re-entry, so the parsed document proxy is cached and the
 * page is *not* destroyed on unmount (it is reused on the next mount).
 */
const pdfDocByUrl = new Map<string, Promise<PDFDocumentProxy>>();
function loadPdfDoc(url: string): Promise<PDFDocumentProxy> {
  let promise = pdfDocByUrl.get(url);
  if (!promise) {
    promise = loadPdfBytes(url)
      // pdf.js transfers (neuters) the buffer it is given, so hand it a copy and
      // keep the shared bytes cache intact for future use.
      .then((bytes) => pdfjsLib.getDocument({ data: bytes.slice(0) }).promise)
      .catch((err) => {
        pdfDocByUrl.delete(url);
        throw err;
      });
    pdfDocByUrl.set(url, promise);
  }
  return promise;
}

/**
 * The first (low-res) rasterized page, cached per plant as a CPU-side canvas.
 * Reused to paint an instant backdrop on re-entry without re-rendering pdf.js;
 * a fresh GPU texture is rebuilt from it cheaply in each new WebGL context.
 */
const baseCanvasByUrl = new Map<string, HTMLCanvasElement>();

/**
 * Candidate render widths (px) for the full PDF page. The closer the camera is,
 * the higher the level used, so the vector drawing stays crisp instead of being
 * a single stretched raster (the V2 limitation). Levels above the GPU texture
 * limit are filtered out.
 */
const LEVEL_WIDTHS = [1024, 1536, 2048, 3072, 4096, 6144, 8192, 12288, 16384];

interface PdfBackdropProps {
  /** Active plant; selects which CAD drawing is loaded. */
  plantId: number;
  /** Site width (X) in meters; the page is stretched to fill it, as in V2. */
  width: number;
  /** Site depth (Z) in meters. */
  depth: number;
  /** Backdrop opacity, 0..1. */
  opacity: number;
  controlsRef: React.MutableRefObject<OrbitControlsImpl | null>;
}

/**
 * Renders the CAD plant drawing (a vector PDF) flat on the ground as a tracing
 * backdrop. The page is rasterized with pdf.js into a CanvasTexture and
 * re-rendered at progressively higher DPI as the camera zooms in (level-of-detail),
 * so detail stays sharp at close range.
 */
export function PdfBackdrop({ plantId, width, depth, opacity, controlsRef }: PdfBackdropProps) {
  const { gl, camera } = useThree();

  const pageRef = useRef<PDFPageProxy | null>(null);
  const renderingRef = useRef(false);
  /** Active plant's PDF url, read inside render callbacks for caching. */
  const urlRef = useRef("");
  /** Index into `levels` currently shown; -1 until the first render lands. */
  const levelRef = useRef(-1);
  const lastCheckRef = useRef(0);
  /** Camera distance + settle tracking, used to debounce LOD upgrades. */
  const lastDistRef = useRef(0);
  const stableSinceRef = useRef(0);
  const targetRef = useRef(new THREE.Vector3());

  const [texture, setTexture] = useState<THREE.CanvasTexture | null>(null);

  // Available LOD levels, capped to what this GPU can hold.
  const levels = useMemo(() => {
    const maxTex = Math.min(8192, gl.capabilities.maxTextureSize || 4096);
    const usable = LEVEL_WIDTHS.filter((w) => w <= maxTex);
    return usable.length > 0 ? usable : [Math.min(2048, maxTex)];
  }, [gl]);

  const maxAnisotropy = useMemo(() => gl.capabilities.getMaxAnisotropy(), [gl]);

  /** Build a GPU texture from an already-rasterized canvas (cheap). */
  const buildTexture = useMemo(() => {
    return (canvas: HTMLCanvasElement) => {
      const tex = new THREE.CanvasTexture(canvas);
      tex.colorSpace = THREE.SRGBColorSpace;
      tex.anisotropy = maxAnisotropy;
      tex.minFilter = THREE.LinearMipmapLinearFilter;
      tex.magFilter = THREE.LinearFilter;
      tex.generateMipmaps = true;
      tex.needsUpdate = true;
      // Force the texture onto the GPU before it is shown, so swapping the
      // material map never renders an un-uploaded (grey) frame.
      try {
        gl.initTexture(tex);
      } catch {
        // initTexture is best-effort; ignore if unavailable.
      }
      return tex;
    };
  }, [maxAnisotropy, gl]);

  /** Rasterize the whole page at the given level and swap in a fresh texture. */
  const renderAtLevel = useMemo(() => {
    return (levelIndex: number) => {
      const page = pageRef.current;
      if (!page || renderingRef.current) return;

      const idx = Math.max(0, Math.min(levels.length - 1, levelIndex));
      const targetPx = levels[idx];
      renderingRef.current = true;

      const baseViewport = page.getViewport({ scale: 1 });
      const scale = targetPx / baseViewport.width;
      const viewport = page.getViewport({ scale });

      const canvas = document.createElement("canvas");
      canvas.width = Math.max(1, Math.round(viewport.width));
      canvas.height = Math.max(1, Math.round(viewport.height));
      const ctx = canvas.getContext("2d");
      if (!ctx) {
        renderingRef.current = false;
        return;
      }
      // Many CAD PDFs have a transparent background; paint white so the
      // drawing reads as paper rather than showing the ground plate through it.
      ctx.fillStyle = "#ffffff";
      ctx.fillRect(0, 0, canvas.width, canvas.height);

      page
        .render({ canvasContext: ctx, viewport })
        .promise.then(() => {
          // Cache the first (low-res) raster so re-entry can skip pdf.js render.
          if (idx === 0 && urlRef.current) {
            baseCanvasByUrl.set(urlRef.current, canvas);
          }
          const tex = buildTexture(canvas);
          setTexture((prev) => {
            prev?.dispose();
            return tex;
          });
          levelRef.current = idx;
          renderingRef.current = false;
        })
        .catch((err: unknown) => {
          // SECURITY: never surface internal errors to the UI; log only.
          console.error("[PdfBackdrop] page render failed", err);
          renderingRef.current = false;
        });
    };
  }, [levels, buildTexture]);

  // Load the active plant's PDF first page and do an initial low-res render.
  // Re-runs whenever the plant changes so each plant shows its own drawing
  // (and plants without a drawing show none).
  useEffect(() => {
    let cancelled = false;
    const url = pdfUrlForPlant(plantId);
    urlRef.current = url;
    // Clear any previous plant's drawing while the new one loads.
    pageRef.current = null;
    levelRef.current = -1;
    setTexture((prev) => {
      prev?.dispose();
      return null;
    });

    // Fast path: a previously rendered low-res raster for this plant lets us
    // paint the backdrop instantly, without waiting for pdf.js to re-render.
    const cachedCanvas = baseCanvasByUrl.get(url);
    if (cachedCanvas) {
      setTexture(buildTexture(cachedCanvas));
      levelRef.current = 0;
    }

    loadPdfDoc(url)
      .then((pdf) => {
        if (cancelled || !pdf) return null;
        return pdf.getPage(1);
      })
      .then((page) => {
        if (cancelled || !page) return;
        pageRef.current = page;
        // Only re-render if we couldn't reuse a cached raster above.
        if (!cachedCanvas) renderAtLevel(0);
      })
      .catch((err: unknown) => {
        // A missing per-plant drawing (404) is expected; log and render nothing.
        console.error("[PdfBackdrop] failed to load PDF", err);
      });
    return () => {
      // Keep the parsed document + cached raster alive for the next visit;
      // only stop this mount from mutating state after it unmounts.
      cancelled = true;
    };
  }, [plantId, renderAtLevel, buildTexture]);

  // Dispose the live texture on unmount.
  useEffect(() => {
    return () => {
      texture?.dispose();
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Pick the LOD level from how much of the drawing fills the screen, throttled.
  useFrame((state) => {
    const t = state.clock.elapsedTime;
    if (t - lastCheckRef.current < 0.2) return;
    lastCheckRef.current = t;

    if (!pageRef.current || renderingRef.current) return;

    const persp = camera as THREE.PerspectiveCamera;
    const target = controlsRef.current?.target ?? targetRef.current;
    const distance = camera.position.distanceTo(target);

    // Wait for the camera to settle. The damped zoom motion changes `distance`
    // every frame; re-rasterizing mid-motion causes repeated texture swaps and
    // visible flicker, so only act once the camera has been still for a moment.
    if (Math.abs(distance - lastDistRef.current) > distance * 0.01) {
      lastDistRef.current = distance;
      stableSinceRef.current = t;
      return;
    }
    if (t - stableSinceRef.current < 0.2) return;

    const fov = (persp.fov * Math.PI) / 180;
    const visibleMeters = 2 * distance * Math.tan(fov / 2);
    const screenPx = gl.domElement.clientHeight || 800;
    const metersPerPx = visibleMeters / screenPx;
    if (metersPerPx <= 0) return;

    // Texels needed across the full site width to match one screen pixel.
    const desiredPxWidth = width / metersPerPx;
    let idx = levels.findIndex((w) => w >= desiredPxWidth);
    if (idx === -1) idx = levels.length - 1;

    // Only ever re-render to go *sharper* (zoom in). Zooming out keeps the
    // current higher-res texture and lets mipmaps downscale it, which avoids
    // re-rasterizing — and therefore the grey flicker — while pulling away.
    if (idx > levelRef.current) {
      renderAtLevel(idx);
    }
  });

  if (!texture) return null;

  return (
    <mesh rotation={[-Math.PI / 2, 0, 0]} position={[0, 0.02, 0]}>
      <planeGeometry args={[width, depth]} />
      <meshBasicMaterial
        map={texture}
        transparent
        opacity={opacity}
        depthWrite={false}
        side={DoubleSide}
      />
    </mesh>
  );
}
