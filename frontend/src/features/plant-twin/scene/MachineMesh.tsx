import { useMemo, useRef } from "react";
import { Billboard, Text } from "@react-three/drei";
import { useFrame } from "@react-three/fiber";
import * as THREE from "three";
import type { OrbitControls as OrbitControlsImpl } from "three-stdlib";
import type { MachineType, PlantMachine } from "../types";
import { MACHINE_SPECS } from "../machineCatalog";
import { useObjectDrag } from "./useObjectDrag";

interface MachineMeshProps {
  machine: PlantMachine;
  selected: boolean;
  snap: boolean;
  editMode: boolean;
  locked: boolean;
  controlsRef: React.MutableRefObject<OrbitControlsImpl | null>;
  onSelect: () => void;
  onMove: (x: number, z: number) => void;
}

export function MachineMesh({
  machine,
  selected,
  snap,
  editMode,
  locked,
  controlsRef,
  onSelect,
  onMove,
}: MachineMeshProps) {
  const groupRef = useRef<THREE.Group>(null);
  const spec = MACHINE_SPECS[machine.type];
  const canDrag = editMode && !locked;
  const { onPointerDown } = useObjectDrag({
    position: { x: machine.x, z: machine.z },
    snap,
    snapStep: 1,
    enabled: canDrag,
    controlsRef,
    onMove,
    onStart: onSelect,
  });

  const radius = Math.hypot(spec.size.w, spec.size.d) / 2 + 0.6;

  return (
    <group
      ref={groupRef}
      position={[machine.x, 0, machine.z]}
      rotation={[0, machine.rotation, 0]}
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
      <RunningMachineShell>
        <MachineModel type={machine.type} color={spec.color} />
      </RunningMachineShell>
      <RunningBeacon position={[spec.size.w * 0.18, spec.size.h + 0.45, -spec.size.d * 0.34]} />

      {/* Selection ring. */}
      {selected ? (
        <mesh rotation={[-Math.PI / 2, 0, 0]} position={[0, 0.12, 0]}>
          <ringGeometry args={[radius, radius + 0.45, 48]} />
          <meshBasicMaterial color="#2563eb" transparent opacity={0.9} side={THREE.DoubleSide} />
        </mesh>
      ) : null}

      {/* Floating tag with the machine name. */}
      <Billboard position={[0, spec.size.h + 1.6, 0]}>
        <mesh>
          <planeGeometry args={[Math.max(4, machine.name.length * 0.85), 1.6]} />
          <meshBasicMaterial color={selected ? "#2563eb" : "#1e293b"} transparent opacity={0.92} />
        </mesh>
        <Text position={[0, 0, 0.02]} fontSize={0.9} color="#ffffff" anchorX="center" anchorY="middle">
          {machine.name}
        </Text>
      </Billboard>
      <Billboard position={[0, spec.size.h + 3.0, 0]}>
        <mesh>
          <planeGeometry args={[3.6, 0.85]} />
          <meshBasicMaterial color="#052e16" transparent opacity={0.86} />
        </mesh>
        <Text position={[0, 0, 0.02]} fontSize={0.42} color="#bbf7d0" anchorX="center" anchorY="middle">
          RUNNING
        </Text>
      </Billboard>
    </group>
  );
}

