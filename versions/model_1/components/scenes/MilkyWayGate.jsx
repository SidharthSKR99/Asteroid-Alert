import { useRef, useMemo, useEffect } from 'react'
import { Canvas, useFrame, useThree } from '@react-three/fiber'
import { motion, AnimatePresence } from 'framer-motion'
import * as THREE from 'three'

// Particle field - subtle, elegant, like Active Theory
function ParticleField({ count = 2000, started }) {
    const mesh = useRef()
    const light = useRef()

    const particles = useMemo(() => {
        const positions = new Float32Array(count * 3)
        const scales = new Float32Array(count)

        for (let i = 0; i < count; i++) {
            positions[i * 3] = (Math.random() - 0.5) * 100
            positions[i * 3 + 1] = (Math.random() - 0.5) * 100
            positions[i * 3 + 2] = (Math.random() - 0.5) * 100
            scales[i] = Math.random()
        }

        return { positions, scales }
    }, [count])

    useFrame((state, delta) => {
        if (mesh.current) {
            mesh.current.rotation.y += delta * (started ? 0.5 : 0.02)
            mesh.current.rotation.x += delta * (started ? 0.3 : 0.01)

            if (started) {
                mesh.current.scale.x += delta * 0.5
                mesh.current.scale.y += delta * 0.5
                mesh.current.scale.z += delta * 0.5
            }
        }
    })

    return (
        <points ref={mesh}>
            <bufferGeometry>
                <bufferAttribute
                    attach="attributes-position"
                    count={count}
                    array={particles.positions}
                    itemSize={3}
                />
            </bufferGeometry>
            <pointsMaterial
                size={0.15}
                color="#ffffff"
                sizeAttenuation
                transparent
                opacity={0.6}
            />
        </points>
    )
}

// Floating geometric shape - abstract, minimal
function FloatingShape({ position, rotation, scale, started }) {
    const mesh = useRef()

    useFrame((state, delta) => {
        if (mesh.current) {
            mesh.current.rotation.x += delta * 0.2
            mesh.current.rotation.y += delta * 0.3

            if (started) {
                mesh.current.position.z += delta * 50
            }
        }
    })

    return (
        <mesh ref={mesh} position={position} rotation={rotation} scale={scale}>
            <octahedronGeometry args={[1, 0]} />
            <meshBasicMaterial color="#ffffff" wireframe opacity={0.3} transparent />
        </mesh>
    )
}

// Mouse-follow light effect
function MouseLight() {
    const light = useRef()
    const { viewport } = useThree()

    useFrame((state) => {
        if (light.current) {
            light.current.position.x = (state.pointer.x * viewport.width) / 2
            light.current.position.y = (state.pointer.y * viewport.height) / 2
        }
    })

    return <pointLight ref={light} position={[0, 0, 5]} intensity={0.5} color="#ffffff" />
}

export default function MilkyWayGate({ started, onEnter, warpComplete }) {
    return (
        <div className={`fixed inset-0 z-50 transition-all duration-1000 ${warpComplete ? 'opacity-0 pointer-events-none' : 'opacity-100'}`}>
            {/* 3D Canvas - Minimal particle field */}
            <Canvas
                className="absolute inset-0"
                camera={{ position: [0, 0, 30], fov: 60 }}
                gl={{ antialias: true, alpha: true }}
            >
                <color attach="background" args={['#000000']} />
                <fog attach="fog" args={['#000000', 30, 100]} />

                <ParticleField started={started} />
                <MouseLight />

                {/* Subtle floating shapes */}
                <FloatingShape position={[-15, 5, -20]} scale={2} started={started} />
                <FloatingShape position={[12, -8, -15]} scale={1.5} started={started} />
                <FloatingShape position={[0, 10, -25]} scale={3} started={started} />

                <ambientLight intensity={0.1} />
            </Canvas>

            {/* UI Overlay - Minimalist Active Theory style */}
            <AnimatePresence>
                {!started && (
                    <motion.div
                        initial={{ opacity: 0 }}
                        animate={{ opacity: 1 }}
                        exit={{ opacity: 0 }}
                        transition={{ duration: 0.8 }}
                        className="absolute inset-0 flex flex-col z-10"
                    >
                        {/* Top Bar */}
                        <div className="flex justify-between items-center px-8 md:px-16 py-8">
                            <motion.div
                                initial={{ opacity: 0, x: -20 }}
                                animate={{ opacity: 1, x: 0 }}
                                transition={{ delay: 0.5, duration: 0.8 }}
                                className="text-caption"
                            >
                                NEOSS · 2024
                            </motion.div>

                            <motion.div
                                initial={{ opacity: 0, x: 20 }}
                                animate={{ opacity: 1, x: 0 }}
                                transition={{ delay: 0.5, duration: 0.8 }}
                                className="text-caption"
                            >
                                ASTEROID SURVEILLANCE
                            </motion.div>
                        </div>

                        {/* Center Content */}
                        <div className="flex-1 flex flex-col items-center justify-center px-8">
                            <motion.p
                                initial={{ opacity: 0, y: 20 }}
                                animate={{ opacity: 1, y: 0 }}
                                transition={{ delay: 0.8, duration: 0.8 }}
                                className="text-caption mb-8"
                            >
                                NEAR EARTH OBJECT SURVEILLANCE SYSTEM
                            </motion.p>

                            <motion.h1
                                initial={{ opacity: 0, y: 40 }}
                                animate={{ opacity: 1, y: 0 }}
                                transition={{ delay: 1, duration: 1 }}
                                className="heading-xl text-center mb-16"
                            >
                                NEOSS
                            </motion.h1>

                            <motion.button
                                initial={{ opacity: 0, y: 20 }}
                                animate={{ opacity: 1, y: 0 }}
                                transition={{ delay: 1.4, duration: 0.8 }}
                                onClick={onEnter}
                                className="magnetic-button"
                                data-cursor-hover
                            >
                                <span>Enter Experience</span>
                            </motion.button>
                        </div>

                        {/* Bottom Bar */}
                        <div className="flex justify-between items-center px-8 md:px-16 py-8">
                            <motion.div
                                initial={{ opacity: 0 }}
                                animate={{ opacity: 1 }}
                                transition={{ delay: 1.8, duration: 0.8 }}
                                className="text-caption"
                            >
                                POWERED BY NASA
                            </motion.div>

                            <motion.div
                                initial={{ opacity: 0 }}
                                animate={{ opacity: 1 }}
                                transition={{ delay: 1.8, duration: 0.8 }}
                                className="text-caption"
                            >
                                SCROLL TO EXPLORE
                            </motion.div>
                        </div>
                    </motion.div>
                )}
            </AnimatePresence>

            {/* White flash on transition */}
            <AnimatePresence>
                {started && !warpComplete && (
                    <motion.div
                        initial={{ opacity: 0 }}
                        animate={{ opacity: [0, 0.8, 0] }}
                        transition={{ duration: 1.5 }}
                        className="absolute inset-0 bg-white pointer-events-none z-20"
                    />
                )}
            </AnimatePresence>
        </div>
    )
}
