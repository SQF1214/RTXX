import { Suspense } from "react";
import { Canvas } from "@react-three/fiber";
import { OrbitControls } from "@react-three/drei";
import * as THREE from "three";
import type { OrbitControls as OrbitControlsImpl } from "three-stdlib";
import { BuildingBlock } from "./BuildingBlock";
import { MachineBlock } from "./MachineBlock";
import { usePlantTwinStore } from "../store";
import { GroundV3Pdf } from "./GroundV3Pdf";
import { asMachineType } from "../machineCatalog";

export const V3_DEFAULT_CAM_PDF = new THREE.Vector3(0, 680, 820);

interface PlantSceneV3PdfProps {
  controlsRef: React.MutableRefObject<OrbitControlsImpl | null>;
}

/**
 * PDF-backed variant of the plant digital twin scene. Uses GroundV3Pdf which
 * renders the vector CAD PDF as the tracing backdrop with level-of-detail
 * re-rasterization as the camera zooms in.
 */
export function PlantSceneV3Pdf({ controlsRef }: PlantSceneV3PdfProps) {
  const plantId = usePlantTwinStore((s) => s.plantId);
  const site = usePlantTwinStore((s) => s.site);
  const underlay = usePlantTwinStore((s) => s.underlay);
  const machines = usePlantTwinStore((s) => s.machines);
  const buildings = usePlantTwinStore((s) => s.buildings);
  const selection = usePlantTwinStore((s) => s.selection);
  const snap = usePlantTwinStore((s) => s.snapEnabled);
  const editMode = usePlantTwinStore((s) => s.editMode);
  const showLabels = usePlantTwinStore((s) => s.showLabels);
  const select = usePlantTwinStore((s) => s.select);
  const moveMachine = usePlantTwinStore((s) => s.moveMachine);
  const moveBuilding = usePlantTwinStore((s) => s.moveBuilding);

  return (
    <Canvas
      shadows
      dpr={[1, 2]}
      camera={{ position: [V3_DEFAULT_CAM_PDF.x, V3_DEFAULT_CAM_PDF.y, V3_DEFAULT_CAM_PDF.z], fov: 35, near: 1, far: 8000 }}
      onPointerMissed={() => select(null)}
      onCreated={({ scene }) => {
        scene.background = new THREE.Color("#eef2f7");
      }}
    >
      <hemisphereLight args={["#ffffff", "#cbd5e1", 0.8]} />
      <ambientLight intensity={0.5} />
      <directionalLight
        position={[500, 800, 400]}
        intensity={1.05}
        castShadow
        shadow-mapSize-width={2048}
        shadow-mapSize-height={2048}
        shadow-camera-left={-700}
        shadow-camera-right={700}
        shadow-camera-top={700}
        shadow-camera-bottom={-700}
        shadow-camera-near={1}
        shadow-camera-far={2500}
      />

      <Suspense fallback={null}>
        <GroundV3Pdf plantId={plantId} site={site} underlay={underlay} controlsRef={controlsRef} />
      </Suspense>

      {buildings.map((building) => (
        <BuildingBlock
          key={building.id}
          building={building}
          selected={selection?.kind === "building" && selection.id === building.id}
          snap={snap}
          editMode={editMode}
          locked={building.locked}
          controlsRef={controlsRef}
          onSelect={() => select({ kind: "building", id: building.id })}
          onMove={(x, z) => moveBuilding(building.id, x, z)}
        />
      ))}

      {machines.map((machine) => (
        <MachineBlock
          key={machine.id}
          machine={machine}
          modelType={asMachineType(machine.machine_type)}
          machineCode={machine.machine_id}
          selected={selection?.kind === "machine" && selection.id === machine.id}
          snap={snap}
          editMode={editMode}
          showLabels={showLabels}
          locked={machine.locked}
          controlsRef={controlsRef}
          onSelect={() => select({ kind: "machine", id: machine.id })}
          onMove={(x, z) => moveMachine(machine.id, x, z)}
        />
      ))}

      <OrbitControls
        ref={controlsRef}
        makeDefault
        enableDamping
        dampingFactor={0.08}
        minDistance={20}
        maxDistance={2400}
        maxPolarAngle={Math.PI / 2.05}
        mouseButtons={{
          LEFT: THREE.MOUSE.PAN,
          MIDDLE: THREE.MOUSE.DOLLY,
          RIGHT: THREE.MOUSE.ROTATE,
        }}
      />
    </Canvas>
  );
}