export function MachineModel({ type, color }: { type: MachineType; color: string }) {
  const accent = useMemo(() => new THREE.Color(color).getStyle(), [color]);
  const dark = useMemo(() => new THREE.Color(color).multiplyScalar(0.6).getStyle(), [color]);
  const light = useMemo(() => new THREE.Color(color).lerp(new THREE.Color("#ffffff"), 0.25).getStyle(), [color]);
  const metal = "#9aa3af";
  const steel = "#6b7280";
  const frame = "#5b6470";
  const concrete = "#cbd5e1";

  switch (type) {
    case "mixing":
      return (
        <group>
          {/* ===== Three-floor mixing tower: bulk tanks -> dosing -> mixer ===== */}
          <group position={[-8, 0, 0]}>
            {/* Footings and three clear operating floors. */}
            <mesh position={[0, 0.35, 0]} castShadow receiveShadow>
              <boxGeometry args={[10.5, 0.7, 8.4]} />
              <meshStandardMaterial color={concrete} />
            </mesh>
            {([1.3, 5.5, 9.7] as const).map((y, i) => (
              <mesh key={i} position={[0, y, 0]} castShadow receiveShadow>
                <boxGeometry args={[9.6, 0.22, 7.4]} />
                <meshStandardMaterial color={steel} metalness={0.3} roughness={0.7} />
              </mesh>
            ))}
            {([[-4.5, -3.4], [4.5, -3.4], [-4.5, 3.4], [4.5, 3.4], [0, -3.4], [0, 3.4]] as const).map(
              ([x, z], i) => (
                <mesh key={i} position={[x, 5.65, z]} castShadow>
                  <boxGeometry args={[0.32, 11.3, 0.32]} />
                  <meshStandardMaterial color={steel} />
                </mesh>
              ),
            )}
            <Railing width={9.6} depth={7.4} y={1.42} />
            <Railing width={9.6} depth={7.4} y={5.62} />
            <Railing width={9.6} depth={7.4} y={9.82} />

            {/* Top floor bulk material tanks feeding the dosing floor below. */}
            {([
              { x: -2.8, z: -1.8, color: light },
              { x: 0, z: 1.7, color: "#cbd5e1" },
              { x: 2.8, z: -1.8, color: light },
            ] as const).map((tank, i) => (
              <group key={i} position={[tank.x, 11.45, tank.z]}>
                <mesh castShadow>
                  <cylinderGeometry args={[0.9, 0.9, 2.5, 24]} />
                  <meshStandardMaterial color={tank.color} metalness={0.35} roughness={0.45} />
                </mesh>
                <mesh position={[0, -1.45, 0]} castShadow>
                  <cylinderGeometry args={[0.18, 0.75, 0.8, 20]} />
                  <meshStandardMaterial color={tank.color} metalness={0.3} roughness={0.5} />
                </mesh>
                <Pipe position={[0, -2.9, 0]} length={2.2} axis="y" radius={0.08} color="#64748b" />
              </group>
            ))}

            {/* Middle-floor small weigh tanks/loaders above the mixer throat. */}
            {([-1.6, 1.6] as const).map((x, i) => (
              <group key={i} position={[x, 7.35, 0]}>
                <mesh castShadow>
                  <cylinderGeometry args={[0.9, 0.55, 1.6, 20]} />
                  <meshStandardMaterial color={i === 0 ? dark : accent} metalness={0.35} roughness={0.5} />
                </mesh>
                <mesh position={[0, -1.05, 0]} castShadow>
                  <cylinderGeometry args={[0.16, 0.42, 0.5, 16]} />
                  <meshStandardMaterial color="#475569" metalness={0.4} roughness={0.45} />
                </mesh>
              </group>
            ))}
            <mesh position={[0, 6.45, 0]} castShadow>
              <cylinderGeometry args={[1.45, 0.8, 1.15, 22]} />
              <meshStandardMaterial color={dark} metalness={0.3} roughness={0.55} />
            </mesh>

            {/* RAM structure on the middle floor pressing material into the mixer. */}
            <FloatingWeightRam position={[0, 8.75, 0]} color={metal} accentColor={light} />
            <mesh position={[0, 8.35, 0]} castShadow>
              <boxGeometry args={[3.8, 0.35, 3.2]} />
              <meshStandardMaterial color={frame} metalness={0.3} roughness={0.55} />
            </mesh>

            {/* Raw rubber conveyor rises to the mixer throat from the right-hand platform. */}
            <group position={[5.6, 4.65, 0]} rotation={[0, 0, -0.7]}>
              <mesh castShadow receiveShadow>
                <boxGeometry args={[7.4, 0.22, 1.45]} />
                <meshStandardMaterial color={steel} />
              </mesh>
              {([-2.2, 0, 2.2] as const).map((x, i) => (
                <mesh key={i} position={[x, 0.18, 0]} castShadow>
                  <boxGeometry args={[1.35, 0.12, 1.1]} />
                  <meshStandardMaterial color="#111827" roughness={0.9} />
                </mesh>
              ))}
            </group>

            {/* Mixer body on the middle floor. */}
            <mesh position={[0, 4.55, 0]} castShadow receiveShadow>
              <boxGeometry args={[4.9, 2.7, 4.6]} />
              <meshStandardMaterial color={accent} metalness={0.25} roughness={0.55} />
            </mesh>
            <mesh position={[0, 4.55, -2.45]} castShadow>
              <cylinderGeometry args={[2.05, 2.05, 0.3, 28]} />
              <meshStandardMaterial color={dark} metalness={0.35} roughness={0.5} />
            </mesh>
            {([-1.05, 1.05] as const).map((x, i) => (
              <HelicalRotor
                key={i}
                position={[x, 4.55, 0.25]}
                radius={0.95}
                length={3.8}
                color={i === 0 ? "#f59e0b" : "#d97706"}
                speed={i === 0 ? 5.0 : -5.0}
                lobeCount={2}
              />
            ))}
            <mesh position={[0, 4.4, -3.0]} castShadow receiveShadow>
              <boxGeometry args={[3.2, 2.3, 1.5]} />
              <meshStandardMaterial color={frame} />
            </mesh>
            <Motor position={[0, 4.4, -4.45]} axis="z" length={2.0} radius={0.95} color={steel} />

            {/* Drop chute from mixer to the bottom-floor extruder feed. */}
            <mesh position={[0, 2.75, 0]} castShadow>
              <cylinderGeometry args={[0.55, 1.2, 1.9, 18]} />
              <meshStandardMaterial color="#475569" metalness={0.35} roughness={0.45} />
            </mesh>
            <mesh position={[0, 1.75, 0]} castShadow>
              <boxGeometry args={[2.4, 0.55, 2.1]} />
              <meshStandardMaterial color={steel} metalness={0.3} roughness={0.55} />
            </mesh>
          </group>

          {/* ===== Bottom extruder converting mixed batch into a thin rubber belt ===== */}
          <group position={[-1.0, 0, 0]}>
            <mesh position={[0, 0.35, 0]} castShadow receiveShadow>
              <boxGeometry args={[8.2, 0.7, 3.8]} />
              <meshStandardMaterial color={frame} />
            </mesh>

            {/* Feed throat directly under the mixer drop chute. */}
            <mesh position={[-2.8, 2.2, 0]} castShadow>
              <boxGeometry args={[1.8, 1.2, 2.0]} />
              <meshStandardMaterial color={dark} metalness={0.25} roughness={0.55} />
            </mesh>
            <mesh position={[-2.8, 3.05, 0]} castShadow>
              <boxGeometry args={[1.4, 0.9, 1.6]} />
              <meshStandardMaterial color="#475569" metalness={0.35} roughness={0.45} />
            </mesh>

            {/* Long rectangular extrusion barrel with heater zones, ending in a flat slot die. */}
            <mesh position={[0, 1.65, 0]} castShadow receiveShadow>
              <boxGeometry args={[5.8, 1.25, 1.65]} />
              <meshStandardMaterial color={metal} metalness={0.45} roughness={0.4} />
            </mesh>
            {([-1.6, -0.3, 1.0] as const).map((x, i) => (
              <mesh key={i} position={[x, 1.65, 0]} castShadow>
                <boxGeometry args={[0.42, 1.45, 1.85]} />
                <meshStandardMaterial color={i % 2 ? accent : "#475569"} metalness={0.3} roughness={0.45} />
              </mesh>
            ))}
            <mesh position={[3.15, 1.65, 0]} castShadow receiveShadow>
              <boxGeometry args={[1.0, 1.6, 2.4]} />
              <meshStandardMaterial color={dark} metalness={0.3} roughness={0.5} />
            </mesh>
            <mesh position={[3.85, 1.65, 0]} castShadow>
              <boxGeometry args={[0.35, 0.35, 1.9]} />
              <meshStandardMaterial color="#111827" roughness={0.85} />
            </mesh>

            {/* Flat rubber belt leaving the slot die, before it reaches the cooling conveyor. */}
            <mesh position={[4.75, 1.38, 0]} castShadow>
              <boxGeometry args={[1.7, 0.08, 1.55]} />
              <meshStandardMaterial color="#111827" roughness={0.92} />
            </mesh>
            <mesh position={[-4.25, 1.55, 0]} castShadow receiveShadow>
              <boxGeometry args={[1.7, 1.65, 2.2]} />
              <meshStandardMaterial color={steel} metalness={0.25} roughness={0.55} />
            </mesh>
          </group>

          {/* ===== Cooling line and batch-off sway stacker to pallet ===== */}
          <Conveyor position={[8.5, 0, 0]} length={18} width={2.5} height={1.25} />
          <mesh position={[8.2, 1.4, 0]} castShadow>
            <boxGeometry args={[17.0, 0.09, 1.65]} />
            <meshStandardMaterial color="#111827" roughness={0.92} />
          </mesh>
          {([4.0, 8.2, 12.4] as const).map((x, i) => (
            <group key={i} position={[x, 2.3, 0]}>
              <mesh castShadow>
                <boxGeometry args={[1.25, 0.55, 2.6]} />
                <meshStandardMaterial color={i === 1 ? light : accent} metalness={0.2} roughness={0.6} />
              </mesh>
              <Pipe position={[0, -0.75, -1.0]} length={1.8} axis="y" radius={0.07} color="#38bdf8" />
              <Pipe position={[0, -0.75, 1.0]} length={1.8} axis="y" radius={0.07} color="#38bdf8" />
            </group>
          ))}
          <BatchOffSwing position={[18.2, 1.25, 0]} />
          <Cabinet position={[-12.5, 1.4, 4.5]} size={[1.6, 2.4, 1.2]} color="#334155" />
        </group>
      );

    case "extruder":
      return (
        <group>
          {/* ===== Quadruplex extruder head (4 screws feeding one roller die) ===== */}
          <group position={[-13, 0, 0]}>
            {/* Common base frame under the head complex. */}
            <mesh position={[2.5, 0.8, 0]} castShadow receiveShadow>
              <boxGeometry args={[11, 1.0, 7]} />
              <meshStandardMaterial color={frame} />
            </mesh>
            {/* Common die-head block. */}
            <mesh position={[5.5, 3.2, 0]} castShadow receiveShadow>
              <boxGeometry args={[3, 3.4, 4]} />
              <meshStandardMaterial color={dark} metalness={0.3} roughness={0.5} />
            </mesh>
            {/* Roller die at the outlet. */}
            {([-1, 1] as const).map((z, i) => (
              <SpinningCylinder
                key={i}
                position={[7.2, 3.0, z]}
                rotation={[Math.PI / 2, 0, 0]}
                radius={0.9}
                length={1.6}
                color={metal}
                speed={i === 0 ? 5 : -5}
              />
            ))}

            {/* Four extruder screw units converging on the head. */}
            {([
              { y: 2.6, z: 0, len: 6.0, r: 0.95, rotY: 0 },
              { y: 5.0, z: 0, len: 5.2, r: 0.8, rotY: 0 },
              { y: 3.4, z: 2.6, len: 5.0, r: 0.85, rotY: 0.5 },
              { y: 3.4, z: -2.6, len: 5.0, r: 0.85, rotY: -0.5 },
            ] as const).map((b, i) => (
              <group key={i} position={[0, b.y, b.z]} rotation={[0, b.rotY, 0]}>
                {/* Heated barrel. */}
                <mesh position={[2.0, 0, 0]} rotation={[0, 0, Math.PI / 2]} castShadow>
                  <cylinderGeometry args={[b.r, b.r, b.len, 26]} />
                  <meshStandardMaterial color={metal} metalness={0.55} roughness={0.35} />
                </mesh>
                {/* Banded heater zones. */}
                {([0.4, 1.6, 2.8] as const).map((x, j) => (
                  <mesh key={j} position={[x, 0, 0]} rotation={[0, 0, Math.PI / 2]} castShadow>
                    <cylinderGeometry args={[b.r * 1.18, b.r * 1.18, 0.5, 26]} />
                    <meshStandardMaterial color={j % 2 ? accent : "#475569"} metalness={0.3} />
                  </mesh>
                ))}
                {/* Drive gearbox + motor at the feed end. */}
                <mesh position={[-1.2, 0, 0]} castShadow receiveShadow>
                  <boxGeometry args={[1.8, b.r * 2.2, b.r * 2.2]} />
                  <meshStandardMaterial color={frame} />
                </mesh>
                <Motor position={[-2.8, 0, 0]} axis="x" length={1.8} radius={b.r * 0.85} color={steel} />
                {/* Feed hopper. */}
                <mesh position={[-0.4, b.r + 0.9, 0]} castShadow>
                  <cylinderGeometry args={[0.8, 0.45, 1.2, 16]} />
                  <meshStandardMaterial color={dark} />
                </mesh>
              </group>
            ))}
          </group>

          {/* ===== Extruded tread strip + long cooling conveyor line ===== */}
          <Conveyor position={[6, 0, 0]} length={24} width={2.2} height={1.4} />
          <mesh position={[6, 1.55, 0]} castShadow>
            <boxGeometry args={[23, 0.14, 1.2]} />
            <meshStandardMaterial color="#111827" roughness={0.9} />
          </mesh>
          {/* Cooling spray hoods over the conveyor. */}
          {([0, 6, 12] as const).map((x, i) => (
            <mesh key={i} position={[x, 2.6, 0]} castShadow>
              <boxGeometry args={[1.2, 0.6, 2.6]} />
              <meshStandardMaterial color={accent} metalness={0.2} roughness={0.6} />
            </mesh>
          ))}
          {/* Wind-up reel at the end of the line. */}
          <Roll position={[18.5, 2.2, 0]} radius={1.6} length={2.4} color="#1f2937" />
          <Cabinet position={[-6, 2.0, 4.5]} size={[1.8, 2.2, 0.8]} color="#334155" />
        </group>
      );

    case "calendar":
      return (
        <group>
          {/* ===== Creel / let-off stand (fabric & rubber spools) ===== */}
          <group position={[-12, 0, 0]}>
            <mesh position={[0, 0.4, 0]} castShadow receiveShadow>
              <boxGeometry args={[3.5, 0.8, 7]} />
              <meshStandardMaterial color={concrete} />
            </mesh>
            {([1.4, 3.0, 4.6] as const).map((y, i) => (
              <SpinningCylinder
                key={i}
                position={[0, y, 0]}
                rotation={[Math.PI / 2, 0, 0]}
                radius={0.9}
                length={6}
                color={i === 1 ? accent : "#1f2937"}
                speed={1.4 + i * 0.45}
                roughness={0.85}
              />
            ))}
            {([-3, 3] as const).map((z, i) => (
              <mesh key={i} position={[0, 3, z]} castShadow>
                <boxGeometry args={[0.4, 6, 0.4]} />
                <meshStandardMaterial color={steel} />
              </mesh>
            ))}
          </group>

          {/* ===== Calender stand (open frame, no cage \u2014 4 large rolls inline) ===== */}
          <group position={[-3.5, 0, 0]}>
            {/* Bed. */}
            <mesh position={[0, 0.5, 0]} castShadow receiveShadow>
              <boxGeometry args={[8, 1.0, 8]} />
              <meshStandardMaterial color={frame} />
            </mesh>
            {/* Open side frames (slim uprights, not an enclosing cage). */}
            {([-3.6, 3.6] as const).map((z, i) => (
              <mesh key={i} position={[0, 4.0, z]} castShadow receiveShadow>
                <boxGeometry args={[5.2, 7.0, 0.9]} />
                <meshStandardMaterial color={accent} metalness={0.25} roughness={0.55} />
              </mesh>
            ))}
            {/* Four large-diameter calender rolls, vertically stacked. */}
            <Roll position={[0, 2.2, 0]} radius={1.15} length={7.6} />
            <Roll position={[0, 4.0, 0]} radius={1.15} length={7.6} />
            <Roll position={[0, 5.8, 0]} radius={1.15} length={7.6} />
            <Roll position={[0.2, 7.4, 0]} radius={0.9} length={7.6} />
            {/* Roll-gap adjustment cylinders on top of the frames. */}
            {([-3.6, 3.6] as const).map((z, i) => (
              <mesh key={i} position={[0, 8.0, z]} castShadow>
                <cylinderGeometry args={[0.5, 0.5, 1.6, 16]} />
                <meshStandardMaterial color={metal} metalness={0.7} roughness={0.25} />
              </mesh>
            ))}
            {/* Big drive motor + reduction gearbox on the side. */}
            <mesh position={[0, 3.4, -4.6]} castShadow receiveShadow>
              <boxGeometry args={[3.4, 3, 1.6]} />
              <meshStandardMaterial color={frame} />
            </mesh>
            <Motor position={[0, 3.4, -6.0]} axis="z" length={2.0} radius={1.0} color={steel} />
            <Stairs position={[3.6, 0, 4.6]} steps={9} />
          </group>

          {/* ===== Take-off cooling-drum line + wind-up roll ===== */}
          <Conveyor position={[7, 0, 0]} length={18} width={2.6} height={1.4} />
          {/* Calendered rubber/fabric sheet on the belt. */}
          <mesh position={[7, 1.55, 0]} castShadow>
            <boxGeometry args={[17, 0.08, 2]} />
            <meshStandardMaterial color="#1f2937" roughness={0.9} />
          </mesh>
          {/* Cooling drums above the line. */}
            {([2, 6, 10] as const).map((x, i) => (
              <SpinningCylinder
                key={i}
                position={[x, 3.0, 0]}
                rotation={[Math.PI / 2, 0, 0]}
                radius={1.1}
                length={2.6}
                color={metal}
                speed={3 + i * 0.4}
              />
          ))}
          {/* Wind-up roll of finished sheet. */}
          <Roll position={[15, 2.2, 0]} radius={1.7} length={2.6} color="#111827" />
          <Cabinet position={[-8, 2.0, 5]} size={[1.6, 2.2, 0.8]} color="#334155" />
        </group>
      );

    case "assembly":
      return (
        <group scale={[0.95, 0.95, 0.95]}>
          {/* ===== Machine bed + operator walkway ===== */}
          <mesh position={[0, 0.35, 0]} castShadow receiveShadow>
            <boxGeometry args={[8.4, 0.7, 4.4]} />
            <meshStandardMaterial color={frame} />
          </mesh>
          <mesh position={[0.4, 0.16, 2.7]} castShadow receiveShadow>
            <boxGeometry args={[6.5, 0.32, 1.5]} />
            <meshStandardMaterial color={steel} metalness={0.3} roughness={0.7} />
          </mesh>

          {/* ===== Headstock: drive housing that spins the drum ===== */}
          <mesh position={[-3.0, 2.5, 0]} castShadow receiveShadow>
            <boxGeometry args={[2.2, 3.6, 3.2]} />
            <meshStandardMaterial color={accent} metalness={0.25} roughness={0.55} />
          </mesh>
          {/* Drive motor mounted on the headstock, shaft aligned with the spindle. */}
          <Motor position={[-4.35, 2.5, 0]} axis="x" length={1.4} radius={0.7} color={steel} />

          {/* ===== Spindle running from headstock to tailstock ===== */}
          <mesh position={[0.2, 2.5, 0]} rotation={[Math.PI / 2, 0, 0]} castShadow>
            <cylinderGeometry args={[0.22, 0.22, 6.0, 16]} />
            <meshStandardMaterial color={steel} metalness={0.6} roughness={0.35} />
          </mesh>

          {/* ===== Tire building drum (成型鼓) — spins about the spindle axis ===== */}
          {/* Main drum shell. */}
          <SpinningCylinder
            position={[0.1, 2.5, 0]}
            rotation={[Math.PI / 2, 0, 0]}
            radius={1.55}
            length={2.6}
            color={metal}
            speed={1.8}
            roughness={0.45}
          />
          {/* Segmented drum face (deck plates) for a mechanical look. */}
          {Array.from({ length: 12 }).map((_, i) => {
            const a = (i / 12) * Math.PI * 2;
            return (
              <mesh
                key={i}
                position={[0.1, 2.5 + Math.sin(a) * 1.42, Math.cos(a) * 1.42]}
                rotation={[Math.PI / 2, 0, a]}
                castShadow
              >
                <boxGeometry args={[2.5, 0.12, 0.62]} />
                <meshStandardMaterial color={dark} metalness={0.4} roughness={0.5} />
              </mesh>
            );
          })}
          {/* Shoulder / bead-lock rings flanking the drum centre. */}
          {([-0.95, 0.95] as const).map((z, i) => (
            <mesh key={i} position={[0.1, 2.5, z]} rotation={[Math.PI / 2, 0, 0]} castShadow>
              <cylinderGeometry args={[1.68, 1.68, 0.32, 36]} />
              <meshStandardMaterial color={accent} metalness={0.4} roughness={0.45} />
            </mesh>
          ))}

          {/* ===== Bead-setter rings staged on the drum axis ===== */}
          {([-1.7, 1.7] as const).map((z, i) => (
            <mesh key={i} position={[0.1, 2.5, z]} rotation={[Math.PI / 2, 0, 0]} castShadow>
              <torusGeometry args={[1.7, 0.14, 12, 32]} />
              <meshStandardMaterial color="#1f2937" metalness={0.5} roughness={0.4} />
            </mesh>
          ))}

          {/* ===== Tailstock support ===== */}
          <mesh position={[3.1, 2.4, 0]} castShadow receiveShadow>
            <boxGeometry args={[1.2, 3.2, 2.6]} />
            <meshStandardMaterial color={light} />
          </mesh>

          {/* ===== Servicer / feeding system (供料系统) ===== */}
          {/* Two servicer towers behind the machine, each with stacked let-off
              rolls of ply, breaker and tread components feeding the drum. */}
          {([-2.6, 2.0] as const).map((sx, s) => (
            <group key={s} position={[sx, 0, -3.1]}>
              {/* Tower frame. */}
              <mesh position={[0, 2.6, 0]} castShadow receiveShadow>
                <boxGeometry args={[3.0, 5.0, 0.45]} />
                <meshStandardMaterial color={steel} metalness={0.3} roughness={0.7} />
              </mesh>
              {/* Side rails. */}
              {([-1.4, 1.4] as const).map((rx, r) => (
                <mesh key={r} position={[rx, 2.6, 0.3]} castShadow>
                  <boxGeometry args={[0.22, 5.0, 0.6]} />
                  <meshStandardMaterial color={frame} />
                </mesh>
              ))}
              {/* Stacked supply rolls (raw material let-off). */}
              {([1.4, 2.6, 3.8] as const).map((y, r) => (
                <SpinningCylinder
                  key={r}
                  position={[0, y, 0.55]}
                  rotation={[0, 0, Math.PI / 2]}
                  radius={0.55 - r * 0.06}
                  length={2.6}
                  color="#1f2937"
                  speed={1.3 + r * 0.3}
                  roughness={0.6}
                />
              ))}
            </group>
          ))}

          {/* Feed conveyor table angling material from the servicers to the drum. */}
          <mesh position={[0.1, 1.95, -1.7]} rotation={[0.42, 0, 0]} castShadow receiveShadow>
            <boxGeometry args={[5.2, 0.16, 2.4]} />
            <meshStandardMaterial color={steel} metalness={0.35} roughness={0.55} />
          </mesh>
          {/* Idler rollers along the feed table. */}
          {([-2.4, -0.8, 0.8, 2.4] as const).map((tx, i) => (
            <SpinningCylinder
              key={i}
              position={[tx, 2.05, -1.7]}
              rotation={[0, 0, Math.PI / 2]}
              radius={0.14}
              length={2.3}
              color={metal}
              speed={3.2}
            />
          ))}

          {/* ===== Stitcher arm + roller pressing onto the drum ===== */}
          <mesh position={[0.1, 3.95, 1.5]} rotation={[0.5, 0, 0]} castShadow>
            <boxGeometry args={[0.36, 0.36, 2.1]} />
            <meshStandardMaterial color={steel} />
          </mesh>
          <SpinningCylinder
            position={[0.1, 3.1, 2.2]}
            rotation={[0, 0, Math.PI / 2]}
            radius={0.3}
            length={0.6}
            color={dark}
            speed={2.0}
          />

          {/* ===== Operator HMI console ===== */}
          <Cabinet position={[3.5, 1.9, 2.0]} size={[1.2, 2, 0.7]} color="#334155" />
          <mesh position={[3.5, 2.6, 1.55]} rotation={[0.35, 0, 0]} castShadow>
            <boxGeometry args={[0.9, 0.6, 0.08]} />
            <meshStandardMaterial color="#0ea5e9" emissive="#0ea5e9" emissiveIntensity={0.3} />
          </mesh>
        </group>
      );

    case "curing":
      return (
        <group scale={[0.95, 0.95, 0.95]}>
          {/* Heavy press base. */}
          <mesh position={[0, 0.7, 0]} castShadow receiveShadow>
            <boxGeometry args={[6.5, 1.4, 6]} />
            <meshStandardMaterial color={frame} />
          </mesh>

          {/* Rear structural columns + top crosshead platen. */}
          {([-2.3, 2.3] as const).map((z, i) => (
            <mesh key={i} position={[-2.3, 4.4, z]} castShadow receiveShadow>
              <boxGeometry args={[1.3, 7.6, 1.3]} />
              <meshStandardMaterial color={accent} metalness={0.25} roughness={0.55} />
            </mesh>
          ))}
          <mesh position={[-0.1, 8.0, 0]} castShadow receiveShadow>
            <boxGeometry args={[6, 1.1, 5.4]} />
            <meshStandardMaterial color={accent} metalness={0.25} roughness={0.55} />
          </mesh>

          {/* Twin curing cavities — this press vulcanizes two tires at once. */}
          {([-1.7, 1.7] as const).map((z, i) => (
            <group key={i} position={[0.7, 0, z]}>
              {/* Lower mold bowl / steam chamber. */}
              <mesh position={[0, 2.1, 0]} castShadow>
                <cylinderGeometry args={[1.55, 1.65, 1.8, 36]} />
                <meshStandardMaterial color={steel} metalness={0.5} roughness={0.35} />
              </mesh>
              {/* Parting line between the mold halves. */}
              <mesh position={[0, 3.05, 0]} castShadow>
                <cylinderGeometry args={[1.6, 1.6, 0.16, 36]} />
                <meshStandardMaterial color="#111827" />
              </mesh>
              {/* Upper steam dome (press head). */}
              <mesh position={[0, 3.9, 0]} castShadow>
                <cylinderGeometry args={[1.5, 1.55, 1.4, 36]} />
                <meshStandardMaterial color={dark} metalness={0.35} roughness={0.45} />
              </mesh>
              <mesh position={[0, 4.7, 0]} castShadow>
                <sphereGeometry args={[1.5, 32, 16, 0, Math.PI * 2, 0, Math.PI / 2]} />
                <meshStandardMaterial color={dark} metalness={0.4} roughness={0.4} />
              </mesh>
              <SteamPuff position={[0.45, 5.2, 0.7]} delay={i * 0.8} />
              {/* Center mechanism post + bladder head. */}
              <mesh position={[0, 5.9, 0]} castShadow>
                <cylinderGeometry args={[0.32, 0.32, 2.4, 16]} />
                <meshStandardMaterial color={metal} metalness={0.7} roughness={0.25} />
              </mesh>
              <mesh position={[0, 7.0, 0]} castShadow>
                <cylinderGeometry args={[0.55, 0.55, 0.5, 16]} />
                <meshStandardMaterial color={metal} metalness={0.6} />
              </mesh>
            </group>
          ))}

          {/* Signature curved clamshell link arms at the rear (Bag-O-Matic). */}
          {([-2.3, 2.3] as const).map((z, i) => (
            <mesh key={i} position={[-0.3, 4.4, z]} castShadow>
              <torusGeometry args={[3, 0.35, 16, 36, Math.PI]} />
              <meshStandardMaterial color={steel} metalness={0.5} roughness={0.4} />
            </mesh>
          ))}

          {/* Front green-tire loader beam + holder rings. */}
          <mesh position={[3.4, 3.2, 0]} castShadow>
            <boxGeometry args={[0.4, 0.4, 4]} />
            <meshStandardMaterial color={steel} />
          </mesh>
          {([-1.7, 1.7] as const).map((z, i) => (
            <mesh key={i} position={[3.9, 3.2, z]} rotation={[Math.PI / 2, 0, 0]} castShadow>
              <torusGeometry args={[0.7, 0.12, 10, 24]} />
              <meshStandardMaterial color={accent} metalness={0.4} />
            </mesh>
          ))}

          {/* Steam / hydraulic piping + control cabinet. */}
          <Pipe position={[0.7, 1.7, 3.0]} length={5} axis="x" radius={0.16} color="#64748b" />
          <Pipe position={[0.7, 1.1, 3.0]} length={5} axis="x" radius={0.12} color="#94a3b8" />
          <Cabinet position={[-3.6, 2.0, 0]} size={[1.2, 2.6, 1.6]} color="#334155" />
        </group>
      );

    default:
      return null;
  }
}

