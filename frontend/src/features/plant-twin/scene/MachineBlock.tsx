import { useMemo, useRef, useState } from "react";
import { Html } from "@react-three/drei";
import { useFrame, useThree } from "@react-three/fiber";
import * as THREE from "three";
import type { OrbitControls as OrbitControlsImpl } from "three-stdlib";
import type { MachineType, V2Machine } from "../types";
import { MACHINE_SPECS } from "../machineCatalog";
import { getMachineStatusDemo, type MachineStatusDemo } from "../machineStatus";
import { cn } from "@/lib/utils";
import { MachineModel } from "./MachineMesh";
import { useObjectDrag } from "./useObjectDrag";

export const V2_SNAP_STEP = 5;

/** Camera distance (m) under which a machine expands into its status board. */
const BOARD_NEAR_DIST = 240;

interface MachineBlockProps {
  machine: V2Machine;
  /** When set, render the detailed parametric 3D model instead of a plain block. */
  modelType?: MachineType | null;
  /** Master-data machine code shown on the status board. */
  machineCode?: string;
  selected: boolean;
  snap: boolean;
  editMode: boolean;
  locked: boolean;
  controlsRef: React.MutableRefObject<OrbitControlsImpl | null>;
  onSelect: () => void;
  onMove: (x: number, z: number) => void;
}

/** A machine placement: a plain extruded block, or a detailed model when a type is mapped. */
export function MachineBlock({
  machine,
  modelType = null,
  machineCode,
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

  // Non-uniform scale that fits the native model footprint into this placement's box.
  const modelScale = useMemo<[number, number, number] | null>(() => {
    if (!modelType) return null;
    const { w, d, h } = MACHINE_SPECS[modelType].size;
    return [width / w, height / h, depth / d];
  }, [modelType, width, depth, height]);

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
      {modelType && modelScale ? (
        <>
          {/* Detailed parametric model, scaled to fit the placement footprint. */}
          <group scale={modelScale}>
            <MachineModel type={modelType} color={color} />
          </group>
          {/* Transparent bounding box keeps the whole footprint clickable/draggable. */}
          <mesh position={[0, height / 2, 0]}>
            <boxGeometry args={[width, height, depth]} />
            <meshBasicMaterial transparent opacity={0} depthWrite={false} />
          </mesh>
        </>
      ) : (
        <>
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
        </>
      )}
      {/* Selection outline. */}
      {selected ? (
        <lineSegments position={[0, height / 2, 0]}>
          <edgesGeometry args={[new THREE.BoxGeometry(width + 1.5, height + 1.5, depth + 1.5)]} />
          <lineBasicMaterial color="#2563eb" />
        </lineSegments>
      ) : null}

      {/* Floating status label — a clean pill that expands into a board on zoom-in. */}
      <MachineLabel
        x={x}
        z={z}
        height={height}
        name={name}
        machineCode={machineCode}
        statusSeed={machine.id}
        selected={selected}
      />
    </group>
  );
}

/** Floating label: a status pill that expands into a status board when near/selected. */
function MachineLabel({
  x,
  z,
  height,
  name,
  machineCode,
  statusSeed,
  selected,
}: {
  x: number;
  z: number;
  height: number;
  name: string;
  machineCode?: string;
  statusSeed: string;
  selected: boolean;
}) {
  const { camera } = useThree();
  const [near, setNear] = useState(false);
  const frame = useRef(0);
  const probe = useRef(new THREE.Vector3());

  const status = useMemo(() => getMachineStatusDemo(statusSeed), [statusSeed]);

  // Throttled distance check toggles the expanded board as the camera approaches.
  useFrame(() => {
    frame.current = (frame.current + 1) % 6;
    if (frame.current !== 0) return;
    const d = camera.position.distanceTo(probe.current.set(x, height, z));
    const next = d < BOARD_NEAR_DIST;
    if (next !== near) setNear(next);
  });

  const showBoard = near || selected;
  const pulse = status.level === "warning" || status.level === "fault";

  return (
    <Html position={[0, height + 6, 0]} style={{ pointerEvents: "none" }} zIndexRange={[20, 0]}>
      <div
        style={{ transform: "translate(-50%, -100%)" }}
        className="flex select-none flex-col items-center gap-1.5"
      >
        {showBoard ? (
          <StatusBoard name={name} machineCode={machineCode} status={status} />
        ) : null}
        <div
          className={cn(
            "flex items-center gap-1.5 rounded-full px-2.5 py-1 text-[11px] font-medium shadow-md ring-1 backdrop-blur",
            selected
              ? "bg-blue-600 text-white ring-blue-700/30"
              : "bg-white/90 text-slate-700 ring-black/5"
          )}
        >
          <StatusDot color={status.color} animated={pulse} />
          <span className="whitespace-nowrap">{name}</span>
        </div>
      </div>
    </Html>
  );
}

