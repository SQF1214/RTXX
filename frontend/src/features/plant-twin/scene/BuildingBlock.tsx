import { useMemo, useRef } from "react";
import { Text } from "@react-three/drei";
import * as THREE from "three";
import type { OrbitControls as OrbitControlsImpl } from "three-stdlib";
import type { V2Building } from "../types";
import { useObjectDrag } from "./useObjectDrag";
import { V2_SNAP_STEP } from "./MachineBlock";

interface BuildingBlockProps {
  building: V2Building;
  selected: boolean;
  snap: boolean;
  editMode: boolean;
  locked: boolean;
  controlsRef: React.MutableRefObject<OrbitControlsImpl | null>;
  onSelect: () => void;
  onMove: (x: number, z: number) => void;
}

const WALL_HEIGHT = 8;
const WALL_THICKNESS = 1.2;

/** A roofless building area: floor slab + four low perimeter walls. */
export function BuildingBlock({
  building,
  selected,
  snap,
  editMode,
  locked,
  controlsRef,
  onSelect,
  onMove,
}: BuildingBlockProps) {
  const { x, z, width, depth, color, name } = building;
  const groupRef = useRef<THREE.Group>(null);
  const canDrag = editMode && !locked;
  const { onPointerDown } = useObjectDrag({
    position: { x, z },
    snap,
    snapStep: V2_SNAP_STEP,
    enabled: canDrag,
    controlsRef,
    onMove,
    onStart: onSelect,
  });

  const wallColor = useMemo(() => new THREE.Color(color).multiplyScalar(0.82).getStyle(), [color]);

  return (
    <group
      ref={groupRef}
      position={[x, 0, z]}
      onPointerDown={canDrag ? onPointerDown : undefined}
      onClick={
        editMode
          ? (e: { stopPropagation: () => void }) => {
              e.stopPropagation();
              onSelect();
            }
          : undefined
      }
      onPointerOver={() => {
        if (canDrag) document.body.style.cursor = "grab";
        else if (editMode && locked) document.body.style.cursor = "not-allowed";
      }}
      onPointerOut={() => (document.body.style.cursor = "auto")}
    >
      {/* Floor slab. */}
      <mesh position={[0, 0.3, 0]} receiveShadow>
        <boxGeometry args={[width, 0.6, depth]} />
        <meshStandardMaterial color={color} transparent opacity={0.55} />
      </mesh>

      {/* Perimeter walls (no roof). */}
      <Wall length={width} height={WALL_HEIGHT} color={wallColor} position={[0, WALL_HEIGHT / 2, -depth / 2]} />
      <Wall length={width} height={WALL_HEIGHT} color={wallColor} position={[0, WALL_HEIGHT / 2, depth / 2]} />
      <Wall length={depth} height={WALL_HEIGHT} color={wallColor} rotationY={Math.PI / 2} position={[-width / 2, WALL_HEIGHT / 2, 0]} />
      <Wall length={depth} height={WALL_HEIGHT} color={wallColor} rotationY={Math.PI / 2} position={[width / 2, WALL_HEIGHT / 2, 0]} />

      {/* Selection highlight. */}
      {selected ? (
        <lineSegments position={[0, WALL_HEIGHT / 2 + 0.1, 0]}>
          <edgesGeometry args={[new THREE.BoxGeometry(width + 1, WALL_HEIGHT + 1, depth + 1)]} />
          <lineBasicMaterial color="#2563eb" />
        </lineSegments>
      ) : null}

      {/* Floating name label laid flat on the slab. */}
      <Text
        position={[0, WALL_HEIGHT + 4, 0]}
        rotation={[-Math.PI / 2, 0, 0]}
        fontSize={12}
        color="#334155"
        anchorX="center"
        anchorY="middle"
        outlineWidth={0.4}
        outlineColor="#ffffff"
      >
        {name}
      </Text>
    </group>
  );
}

function Wall({
  length,
  height,
  color,
  position,
  rotationY = 0,
}: {
  length: number;
  height: number;
  color: string;
  position: [number, number, number];
  rotationY?: number;
}) {
  return (
    <mesh position={position} rotation={[0, rotationY, 0]} castShadow receiveShadow>
      <boxGeometry args={[length, height, WALL_THICKNESS]} />
      <meshStandardMaterial color={color} transparent opacity={0.55} />
    </mesh>
  );
}