function RunningMachineShell({ children }: { children: React.ReactNode }) {
  return <group>{children}</group>;
}

function RunningBeacon({ position }: { position: [number, number, number] }) {
  const lightRef = useRef<THREE.PointLight>(null);
  const materialRef = useRef<THREE.MeshStandardMaterial>(null);

  useFrame(({ clock }) => {
    const pulse = 0.45 + Math.abs(Math.sin(clock.elapsedTime * 4.2)) * 1.15;
    if (lightRef.current) lightRef.current.intensity = pulse;
    if (materialRef.current) materialRef.current.emissiveIntensity = pulse * 0.9;
  });

  return (
    <group position={position}>
      <mesh position={[0, -0.18, 0]} castShadow>
        <cylinderGeometry args={[0.28, 0.32, 0.35, 18]} />
        <meshStandardMaterial color="#475569" metalness={0.45} roughness={0.45} />
      </mesh>
      <mesh>
        <sphereGeometry args={[0.34, 20, 12]} />
        <meshStandardMaterial
          ref={materialRef}
          color="#f97316"
          emissive="#f97316"
          emissiveIntensity={1.1}
          transparent
          opacity={0.92}
        />
      </mesh>
      <pointLight ref={lightRef} color="#fb923c" intensity={1.1} distance={12} />
    </group>
  );
}

