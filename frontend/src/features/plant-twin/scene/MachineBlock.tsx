import { useMemo, useRef } from "react";
import { Billboard, Text } from "@react-three/drei";
import * as THREE from "three";
import type { OrbitControls as OrbitControlsImpl } from "three-stdlib";
import type { V2Machine } from "../types";
import { useObjectDrag } from "./useObjectDrag";

export const V2_SNAP_STEP = 5;

interface MachineBlockProps {
  machine: V2Machine;
  selected: boolean;
  snap: boolean;
  editMode: boolean;
  locked: boolean;
  controlsRef: React.MutableRefObject<OrbitControlsImpl | null>;
  onSelect: () => void;
  onMove: (x: number, z: number) => void;
}

/** A simple extruded machine block placed on the layout. */
export function MachineBlock({
  machine,
  selected,
  snap,
  editMode,
  locked,
  controlsRef,
  onSelect,
  onMove,
}: MachineBlockProps) {
  const groupRef = useRef<THREE.Group>(null);
  const { x, z, width, depth, height, rotation, color, name } = machine;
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

  const topColor = useMemo(
    () => new THREE.Color(color).lerp(new THREE.Color("#ffffff"), 0.25).getStyle(),
    [color]
  );
  const labelWidth = Math.max(width, name.length * 4);

  return (
    <group
      ref={groupRef}
      position={[x, 0, z]}
      rotation={[0, rotation, 0]}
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
      {/* Block body. */}
      <mesh position={[0, height / 2, 0]} castShadow receiveShadow>
        <boxGeometry args={[width, height, depth]} />
        <meshStandardMaterial color={color} metalness={0.1} roughness={0.7} />
      </mesh>
      {/* Lighter cap to give the block a readable top face. */}
      <mesh position={[0, height + 0.05, 0]} rotation={[-Math.PI / 2, 0, 0]}>
        <planeGeometry args={[width, depth]} />
        <meshStandardMaterial color={topColor} side={THREE.DoubleSide} />
      </mesh>

      {/* Selection outline. */}
      {selected ? (
        <lineSegments position={[0, height / 2, 0]}>
          <edgesGeometry args={[new THREE.BoxGeometry(width + 1.5, height + 1.5, depth + 1.5)]} />
          <lineBasicMaterial color="#2563eb" />
        </lineSegments>
      ) : null}

      {/* Floating name tag. */}
      <Billboard position={[0, height + 14, 0]}>
        <mesh>
          <planeGeometry args={[labelWidth, 9]} />
          <meshBasicMaterial color={selected ? "#2563eb" : "#1e293b"} transparent opacity={0.92} />
        </mesh>
        <Text position={[0, 0, 0.1]} fontSize={5} color="#ffffff" anchorX="center" anchorY="middle">
          {name}
        </Text>
      </Billboard>
    </group>
  );
}
