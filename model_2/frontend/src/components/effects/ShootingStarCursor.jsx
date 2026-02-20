import * as THREE from 'three'
import { useRef, useMemo, useEffect } from 'react'
import { useFrame } from '@react-three/fiber'

export default function ShootingStarCursor() {
    const mesh = useRef()
    const headRef = useRef()
    const trailLength = 40

    // Store a history of positions to create the "streak"
    const points = useMemo(() => new Array(trailLength).fill(new THREE.Vector3(0, 0, 0)), [])
    const dummy = useMemo(() => new THREE.Object3D(), [])

    // Interaction State
    const mousePos = useRef({ x: window.innerWidth / 2, y: window.innerHeight / 2 })
    const isClicking = useRef(false)
    const hoverTarget = useRef(null)

    // Global Listeners: Robust tracking that never gets "stuck"
    useEffect(() => {
        const handleMouseMove = (e) => {
            mousePos.current.x = e.clientX
            mousePos.current.y = e.clientY
        }
        const handleMouseDown = () => { isClicking.current = true }
        const handleMouseUp = () => { isClicking.current = false }

        // Hover Detection
        const handleMouseOver = (e) => {
            if (e.target.closest('a, button, [data-cursor-hover]')) {
                const rect = e.target.getBoundingClientRect()
                hoverTarget.current = {
                    x: rect.left + rect.width / 2,
                    y: rect.top + rect.height / 2
                }
            }
        }
        const handleMouseOut = (e) => {
            if (e.target.closest('a, button, [data-cursor-hover]')) {
                hoverTarget.current = null
            }
        }

        window.addEventListener('mousemove', handleMouseMove)
        window.addEventListener('mousedown', handleMouseDown)
        window.addEventListener('mouseup', handleMouseUp)
        window.addEventListener('mouseover', handleMouseOver)
        window.addEventListener('mouseout', handleMouseOut)

        return () => {
            window.removeEventListener('mousemove', handleMouseMove)
            window.removeEventListener('mousedown', handleMouseDown)
            window.removeEventListener('mouseup', handleMouseUp)
            window.removeEventListener('mouseover', handleMouseOver)
            window.removeEventListener('mouseout', handleMouseOut)
        }
    }, [])

    useFrame((state) => {
        const { viewport } = state

        let screenX = mousePos.current.x
        let screenY = mousePos.current.y

        // Magnetic Attraction (optional lerp logic could go here, but strict following is safer for now)
        if (hoverTarget.current) {
            // Lerp towards target for magnetic feel
            screenX = THREE.MathUtils.lerp(screenX, hoverTarget.current.x, 0.2)
            screenY = THREE.MathUtils.lerp(screenY, hoverTarget.current.y, 0.2)
        }

        // Convert Screen Pixels to World Units at Z=0
        // Formula: (screen / size - 0.5) * viewport
        const targetX = (screenX / window.innerWidth - 0.5) * viewport.width
        const targetY = -(screenY / window.innerHeight - 0.5) * viewport.height

        // 1. Update Head Position
        if (headRef.current) {
            // CRITICAL: No lerp for normal movement. Instant follow to feel "OS-like"
            // Only lerp if we want "weight", but user said it feels "shit/erratic".
            // Let's do a VERY fast lerp (0.5) to smooth out 60fps jitter but feel instant.
            const lag = hoverTarget.current ? 0.2 : 0.8 // Fast follow normally, stickier on magnet

            headRef.current.position.lerp(new THREE.Vector3(targetX, targetY, 0), lag)

            // Shockwave Scale
            const scaleTarget = isClicking.current ? 0.5 : 1
            headRef.current.scale.lerp(new THREE.Vector3(scaleTarget, scaleTarget, scaleTarget), 0.3)

            // 2. Update Trail
            // Shift points history
            for (let i = trailLength - 1; i > 0; i--) {
                points[i].copy(points[i - 1])
            }
            points[0].copy(headRef.current.position)
        }

        // 3. Update Trail InstancedMesh
        if (mesh.current) {
            points.forEach((p, i) => {
                dummy.position.copy(p)

                // Trail taper
                let scale = (1 - (i / trailLength))
                // Flare
                if (isClicking.current) scale *= 1.5

                dummy.scale.setScalar(scale * 0.15)
                dummy.updateMatrix()
                mesh.current.setMatrixAt(i, dummy.matrix)
            })
            mesh.current.instanceMatrix.needsUpdate = true
        }
    })

    return (
        <>
            <mesh ref={headRef}>
                <sphereGeometry args={[0.08, 16, 16]} />
                <meshStandardMaterial color="#ffffff" emissive="#ffffff" emissiveIntensity={10} />
            </mesh>

            <instancedMesh ref={mesh} args={[null, null, trailLength]}>
                <sphereGeometry args={[1, 8, 8]} />
                <meshStandardMaterial
                    color="#00f2ff"
                    transparent
                    opacity={0.6}
                    blending={THREE.AdditiveBlending}
                />
            </instancedMesh>
        </>
    )
}