function SpinningCylinder({
  position,
  rotation,
  radius,
  length,
  color = "#9aa3af",
  speed = 2,
  roughness = 0.3,
}: {
  position: [number, number, number];
  rotation: [number, number, number];
  radius: number;
  length: number;
  color?: string;
  speed?: number;
  roughness?: number;
}) {
  const ref = useRef<THREE.Mesh>(null);

  useFrame((_, delta) => {
    if (!ref.current) return;
    ref.current.rotation.y += delta * speed;
  });

  // Orientation lives on the outer group; the inner mesh only spins about its
  // own length axis (local Y). Combining both on one Euler made cylinders that
  // were re-oriented (e.g. along X) precess/tumble instead of spinning cleanly.
  return (
    <group position={position} rotation={rotation}>
      <mesh ref={ref} castShadow>
        <cylinderGeometry args={[radius, radius, length, 32]} />
        <meshStandardMaterial color={color} metalness={0.65} roughness={roughness} />
      </mesh>
    </group>
  );
}

function SteamPuff({
  position,
  delay = 0,
}: {
  position: [number, number, number];
  delay?: number;
}) {
  const ref = useRef<THREE.Group>(null);
  const materialRef = useRef<THREE.MeshStandardMaterial>(null);

  useFrame(({ clock }) => {
    const cycle = ((clock.elapsedTime + delay) % 2.4) / 2.4;
    if (!ref.current || !materialRef.current) return;
    ref.current.position.set(position[0], position[1] + cycle * 1.8, position[2]);
    const scale = 0.45 + cycle * 1.25;
    ref.current.scale.setScalar(scale);
    materialRef.current.opacity = Math.max(0, 0.34 * (1 - cycle));
  });

  return (
    <group ref={ref} position={position}>
      <mesh>
        <sphereGeometry args={[0.38, 16, 10]} />
        <meshStandardMaterial
          ref={materialRef}
          color="#e2e8f0"
          transparent
          opacity={0.25}
          depthWrite={false}
          roughness={1}
        />
      </mesh>
    </group>
  );
}