function StatusDot({
  color,
  animated,
  size = 8,
}: {
  color: string;
  animated?: boolean;
  size?: number;
}) {
  return (
    <span className="relative inline-flex shrink-0" style={{ width: size, height: size }}>
      {animated ? (
        <span
          className="absolute inline-flex h-full w-full animate-ping rounded-full opacity-60"
          style={{ backgroundColor: color }}
        />
      ) : null}
      <span
        className="relative inline-flex rounded-full"
        style={{ width: size, height: size, backgroundColor: color }}
      />
    </span>
  );
}

/** A floating status board (看板) shown when zoomed in or selected. */
function StatusBoard({
  name,
  machineCode,
  status,
}: {
  name: string;
  machineCode?: string;
  status: MachineStatusDemo;
}) {
  return (
    <div className="w-56 overflow-hidden rounded-xl bg-white/95 text-left shadow-xl ring-1 ring-black/5 backdrop-blur">
      <div className="h-1" style={{ backgroundColor: status.color }} />
      <div className="flex items-start justify-between gap-2 px-3 pt-2">
        <div className="min-w-0">
          <div className="truncate text-sm font-semibold text-slate-800">{name}</div>
          <div className="text-[10px] text-slate-400">{machineCode || "Unassigned"}</div>
        </div>
        <span
          className="shrink-0 rounded-full px-2 py-0.5 text-[10px] font-semibold text-white"
          style={{ backgroundColor: status.color }}
        >
          {status.label}
        </span>
      </div>
      <div className="mt-2 grid grid-cols-2 gap-px bg-slate-100">
        <Kpi label="OEE" value={`${status.oee}%`} />
        <Kpi label="Output" value={`${status.output}/h`} />
        <Kpi label="Cycle" value={`${status.cycleTime}s`} />
        <Kpi label="Temp" value={`${status.temperature}°C`} />
      </div>
      <div className="px-3 py-2">
        <div className="mb-1 text-[10px] font-medium uppercase tracking-wide text-slate-400">
          Active alarms
        </div>
        {status.alarms.length ? (
          <ul className="space-y-1">
            {status.alarms.map((a) => (
              <li key={a.code} className="flex items-center gap-1.5 text-[11px] text-slate-600">
                <StatusDot color={a.severity === "fault" ? "#ef4444" : "#f59e0b"} size={6} />
                <span className="truncate">{a.label}</span>
                <span className="ml-auto shrink-0 text-[9px] text-slate-400">{a.code}</span>
              </li>
            ))}
          </ul>
        ) : (
          <div className="flex items-center gap-1.5 text-[11px] text-emerald-600">
            <StatusDot color="#22c55e" size={6} /> No active alarms
          </div>
        )}
      </div>
    </div>
  );
}

function Kpi({ label, value }: { label: string; value: string }) {
  return (
    <div className="bg-white px-3 py-1.5">
      <div className="text-[10px] text-slate-400">{label}</div>
      <div className="text-xs font-semibold text-slate-700">{value}</div>
    </div>
  );
}
