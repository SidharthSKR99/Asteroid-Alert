import { useRef, useEffect, useState } from 'react'
import { Canvas, useFrame, useThree } from '@react-three/fiber'
import { Float } from '@react-three/drei'
import { motion, useScroll, useTransform, useInView } from 'framer-motion'
import * as THREE from 'three'

// Abstract asteroid shape - minimal wireframe style
function WireframeAsteroid({ position, scale, rotationSpeed }) {
    const mesh = useRef()

    useFrame((state, delta) => {
        if (mesh.current) {
            mesh.current.rotation.x += delta * rotationSpeed
            mesh.current.rotation.y += delta * rotationSpeed * 0.7
        }
    })

    return (
        <Float speed={1} rotationIntensity={0.2} floatIntensity={1}>
            <mesh ref={mesh} position={position} scale={scale}>
                <icosahedronGeometry args={[1, 1]} />
                <meshBasicMaterial color="#ffffff" wireframe opacity={0.4} transparent />
            </mesh>
        </Float>
    )
}

// Grid plane for depth
function GridPlane() {
    return (
        <mesh rotation={[-Math.PI / 2, 0, 0]} position={[0, -10, 0]}>
            <planeGeometry args={[200, 200, 50, 50]} />
            <meshBasicMaterial color="#ffffff" wireframe opacity={0.03} transparent />
        </mesh>
    )
}

// Mouse-reactive scene
function Scene() {
    const { viewport } = useThree()
    const group = useRef()

    useFrame((state) => {
        if (group.current) {
            group.current.rotation.y = state.pointer.x * 0.1
            group.current.rotation.x = state.pointer.y * 0.05
        }
    })

    return (
        <group ref={group}>
            <WireframeAsteroid position={[-8, 2, -5]} scale={1.5} rotationSpeed={0.15} />
            <WireframeAsteroid position={[7, -3, -8]} scale={2} rotationSpeed={0.1} />
            <WireframeAsteroid position={[0, 4, -12]} scale={3} rotationSpeed={0.08} />
            <WireframeAsteroid position={[-5, -4, -3]} scale={0.8} rotationSpeed={0.2} />
            <WireframeAsteroid position={[10, 1, -6]} scale={1.2} rotationSpeed={0.12} />
            <GridPlane />
            <ambientLight intensity={0.3} />
        </group>
    )
}

// Animated text line component
function TextLine({ children, delay = 0 }) {
    const ref = useRef(null)
    const isInView = useInView(ref, { once: true, margin: "-10%" })

    return (
        <div ref={ref} className="overflow-hidden">
            <motion.div
                initial={{ y: '100%' }}
                animate={isInView ? { y: 0 } : { y: '100%' }}
                transition={{ duration: 0.8, delay, ease: [0.16, 1, 0.3, 1] }}
            >
                {children}
            </motion.div>
        </div>
    )
}

export default function HeroSection() {
    const containerRef = useRef(null)
    const { scrollYProgress } = useScroll({
        target: containerRef,
        offset: ["start start", "end start"]
    })

    const y = useTransform(scrollYProgress, [0, 1], [0, 200])
    const opacity = useTransform(scrollYProgress, [0, 0.5], [1, 0])

    return (
        <section ref={containerRef} className="relative h-[200vh]">
            {/* Sticky content */}
            <div className="sticky top-0 h-screen overflow-hidden">
                {/* 3D Background - Transparent to show Starfield behind */}
                <div className="absolute inset-0 z-0 pointer-events-none">
                    <Canvas camera={{ position: [0, 0, 15], fov: 60 }} gl={{ alpha: true }}>
                        {/* No background color - let stars show through */}
                        <fog attach="fog" args={['#000000', 20, 60]} />
                        <Scene />
                    </Canvas>
                </div>

                {/* Content */}
                <motion.div
                    initial={{ opacity: 0, scale: 0.95 }}
                    animate={{ opacity: 1, scale: 1 }}
                    transition={{ duration: 1.5, delay: 0.2, ease: "easeOut" }}
                    style={{ y, opacity }}
                    className="relative z-10 h-full flex flex-col justify-center px-8 md:px-16 lg:px-24"
                >
                    {/* Main content grid */}
                    <div className="grid grid-cols-12 gap-8">
                        {/* Left column - Title */}
                        <div className="col-span-12 lg:col-span-8">
                            <TextLine delay={0.2}>
                                <p className="text-caption mb-8">/ 001 — OVERVIEW</p>
                            </TextLine>

                            <TextLine delay={0.4}>
                                <h1 className="heading-lg mb-4">
                                    Real-time asteroid
                                </h1>
                            </TextLine>

                            <TextLine delay={0.5}>
                                <h1 className="heading-lg mb-4">
                                    surveillance system
                                </h1>
                            </TextLine>

                            <TextLine delay={0.6}>
                                <h1 className="heading-lg text-white/40">
                                    for planetary defense
                                </h1>
                            </TextLine>
                        </div>

                        {/* Right column - Description */}
                        <div className="col-span-12 lg:col-span-4 flex flex-col justify-end">
                            <TextLine delay={0.8}>
                                <p className="text-body mb-8 max-w-md">
                                    Monitoring near-Earth objects in real-time using NASA's NEO API,
                                    with instant hazard alerts powered by event-driven architecture.
                                </p>
                            </TextLine>

                            <TextLine delay={1}>
                                <div className="flex items-center gap-4">
                                    <span className="w-2 h-2 rounded-full bg-green-400 animate-pulse" />
                                    <span className="text-caption">LIVE DATA FEED</span>
                                </div>
                            </TextLine>
                        </div>
                    </div>

                    {/* Bottom stats */}
                    <div className="absolute bottom-16 left-8 md:left-16 lg:left-24 right-8 md:right-16 lg:right-24">
                        <div className="hr-fade mb-8" />
                        <div className="grid grid-cols-2 md:grid-cols-4 gap-8">
                            <Stat value="50K+" label="Asteroids Tracked" delay={1.2} />
                            <Stat value="24/7" label="Monitoring" delay={1.3} />
                            <Stat value="<100ms" label="Alert Latency" delay={1.4} />
                            <Stat value="99.9%" label="Uptime" delay={1.5} />
                        </div>
                    </div>
                </motion.div>
            </div>
        </section>
    )
}

function Stat({ value, label, delay }) {
    const ref = useRef(null)
    const isInView = useInView(ref, { once: true })

    return (
        <motion.div
            ref={ref}
            initial={{ opacity: 0, y: 20 }}
            animate={isInView ? { opacity: 1, y: 0 } : {}}
            transition={{ duration: 0.6, delay }}
        >
            <p className="text-2xl md:text-3xl font-medium mb-1">{value}</p>
            <p className="text-caption">{label}</p>
        </motion.div>
    )
}