function Motor({
  position,
  axis = "y",
  length = 2,
  radius = 0.7,
  color = "#6b7280",
}: {
  position: [number, number, number];
  axis?: "x" | "y" | "z";
  length?: number;
  radius?: number;
  color?: string;
}) {
  const rotation: [number, number, number] =
    axis === "x" ? [0, 0, Math.PI / 2] : axis === "z" ? [Math.PI / 2, 0, 0] : [0, 0, 0];
  const shaftRef = useRef<THREE.Mesh>(null);

  useFrame((_, delta) => {
    if (!shaftRef.current) return;
    shaftRef.current.rotation.y += delta * 8;
  });

  return (
    <group position={position} rotation={rotation}>
      <mesh castShadow>
        <cylinderGeometry args={[radius, radius, length, 22]} />
        <meshStandardMaterial color={color} metalness={0.45} roughness={0.5} />
      </mesh>
      {/* Cooling fin band. */}
      <mesh>
        <cylinderGeometry args={[radius * 1.06, radius * 1.06, length * 0.55, 22]} />
        <meshStandardMaterial color="#3b4250" metalness={0.4} />
      </mesh>
      {/* Output shaft. */}
      <mesh ref={shaftRef} position={[0, length / 2 + 0.25, 0]} castShadow>
        <cylinderGeometry args={[radius * 0.22, radius * 0.22, 0.5, 12]} />
        <meshStandardMaterial color="#cbd5e1" metalness={0.8} roughness={0.2} />
      </mesh>
      <mesh ref={shaftRef} position={[0, length / 2 + 0.54, 0]} castShadow>
        <boxGeometry args={[radius * 0.95, radius * 0.08, radius * 0.08]} />
        <meshStandardMaterial color="#e5e7eb" metalness={0.75} roughness={0.25} />
      </mesh>
    </group>
  );
}

