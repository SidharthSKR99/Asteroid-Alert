import { useRef, useMemo } from 'react'
import { useFrame, useThree } from '@react-three/fiber'
import { useTexture, Sphere } from '@react-three/drei'
import * as THREE from 'three'

export default function DeepSpaceParallax() {
    // Load the high-res NASA nebula texture
    const texture = useTexture('/nasa-nebula.jpg')
    const mesh = useRef()
    const { viewport } = useThree()

    // Parallax & Zoom Logic
    useFrame((state, delta) => {
        if (!mesh.current) return

        // 1. Slow, infinite zoom (Breathing effect)
        const time = state.clock.getElapsedTime()
        // Constant, stable zoom
        const zoom = 1.0 + Math.sin(time * 0.1) * 0.02
        mesh.current.scale.setScalar(zoom)

        // 2. Interactive Parallax
        const parallaxX = state.pointer.x * 2.0 // Stronger parallax
        const parallaxY = state.pointer.y * 2.0

        // Move position instead of rotation for Plane
        mesh.current.position.x = THREE.MathUtils.lerp(mesh.current.position.x, -parallaxX, 0.05)
        mesh.current.position.y = THREE.MathUtils.lerp(mesh.current.position.y, -parallaxY, 0.05)
    })

    return (
        <>
            {/* Background Plane (Billboard) */}
            {/* Scaled to cover viewport amply */}
            <mesh ref={mesh} position={[0, 0, -50]}>
                <planeGeometry args={[160, 100]} />
                <meshBasicMaterial
                    map={texture}
                    toneMapped={false}
                    color="#ffffff"
                    transparent
                    opacity={1.0}
                />
            </mesh>

            {/* Volumetric Fog - Reduced density for visibility */}
            <fogExp2 attach="fog" args={['#000000', 0.002]} />
        </>
    )
}
