import { Suspense } from "react";
import { Canvas } from "@react-three/fiber";
import { OrbitControls } from "@react-three/drei";
import * as THREE from "three";
import type { OrbitControls as OrbitControlsImpl } from "three-stdlib";
import { BuildingBlock } from "./BuildingBlock";
import { MachineBlock } from "./MachineBlock";
import { ModelMesh } from "./ModelMesh";
import { usePlantTwinStore } from "../store";
import { GroundV3 } from "./GroundV3";

export const V3_DEFAULT_CAM = new THREE.Vector3(0, 680, 820);

interface PlantSceneV3Props {
  controlsRef: React.MutableRefObject<OrbitControlsImpl | null>;
}

export function PlantSceneV3({ controlsRef }: PlantSceneV3Props) {
  const plantId = usePlantTwinStore((s) => s.plantId);
  const site = usePlantTwinStore((s) => s.site);
  const underlay = usePlantTwinStore((s) => s.underlay);
  const machines = usePlantTwinStore((s) => s.machines);
  const buildings = usePlantTwinStore((s) => s.buildings);
  const models = usePlantTwinStore((s) => s.models);
  const selection = usePlantTwinStore((s) => s.selection);
  const snap = usePlantTwinStore((s) => s.snapEnabled);
  const editMode = usePlantTwinStore((s) => s.editMode);
  const select = usePlantTwinStore((s) => s.select);
  const moveMachine = usePlantTwinStore((s) => s.moveMachine);
  const moveBuilding = usePlantTwinStore((s) => s.moveBuilding);
  const moveModel = usePlantTwinStore((s) => s.moveModel);

  return (
    <Canvas
      shadows
      dpr={[1, 2]}
      camera={{ position: [V3_DEFAULT_CAM.x, V3_DEFAULT_CAM.y, V3_DEFAULT_CAM.z], fov: 35, near: 1, far: 8000 }}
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
        <GroundV3 plantId={plantId} site={site} underlay={underlay} controlsRef={controlsRef} />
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
          selected={selection?.kind === "machine" && selection.id === machine.id}
          snap={snap}
          editMode={editMode}
          locked={machine.locked}
          controlsRef={controlsRef}
          onSelect={() => select({ kind: "machine", id: machine.id })}
          onMove={(x, z) => moveMachine(machine.id, x, z)}
        />
      ))}

      {models.map((model) => (
        <ModelMesh
          key={model.id}
          model={model}
          selected={selection?.kind === "model" && selection.id === model.id}
          snap={snap}
          editMode={editMode}
          locked={model.locked}
          controlsRef={controlsRef}
          onSelect={() => select({ kind: "model", id: model.id })}
          onMove={(x, z) => moveModel(model.id, x, z)}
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