function Cabinet({
  position,
  size,
  color = "#334155",
}: {
  position: [number, number, number];
  size: [number, number, number];
  color?: string;
}) {
  const [w, h, d] = size;
  const indicatorRef = useRef<THREE.MeshStandardMaterial>(null);

  useFrame(({ clock }) => {
    if (!indicatorRef.current) return;
    indicatorRef.current.emissiveIntensity = 0.45 + Math.abs(Math.sin(clock.elapsedTime * 3.6)) * 0.9;
  });

  return (
    <group position={position}>
      <mesh castShadow receiveShadow>
        <boxGeometry args={[w, h, d]} />
        <meshStandardMaterial color={color} metalness={0.2} roughness={0.7} />
      </mesh>
      {/* Door panel. */}
      <mesh position={[0, 0, d / 2 + 0.01]}>
        <boxGeometry args={[w * 0.84, h * 0.82, 0.05]} />
        <meshStandardMaterial color="#1f2937" />
      </mesh>
      {/* Indicator strip. */}
      <mesh position={[w * 0.28, h * 0.3, d / 2 + 0.04]}>
        <boxGeometry args={[w * 0.12, h * 0.12, 0.03]} />
        <meshStandardMaterial ref={indicatorRef} color="#22c55e" emissive="#16a34a" emissiveIntensity={0.5} />
      </mesh>
    </group>
  );
}

function Pipe({
  position,
  length,
  axis = "y",
  radius = 0.12,
  color = "#94a3b8",
}: {
  position: [number, number, number];
  length: number;
  axis?: "x" | "y" | "z";
  radius?: number;
  color?: string;
}) {
  const rotation: [number, number, number] =
    axis === "x" ? [0, 0, Math.PI / 2] : axis === "z" ? [Math.PI / 2, 0, 0] : [0, 0, 0];
  return (
    <mesh position={position} rotation={rotation} castShadow>
      <cylinderGeometry args={[radius, radius, length, 14]} />
      <meshStandardMaterial color={color} metalness={0.5} roughness={0.4} />
    </mesh>
  );
}

function Roll({
  position,
  radius,
  length,
  color = "#9aa3af",
}: {
  position: [number, number, number];
  radius: number;
  length: number;
  color?: string;
}) {
  const ref = useRef<THREE.Group>(null);

  useFrame((_, delta) => {
    if (!ref.current) return;
    ref.current.rotation.y += delta * 2.4;
  });

  return (
    <group ref={ref} position={position} rotation={[Math.PI / 2, 0, 0]}>
      <mesh castShadow>
        <cylinderGeometry args={[radius, radius, length, 30]} />
        <meshStandardMaterial color={color} metalness={0.65} roughness={0.3} />
      </mesh>
      {([1, -1] as const).map((s, i) => (
        <mesh key={i} position={[0, s * (length / 2 + 0.3), 0]} castShadow>
          <cylinderGeometry args={[radius * 0.35, radius * 0.35, 0.6, 16]} />
          <meshStandardMaterial color="#6b7280" metalness={0.6} roughness={0.35} />
        </mesh>
      ))}
    </group>
  );
}

