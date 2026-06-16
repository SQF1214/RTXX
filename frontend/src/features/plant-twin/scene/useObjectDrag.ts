import { useCallback, useMemo, useRef } from "react";
import { useThree } from "@react-three/fiber";
import * as THREE from "three";
import type { OrbitControls as OrbitControlsImpl } from "three-stdlib";

interface DragOptions {
  position: { x: number; z: number };
  snap: boolean;
  /** Grid step in meters used when snapping is enabled. */
  snapStep: number;
  enabled: boolean;
  controlsRef: React.MutableRefObject<OrbitControlsImpl | null>;
  onMove: (x: number, z: number) => void;
  onStart?: () => void;
}

/**
 * Pointer-based dragging of an object across the ground plane (y = 0).
 * Left-drag on the object moves it; OrbitControls are disabled while dragging.
 */
export function useObjectDrag({
  position,
  snap,
  snapStep,
  enabled,
  controlsRef,
  onMove,
  onStart,
}: DragOptions) {
  const { camera, gl, raycaster } = useThree();
  const plane = useMemo(() => new THREE.Plane(new THREE.Vector3(0, 1, 0), 0), []);
  const offset = useRef(new THREE.Vector3());
  const hit = useRef(new THREE.Vector3());
  const ndc = useRef(new THREE.Vector2());
  const dragging = useRef(false);

  const rayToGround = useCallback(
    (clientX: number, clientY: number): THREE.Vector3 | null => {
      const rect = gl.domElement.getBoundingClientRect();
      ndc.current.set(
        ((clientX - rect.left) / rect.width) * 2 - 1,
        -((clientY - rect.top) / rect.height) * 2 + 1
      );
      raycaster.setFromCamera(ndc.current, camera);
      const point = raycaster.ray.intersectPlane(plane, hit.current);
      return point ? point.clone() : null;
    },
    [camera, gl, plane, raycaster]
  );

  const handlePointerMove = useCallback(
    (ev: PointerEvent) => {
      if (!dragging.current) return;
      const point = rayToGround(ev.clientX, ev.clientY);
      if (!point) return;
      let nx = point.x + offset.current.x;
      let nz = point.z + offset.current.z;
      if (snap && snapStep > 0) {
        nx = Math.round(nx / snapStep) * snapStep;
        nz = Math.round(nz / snapStep) * snapStep;
      }
      onMove(nx, nz);
    },
    [onMove, rayToGround, snap, snapStep]
  );

  const endDrag = useCallback(() => {
    dragging.current = false;
    if (controlsRef.current) controlsRef.current.enabled = true;
    window.removeEventListener("pointermove", handlePointerMove);
    window.removeEventListener("pointerup", endDrag);
  }, [controlsRef, handlePointerMove]);

  const onPointerDown = useCallback(
    (ev: { stopPropagation: () => void; clientX: number; clientY: number; button: number }) => {
      if (!enabled || ev.button !== 0) return;
      ev.stopPropagation();
      onStart?.();
      const point = rayToGround(ev.clientX, ev.clientY);
      if (point) {
        offset.current.set(position.x - point.x, 0, position.z - point.z);
      } else {
        offset.current.set(0, 0, 0);
      }
      dragging.current = true;
      if (controlsRef.current) controlsRef.current.enabled = false;
      window.addEventListener("pointermove", handlePointerMove);
      window.addEventListener("pointerup", endDrag);
    },
    [controlsRef, enabled, endDrag, handlePointerMove, onStart, position.x, position.z, rayToGround]
  );

  return { onPointerDown };
}
