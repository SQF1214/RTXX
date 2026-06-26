import { useEffect, useMemo, useState } from "react";
import { useThree } from "@react-three/fiber";
import * as THREE from "three";
import { DoubleSide } from "three";

/**
 * Per-plant site-plan image served from `frontend/public/`, by filename
 * convention (`plant-layout-<plantId>.jpg`). Falls back to `plant-layout-1.jpg`
 * when the per-plant image fails to load (so a single shared image can serve
 * all plants without duplicating the file).
 */
function imageUrlForPlant(plantId: number): string {
  return `/plant-layout-${plantId}.jpg`;
}

/**
 * Cache the *decoded* site-plan image (as a CPU-side canvas) by URL. Fetching
 * and decoding a large JPG is the expensive part, so we do it once per plant
 * per session and reuse the canvas across re-mounts and plant switches — a
 * fresh, lightweight GPU texture is built from it on each mount. This mirrors
 * the PDF backdrop, which also caches its rasterized canvas for instant
 * re-entry instead of caching a context-bound GPU texture.
 */
const sourceCache = new Map<string, HTMLCanvasElement>();

/**
 * Load an image from a URL once, downsample it to fit within `maxSize` (the GPU
 * texture-size cap) onto a canvas, then cache and return that canvas. Repeated
 * calls for the same URL resolve immediately from the cache without re-fetching
 * or re-decoding the image.
 */
function loadImageSource(url: string, maxSize: number): Promise<HTMLCanvasElement> {
  const cached = sourceCache.get(url);
  if (cached) return Promise.resolve(cached);
  return new Promise((resolve, reject) => {
    const img = new Image();
    img.onload = () => {
      const { naturalWidth: w, naturalHeight: h } = img;
      // Downsample only if the image exceeds the GPU texture limit; otherwise
      // copy at native size. Drawing to a canvas gives a stable, cacheable
      // source that survives WebGL context loss between page visits.
      const scale = w > maxSize || h > maxSize ? Math.min(maxSize / w, maxSize / h) : 1;
      const canvas = document.createElement("canvas");
      canvas.width = Math.max(1, Math.round(w * scale));
      canvas.height = Math.max(1, Math.round(h * scale));
      const ctx = canvas.getContext("2d");
      if (!ctx) {
        reject(new Error("2D canvas context unavailable"));
        return;
      }
      ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
      sourceCache.set(url, canvas);
      resolve(canvas);
    };
    img.onerror = (err) => reject(err);
    img.src = url;
  });
}

/** Build a GPU texture from a cached canvas source (cheap; no fetch/decode). */
function makeTexture(source: HTMLCanvasElement, anisotropy: number): THREE.Texture {
  const tex = new THREE.Texture(source);
  tex.colorSpace = THREE.SRGBColorSpace;
  tex.anisotropy = anisotropy;
  tex.minFilter = THREE.LinearMipmapLinearFilter;
  tex.magFilter = THREE.LinearFilter;
  tex.generateMipmaps = true;
  tex.needsUpdate = true;
  return tex;
}

interface ImageBackdropProps {
  /** Active plant; selects which site-plan image is loaded. */
  plantId: number;
  /** Site width (X) in meters; the image is stretched to fill it. */
  width: number;
  /** Site depth (Z) in meters. */
  depth: number;
  /** Backdrop opacity, 0..1. */
  opacity: number;
}

/**
 * Renders a raster site-plan image (JPG) flat on the ground as a tracing
 * backdrop. The image is stretched to fill the full site footprint (width ×
 * depth) and placed at the same position as the legacy PDF backdrop so 3D
 * object coordinates are unaffected.
 *
 * Unlike the PDF backdrop there is no progressive LOD — a single high-
 * resolution texture with mipmaps and anisotropic filtering handles all zoom
 * levels on the GPU.
 */
export function ImageBackdrop({ plantId, width, depth, opacity }: ImageBackdropProps) {
  const { gl } = useThree();
  const [texture, setTexture] = useState<THREE.Texture | null>(null);

  const maxAnisotropy = useMemo(() => gl.capabilities.getMaxAnisotropy(), [gl]);
  // Use the GPU's actual texture-size ceiling (up to 16384) so high-res
  // source images like 15360-px-wide site plans aren't unnecessarily
  // downsampled. Most desktop GPUs report 16384; older/mobile may be 8192.
  const maxTexSize = useMemo(
    () => Math.min(16384, gl.capabilities.maxTextureSize || 4096),
    [gl],
  );

  useEffect(() => {
    let cancelled = false;
    const url = imageUrlForPlant(plantId);
    const fallback = `/plant-layout-1.jpg`;

    // Instant path: the decoded source was cached on a previous visit, so just
    // rebuild a lightweight GPU texture — no fetch, no decode, no flash.
    const cachedSource = sourceCache.get(url) ?? sourceCache.get(fallback);
    if (cachedSource) {
      setTexture(makeTexture(cachedSource, maxAnisotropy));
      return () => {
        cancelled = true;
      };
    }

    // First visit for this image: clear the previous plant's image and decode
    // the source once. Fall back to plant 1's image if the per-plant file 404s.
    setTexture(null);
    loadImageSource(url, maxTexSize)
      .catch(() => loadImageSource(fallback, maxTexSize))
      .then((source) => {
        if (!cancelled) setTexture(makeTexture(source, maxAnisotropy));
      })
      .catch((err: unknown) => {
        console.error("[ImageBackdrop] failed to load image", err);
        if (!cancelled) setTexture(null);
      });

    return () => {
      cancelled = true;
    };
  }, [plantId, maxTexSize, maxAnisotropy]);

  // The decoded image source is cached at module scope (one canvas per plant)
  // and kept alive for the whole session — matching the PDF backdrop — so
  // re-entering the twin rebuilds only a lightweight GPU texture instead of
  // re-fetching and re-decoding the image. Dispose just the per-mount texture.
  useEffect(() => {
    return () => {
      texture?.dispose();
    };
  }, [texture]);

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