// Long belt conveyor running along X, centred on the group origin.
function Conveyor({
  position = [0, 0, 0],
  length,
  width = 1.8,
  height = 1.2,
  color = "#52525b",
  beltColor = "#27272a",
}: {
  position?: [number, number, number];
  length: number;
  width?: number;
  height?: number;
  color?: string;
  beltColor?: string;
}) {
  const legCount = Math.max(2, Math.round(length / 3));
  const markerCount = Math.max(4, Math.round(length / 4));
  const markerRefs = useRef<THREE.Mesh[]>([]);

  useFrame(({ clock }) => {
    markerRefs.current.forEach((marker, i) => {
      const offset = ((clock.elapsedTime * 0.16 + i / markerCount) % 1) * length;
      marker.position.x = -length / 2 + offset;
    });
  });

  return (
    <group position={position}>
      {/* Side beams. */}
      {([1, -1] as const).map((s, i) => (
        <mesh key={i} position={[0, height, s * (width / 2)]} castShadow>
          <boxGeometry args={[length, 0.25, 0.12]} />
          <meshStandardMaterial color={color} metalness={0.3} roughness={0.6} />
        </mesh>
      ))}
      {/* Belt surface. */}
      <mesh position={[0, height + 0.02, 0]} castShadow receiveShadow>
        <boxGeometry args={[length, 0.08, width - 0.2]} />
        <meshStandardMaterial color={beltColor} roughness={0.9} />
      </mesh>
      {Array.from({ length: markerCount }).map((_, i) => (
        <mesh
          key={i}
          ref={(node) => {
            if (node) markerRefs.current[i] = node;
          }}
          position={[-length / 2 + (i * length) / markerCount, height + 0.08, 0]}
          castShadow
        >
          <boxGeometry args={[1.25, 0.035, width - 0.42]} />
          <meshStandardMaterial color="#64748b" emissive="#1e293b" emissiveIntensity={0.18} roughness={0.75} />
        </mesh>
      ))}
      {/* Support legs. */}
      {Array.from({ length: legCount + 1 }).map((_, i) => {
        const x = -length / 2 + (i * length) / legCount;
        return (
          <group key={i}>
            {([1, -1] as const).map((s, j) => (
              <mesh key={j} position={[x, height / 2, s * (width / 2 - 0.1)]} castShadow>
                <boxGeometry args={[0.14, height, 0.14]} />
                <meshStandardMaterial color={color} />
              </mesh>
            ))}
          </group>
        );
      })}
      {/* End rollers. */}
      {([1, -1] as const).map((s, i) => (
        <SpinningCylinder
          key={i}
          position={[s * (length / 2), height + 0.02, 0]}
          rotation={[Math.PI / 2, 0, 0]}
          radius={0.22}
          length={width - 0.1}
          color="#9aa3af"
          speed={s * 5}
        />
      ))}
    </group>
  );
}

// ── HelicalRotor — mixer rolling mechanism (密炼机主体滚动机构) ──
// Two counter-rotating rotors with large helical blades that knead the rubber.
function HelicalRotor({
  position,
  radius = 0.8,
  length = 3.5,
  color = "#6b7280",
  speed = 2.5,
  lobeCount = 2,
}: {
  position: [number, number, number];
  radius?: number;
  length?: number;
  color?: string;
  speed?: number;
  lobeCount?: number;
}) {
  const groupRef = useRef<THREE.Group>(null);
  const bladeCount = 10; // fewer, larger blades for visibility
  const totalTwist = Math.PI * 2 * 1.5; // 1.5 full helical twists

  useFrame((_, delta) => {
    if (!groupRef.current) return;
    groupRef.current.rotation.y += delta * speed;
  });

  return (
    <group position={position} rotation={[Math.PI / 2, 0, 0]}>
      {/* Central shaft — thick & polished. */}
      <mesh castShadow>
        <cylinderGeometry args={[radius * 0.28, radius * 0.28, length, 22]} />
        <meshStandardMaterial color="#e5e7eb" metalness={0.85} roughness={0.15} />
      </mesh>
      {/* Large helical blades. */}
      {Array.from({ length: lobeCount }).map((_, lobeIdx) => {
        const baseAngle = (lobeIdx * Math.PI * 2) / lobeCount;
        return Array.from({ length: bladeCount }).map((_, i) => {
          const t = i / (bladeCount - 1);
          const y = (t - 0.5) * length;
          const theta = baseAngle + t * totalTwist;
          return (
            <group key={`${lobeIdx}-${i}`} rotation={[0, theta, 0]}>
              {/* Larger blade block extending radially from the shaft. */}
              <mesh position={[radius * 0.58, y, 0]} castShadow>
                <boxGeometry args={[radius * 0.72, (length / bladeCount) * 1.4, radius * 0.2]} />
                <meshStandardMaterial color={color} metalness={0.45} roughness={0.4} emissive={color} emissiveIntensity={0.12} />
              </mesh>
            </group>
          );
        });
      })}
    </group>
  );
}

// ── FloatingWeightRam — upper ram pressing action (上顶栓下压机构) ──
// Hydraulic cylinder mounted above the mixing chamber. The piston rod drives
// the floating weight (上顶栓) down into the chamber to press the batch.
function FloatingWeightRam({
  position,
  color = "#9aa3af",
  accentColor = "#cbd5e1",
}: {
  position: [number, number, number];
  color?: string;
  accentColor?: string;
}) {
  const movingRef = useRef<THREE.Group>(null);
  const strokeLength = 2.0; // travels within the chamber

  useFrame(({ clock }) => {
    if (!movingRef.current) return;
    const t = clock.elapsedTime;
    const cycle = (t % 4.5) / 4.5;
    let offset: number;
    if (cycle < 0.3) {
      offset = Math.sin((cycle / 0.3) * (Math.PI / 2));
    } else if (cycle < 0.44) {
      offset = 1;
    } else if (cycle < 0.74) {
      offset = 1 - Math.sin(((cycle - 0.44) / 0.3) * (Math.PI / 2));
    } else {
      offset = 0;
    }
    movingRef.current.position.y = -offset * strokeLength;
  });

  return (
    <group position={position}>
      {/* Hydraulic cylinder housing (fixed). */}
      <mesh castShadow>
        <cylinderGeometry args={[0.6, 0.6, 2.0, 20]} />
        <meshStandardMaterial color={color} metalness={0.75} roughness={0.2} />
      </mesh>
      {/* Top mounting flange. */}
      <mesh position={[0, 1.08, 0]} castShadow>
        <cylinderGeometry args={[0.7, 0.6, 0.2, 20]} />
        <meshStandardMaterial color="#4b5563" metalness={0.5} />
      </mesh>
      {/* Bottom gland. */}
      <mesh position={[0, -1.0, 0]} castShadow>
        <cylinderGeometry args={[0.45, 0.6, 0.22, 16]} />
        <meshStandardMaterial color="#4b5563" metalness={0.5} />
      </mesh>
      {/* Moving assembly: piston rod + floating weight. */}
      <group ref={movingRef}>
        {/* Piston rod. */}
        <mesh position={[0, -0.85, 0]} castShadow>
          <cylinderGeometry args={[0.22, 0.22, 2.4, 16]} />
          <meshStandardMaterial color="#f1f5f9" metalness={0.95} roughness={0.1} />
        </mesh>
        {/* Floating weight / plunger (上顶栓) — presses into the batch. */}
        <mesh position={[0, -0.85 - 1.2 - 0.7, 0]} castShadow>
          <boxGeometry args={[2.2, 1.4, 2.2]} />
          <meshStandardMaterial
            color={accentColor}
            metalness={0.4}
            roughness={0.3}
            emissive={accentColor}
            emissiveIntensity={0.2}
          />
        </mesh>
      </group>
    </group>
  );
}

