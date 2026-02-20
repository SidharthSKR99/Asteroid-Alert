import * as THREE from 'three'
import { useRef, useMemo } from 'react'
import { useFrame } from '@react-three/fiber'
import { MeshTransmissionMaterial } from '@react-three/drei'

export default function CometCursor3D({ count = 50 }) {
    const mesh = useRef()
    const light = useRef()

    // Create a pool of "dummy" objects for the trail segments
    const dummy = useMemo(() => new THREE.Object3D(), [])

    // Initialize particle properties with random variations
    const particles = useMemo(() => {
        return Array.from({ length: count }, () => ({
            t: Math.random() * 100,
            factor: 0.1 + Math.random(),
            speed: 0.01 + Math.random() / 200,
            xFactor: -2 + Math.random() * 4,
            yFactor: -2 + Math.random() * 4,
            zFactor: -2 + Math.random() * 4
        }))
    }, [count])

    useFrame((state) => {
        const { pointer, viewport } = state

        // Smoothly follow mouse
        // Convert normalized pointer (-1 to 1) to viewport coordinates
        if (light.current) {
            light.current.position.lerp(
                new THREE.Vector3((pointer.x * viewport.width) / 2, (pointer.y * viewport.height) / 2, 0),
                0.1
            )
        }

        if (mesh.current && light.current) {
            particles.forEach((particle, i) => {
                let { t, factor, speed, xFactor, yFactor, zFactor } = particle
                // Update time for internal orbit/wobble
                particle.t += speed / 2
                t = particle.t

                // The "Tail" logic: segments follow the lead light with increasing delay (simulated by index-based lag if we had history, 
                // but this logic seems to make them swarm/orbit the current position. 
                // To make a *trail*, we usually need history. 
                // However, let's stick to the user's provided logic which seems to be a swarm/wobble effect around the nucleus, 
                // creating a "cloud" tail feeling rather than a strict line.)

                // Actually, the user prompts says "Tail... logic". 
                // Let's implement a simplified lag if strictly needed, 
                // but the provided math `light.current.position.x + ...` makes them orbit the current position 
                // which creates a confined cloud. With `lerp`, the light moves, and the particles orbit the moving light.

                dummy.position.set(
                    light.current.position.x + (Math.cos(t) * factor * xFactor),
                    light.current.position.y + (Math.sin(t) * factor * yFactor),
                    light.current.position.z + (Math.cos(t) * factor * zFactor)
                )

                // Tail gets thinner/smaller based on index
                dummy.scale.setScalar(1 - (i / count))
                dummy.updateMatrix()
                mesh.current.setMatrixAt(i, dummy.matrix)
            })
            mesh.current.instanceMatrix.needsUpdate = true
        }
    })

    return (
        <>
            <pointLight ref={light} distance={10} intensity={5} color="#00f2ff" />

            {/* 3D Refractive Nucleus */}
            <mesh ref={light}>
                <dodecahedronGeometry args={[0.2, 0]} />
                <MeshTransmissionMaterial
                    thickness={0.5}
                    anisotropy={1}
                    chromaticAberration={0.1}
                    samples={8}
                    resolution={256}
                    color="#ffffff"
                />
            </mesh>

            {/* Volumetric Stardust Tail */}
            <instancedMesh ref={mesh} args={[null, null, count]}>
                <sphereGeometry args={[0.05, 8, 8]} />
                <meshStandardMaterial
                    color="#ff00de"
                    emissive="#00f2ff"
                    emissiveIntensity={2}
                    transparent
                    opacity={0.4}
                />
            </instancedMesh>
        </>
    )
}
