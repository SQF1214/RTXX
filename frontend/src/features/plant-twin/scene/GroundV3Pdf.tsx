import { Grid } from "@react-three/drei";
import { useMemo } from "react";
import * as THREE from "three";
import { DoubleSide } from "three";
import type { OrbitControls as OrbitControlsImpl } from "three-stdlib";
import type { V2Site, V2Underlay } from "../types";
import { PdfBackdrop } from "./PdfBackdrop";

interface GroundV3PdfProps {
  plantId: number | null;
  site: V2Site;
  underlay: V2Underlay;
  controlsRef: React.MutableRefObject<OrbitControlsImpl | null>;
}

/**
 * Site ground plate with the CAD PDF rendered flat on top as a vector-based
 * tracing backdrop (with level-of-detail re-rendering), plus a snap grid and
 * a painted site boundary. This is the V2 PDF variant preserved alongside the
 * raster ImageBackdrop version.
 */
export function GroundV3Pdf({ plantId, site, underlay, controlsRef }: GroundV3PdfProps) {
  const { width, depth } = site;

  // Grid spacing scales with site size: fine cells every 10m, sections every 50m.
  const fade = useMemo(() => Math.max(width, depth) * 1.4, [width, depth]);

  return (
    <group>
      {/* Solid ground plate (slightly larger than the site). */}
      <mesh rotation={[-Math.PI / 2, 0, 0]} position={[0, -0.1, 0]} receiveShadow>
        <planeGeometry args={[width + 120, depth + 120]} />
        <meshStandardMaterial color="#e2e8f0" />
      </mesh>

      {/* Paved site area. */}
      <mesh rotation={[-Math.PI / 2, 0, 0]} position={[0, -0.05, 0]} receiveShadow>
        <planeGeometry args={[width, depth]} />
        <meshStandardMaterial color="#f8fafc" side={DoubleSide} />
      </mesh>

      {/* CAD PDF backdrop, stretched to fill the site footprint. */}
      {underlay.visible && plantId != null ? (
        <PdfBackdrop
          plantId={plantId}
          width={width}
          depth={depth}
          opacity={underlay.opacity}
          controlsRef={controlsRef}
        />
      ) : null}

      {/* Snap grid. */}
      <Grid
        args={[width, depth]}
        cellSize={10}
        cellThickness={0.6}
        cellColor="#cbd5e1"
        sectionSize={50}
        sectionThickness={1.1}
        sectionColor="#94a3b8"
        position={[0, 0.05, 0]}
        infiniteGrid={false}
        fadeDistance={fade}
        fadeStrength={1}
      />

      {/* Site boundary fence line. */}
      <lineSegments position={[0, 0.2, 0]}>
        <edgesGeometry args={[new THREE.BoxGeometry(width, 2, depth)]} />
        <lineBasicMaterial color="#475569" />
      </lineSegments>
    </group>
  );
}
