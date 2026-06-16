import { useRef } from "react";
import { Billboard, Text } from "@react-three/drei";
import * as THREE from "three";
import type { OrbitControls as OrbitControlsImpl } from "three-stdlib";
import { MachineModel } from "@/features/plant-twin/scene/MachineMesh";
import { MACHINE_SPECS } from "@/features/plant-twin/machineCatalog";
import type { V2Model } from "../types";
import { useObjectDrag } from "./useObjectDrag";
import { V2_SNAP_STEP } from "./MachineBlock";

interface ModelMeshProps {
  model: V2Model;
  selected: boolean;
  snap: boolean;
  editMode: boolean;
  locked: boolean;
  controlsRef: React.MutableRefObject<OrbitControlsImpl | null>;
  onSelect: () => void;
  onMove: (x: number, z: number) => void;
}

/**
 * A detailed parametric machine model (reused from Plant Digital Twin V1),
 * placed on the V2 layout with uniform scaling, rotation and drag-to-move.
 */
export function ModelMesh({
  model,
  selected,
  snap,
  editMode,
  locked,
  controlsRef,
  onSelect,
  onMove,
}: ModelMeshProps) {
  const groupRef = useRef<THREE.Group>(null);
  const { x, z, rotation, scale, type, name } = model;
  const spec = MACHINE_SPECS[type];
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

  // Footprint of the model in native V1 meters (before scaling).
  const { w, d, h } = spec.size;
  const labelWidth = Math.max(w, name.length * 4);

  return (
    <group
      ref={groupRef}
      position={[x, 0, z]}
      rotation={[0, rotation, 0]}
      scale={scale}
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
      <MachineModel type={type} color={spec.color} />

      {/* Transparent bounding box so the whole footprint is clickable/draggable. */}
      <mesh position={[0, h / 2, 0]}>
        <boxGeometry args={[w, h, d]} />
        <meshBasicMaterial transparent opacity={0} depthWrite={false} />
      </mesh>

      {/* Selection outline. */}
      {selected ? (
        <lineSegments position={[0, h / 2, 0]}>
          <edgesGeometry args={[new THREE.BoxGeometry(w + 1, h + 1, d + 1)]} />
          <lineBasicMaterial color="#2563eb" />
        </lineSegments>
      ) : null}

      {/* Floating name tag (kept in local space so it scales with the model). */}
      <Billboard position={[0, h + 4, 0]}>
        <mesh>
          <planeGeometry args={[labelWidth, 4.5]} />
          <meshBasicMaterial color={selected ? "#2563eb" : "#1e293b"} transparent opacity={0.92} />
        </mesh>
        <Text position={[0, 0, 0.1]} fontSize={2.6} color="#ffffff" anchorX="center" anchorY="middle">
          {name}
        </Text>
      </Billboard>
    </group>
  );
}