// ── BatchOffSwing — conveyor tail rubber-sheet stacking (传送带尾部摆片机构) ──
// Tall forward/back carriage at the end of the cooling conveyor.
// The chute travels over the pallet without touching the finished stack.
function BatchOffSwing({ position }: { position: [number, number, number] }) {
  const swingRef = useRef<THREE.Group>(null);
  const layerRefs = useRef<THREE.Mesh[]>([]);
  const stackLayers = 5;
  const sheetWidth = 2.2;
  const sheetDepth = 0.9;

  useFrame(({ clock }) => {
    if (swingRef.current) {
      swingRef.current.position.x = 1.2 + Math.sin(clock.elapsedTime * 1.25) * 0.55;
    }
    const fillSteps = [0, 2, 3, 5, 0] as const;
    const visibleLayers = fillSteps[Math.floor((clock.elapsedTime % 5) / 1)];
    layerRefs.current.forEach((layer, i) => {
      layer.visible = i < visibleLayers;
    });
  });

  return (
    <group position={position}>
      {/* Pallet / wooden base on the ground. */}
      <mesh position={[1.2, 0.1, 0]} receiveShadow>
        <boxGeometry args={[2.6, 0.25, 1.8]} />
        <meshStandardMaterial color="#78350f" roughness={0.85} />
      </mesh>
      {([0.2, 1.2, 2.2] as const).map((x, i) => (
        <mesh key={i} position={[x, 0.28, 0]} receiveShadow>
          <boxGeometry args={[0.1, 0.12, 1.8]} />
          <meshStandardMaterial color={i === 0 ? "#92400e" : "#a16207"} roughness={0.85} />
        </mesh>
      ))}

      {/* Fixed stand: tall portal frame holding the put-away carriage above the finished material. */}
      {([-0.2, 2.6] as const).map((x, i) => (
        <group key={i}>
          <mesh position={[x, 2.25, -1.15]} castShadow>
            <boxGeometry args={[0.24, 4.5, 0.24]} />
            <meshStandardMaterial color="#6b7280" metalness={0.45} roughness={0.45} />
          </mesh>
          <mesh position={[x, 2.25, 1.15]} castShadow>
            <boxGeometry args={[0.24, 4.5, 0.24]} />
            <meshStandardMaterial color="#6b7280" metalness={0.45} roughness={0.45} />
          </mesh>
        </group>
      ))}
      <mesh position={[1.2, 4.48, -1.15]} castShadow>
        <boxGeometry args={[3.0, 0.2, 0.2]} />
        <meshStandardMaterial color="#9aa3af" metalness={0.55} roughness={0.35} />
      </mesh>
      <mesh position={[1.2, 4.48, 1.15]} castShadow>
        <boxGeometry args={[3.0, 0.2, 0.2]} />
        <meshStandardMaterial color="#9aa3af" metalness={0.55} roughness={0.35} />
      </mesh>
      <mesh position={[1.2, 4.48, 0]} castShadow>
        <boxGeometry args={[3.0, 0.18, 0.18]} />
        <meshStandardMaterial color="#9aa3af" metalness={0.55} roughness={0.35} />
      </mesh>

      {/* Moving assembly: travels forward/back along X above the pallet. */}
      <group ref={swingRef} position={[1.2, 0, 0]}>
        <mesh position={[0, 4.35, 0]} castShadow>
          <boxGeometry args={[0.9, 0.38, 1.7]} />
          <meshStandardMaterial
            color="#f97316"
            metalness={0.3}
            roughness={0.35}
            emissive="#f97316"
            emissiveIntensity={0.5}
          />
        </mesh>
        <mesh position={[0, 3.82, 0]} castShadow>
          <boxGeometry args={[0.18, 1.05, 0.18]} />
          <meshStandardMaterial color="#6b7280" metalness={0.45} roughness={0.4} />
        </mesh>
        <mesh position={[0.0, 3.15, 0]} rotation={[0, 0, -0.18]} castShadow>
          <boxGeometry args={[0.8, 1.15, 1.25]} />
          <meshStandardMaterial color="#cbd5e1" metalness={0.5} roughness={0.4} />
        </mesh>
        {/* Chute side walls. */}
        {([-0.62, 0.62] as const).map((z, i) => (
          <mesh key={i} position={[0.0, 3.15, z]} rotation={[0, 0, -0.18]}>
            <boxGeometry args={[0.8, 1.15, 0.12]} />
            <meshStandardMaterial color="#6b7280" metalness={0.35} />
          </mesh>
        ))}
        {/* Beacon light on the swing arm tip. */}
        <mesh position={[0.35, 4.72, 0]}>
          <sphereGeometry args={[0.2, 12, 8]} />
          <meshStandardMaterial color="#ef4444" emissive="#ef4444" emissiveIntensity={0.8} />
        </mesh>
      </group>

      {/* Animated pallet fill: 0 -> 2 -> 3 -> 5 layers, then resets to empty. */}
      {Array.from({ length: stackLayers }).map((_, i) => {
        const zOffset = (i % 2 === 0 ? 1 : -1) * 0.28;
        return (
          <mesh
            key={i}
            ref={(node) => {
              if (node) layerRefs.current[i] = node;
            }}
            position={[1.2, 0.38 + i * 0.11, zOffset]}
            castShadow
            receiveShadow
          >
            <boxGeometry args={[sheetWidth, 0.09, sheetDepth]} />
            <meshStandardMaterial
              color={i % 4 < 2 ? "#1f2937" : "#374151"}
              roughness={0.9}
            />
          </mesh>
        );
      })}
    </group>
  );
}

function Railing({
  width,
  depth,
  y,
  color = "#facc15",
}: {
  width: number;
  depth: number;
  y: number;
  color?: string;
}) {
  const post = 0.07;
  const h = 1.0;
  const hw = width / 2;
  const hd = depth / 2;
  const corners: [number, number][] = [
    [hw, hd],
    [hw, -hd],
    [-hw, hd],
    [-hw, -hd],
  ];
  return (
    <group position={[0, y, 0]}>
      <mesh position={[0, h, hd]}>
        <boxGeometry args={[width, post, post]} />
        <meshStandardMaterial color={color} />
      </mesh>
      <mesh position={[0, h, -hd]}>
        <boxGeometry args={[width, post, post]} />
        <meshStandardMaterial color={color} />
      </mesh>
      <mesh position={[hw, h, 0]}>
        <boxGeometry args={[post, post, depth]} />
        <meshStandardMaterial color={color} />
      </mesh>
      <mesh position={[-hw, h, 0]}>
        <boxGeometry args={[post, post, depth]} />
        <meshStandardMaterial color={color} />
      </mesh>
      {corners.map(([x, z], i) => (
        <mesh key={i} position={[x, h / 2, z]}>
          <boxGeometry args={[post, h, post]} />
          <meshStandardMaterial color={color} />
        </mesh>
      ))}
    </group>
  );
}

function Stairs({
  position,
  steps = 6,
  rotation = [0, 0, 0],
}: {
  position: [number, number, number];
  steps?: number;
  rotation?: [number, number, number];
}) {
  return (
    <group position={position} rotation={rotation}>
      {Array.from({ length: steps }).map((_, i) => (
        <mesh key={i} position={[0, 0.22 * i + 0.11, -0.32 * i]} castShadow>
          <boxGeometry args={[1.3, 0.1, 0.42]} />
          <meshStandardMaterial color="#94a3b8" metalness={0.3} roughness={0.7} />
        </mesh>
      ))}
    </group>
  );
}
