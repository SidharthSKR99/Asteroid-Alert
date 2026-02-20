import { useRef, useMemo } from 'react'
import { Canvas, useFrame, useThree, extend } from '@react-three/fiber'
import { motion, AnimatePresence } from 'framer-motion'
import { EffectComposer, Bloom, Vignette } from '@react-three/postprocessing'
import * as THREE from 'three'
import DeepSpaceParallax from './DeepSpaceParallax'

// Sharp, bright star sprite
function createStarTexture() {
    const canvas = document.createElement('canvas')
    canvas.width = 128
    canvas.height = 128
    const ctx = canvas.getContext('2d')
    const cx = 64, cy = 64

    // Core bright spot
    const core = ctx.createRadialGradient(cx, cy, 0, cx, cy, 8)
    core.addColorStop(0, 'rgba(255, 255, 255, 1)')
    core.addColorStop(0.5, 'rgba(255, 255, 255, 0.8)')
    core.addColorStop(1, 'rgba(255, 255, 255, 0)')
    ctx.fillStyle = core
    ctx.fillRect(0, 0, 128, 128)

    // Soft glow halo
    const glow = ctx.createRadialGradient(cx, cy, 0, cx, cy, 48)
    glow.addColorStop(0, 'rgba(180, 210, 255, 0.5)')
    glow.addColorStop(0.3, 'rgba(140, 180, 255, 0.15)')
    glow.addColorStop(0.6, 'rgba(100, 150, 255, 0.05)')
    glow.addColorStop(1, 'rgba(0, 0, 0, 0)')
    ctx.fillStyle = glow
    ctx.fillRect(0, 0, 128, 128)

    // Diffraction spikes (the cross-star effect)
    ctx.globalCompositeOperation = 'screen'
    ctx.strokeStyle = 'rgba(200, 220, 255, 0.12)'
    ctx.lineWidth = 1
    // Horizontal spike
    ctx.beginPath()
    ctx.moveTo(cx - 40, cy)
    ctx.lineTo(cx + 40, cy)
    ctx.stroke()
    // Vertical spike
    ctx.beginPath()
    ctx.moveTo(cx, cy - 40)
    ctx.lineTo(cx, cy + 40)
    ctx.stroke()

    const texture = new THREE.CanvasTexture(canvas)
    texture.needsUpdate = true
    return texture
}

// Custom shader material for per-particle twinkling and color variation
const StarFieldShaderMaterial = {
    uniforms: {
        uTime: { value: 0 },
        uTexture: { value: null },
        uPixelRatio: { value: 1 },
    },
    vertexShader: `
        attribute float aSize;
        attribute float aPhase;
        attribute vec3 aColor;
        uniform float uTime;
        uniform float uPixelRatio;
        varying float vAlpha;
        varying vec3 vColor;

        void main() {
            vColor = aColor;

            // Per-particle twinkle using sine wave with unique phase
            float twinkle = 0.5 + 0.5 * sin(uTime * (1.0 + aPhase * 2.0) + aPhase * 6.2831);
            vAlpha = 0.3 + 0.7 * twinkle;

            vec4 mvPosition = modelViewMatrix * vec4(position, 1.0);
            gl_PointSize = aSize * uPixelRatio * (600.0 / -mvPosition.z);
            gl_PointSize = max(gl_PointSize, 1.0);
            gl_Position = projectionMatrix * mvPosition;
        }
    `,
    fragmentShader: `
        uniform sampler2D uTexture;
        varying float vAlpha;
        varying vec3 vColor;

        void main() {
            vec4 texColor = texture2D(uTexture, gl_PointCoord);
            gl_FragColor = vec4(vColor, 1.0) * texColor * vAlpha;
        }
    `,
}

// Main star field with thousands of individually twinkling dot-stars
function StarField({ count = 3000, started }) {
    const points = useRef()
    const starTexture = useMemo(() => createStarTexture(), [])
    const materialRef = useRef()

    const { positions, sizes, phases, colors } = useMemo(() => {
        const positions = new Float32Array(count * 3)
        const sizes = new Float32Array(count)
        const phases = new Float32Array(count) // unique twinkle phase per star
        const colors = new Float32Array(count * 3)

        for (let i = 0; i < count; i++) {
            // Spread stars across a large volume, keep them closer to camera
            positions[i * 3] = (Math.random() - 0.5) * 100
            positions[i * 3 + 1] = (Math.random() - 0.5) * 80
            positions[i * 3 + 2] = -Math.random() * 30 - 2

            // Size distribution: lots of tiny, some medium, few bright
            const r = Math.random()
            if (r < 0.25) sizes[i] = 0.15 + Math.random() * 0.15      // small
            else if (r < 0.55) sizes[i] = 0.3 + Math.random() * 0.3   // medium
            else if (r < 0.80) sizes[i] = 0.6 + Math.random() * 0.4   // bright
            else if (r < 0.95) sizes[i] = 1.0 + Math.random() * 0.6   // very bright
            else sizes[i] = 1.6 + Math.random() * 0.8                  // spectacular

            // Random twinkle phase
            phases[i] = Math.random()

            // Color variation: cool whites, blue-whites, warm whites, rare warm tones
            const colorRoll = Math.random()
            if (colorRoll < 0.4) {
                // Cool blue-white
                colors[i * 3] = 0.75 + Math.random() * 0.25
                colors[i * 3 + 1] = 0.82 + Math.random() * 0.18
                colors[i * 3 + 2] = 1.0
            } else if (colorRoll < 0.7) {
                // Pure white
                colors[i * 3] = 0.9 + Math.random() * 0.1
                colors[i * 3 + 1] = 0.9 + Math.random() * 0.1
                colors[i * 3 + 2] = 0.9 + Math.random() * 0.1
            } else if (colorRoll < 0.9) {
                // Warm white
                colors[i * 3] = 1.0
                colors[i * 3 + 1] = 0.85 + Math.random() * 0.1
                colors[i * 3 + 2] = 0.7 + Math.random() * 0.15
            } else {
                // Rare warm/amber (matches nebula tones)
                colors[i * 3] = 1.0
                colors[i * 3 + 1] = 0.6 + Math.random() * 0.2
                colors[i * 3 + 2] = 0.3 + Math.random() * 0.2
            }
        }

        return { positions, sizes, phases, colors }
    }, [count])

    useFrame((state, delta) => {
        if (!points.current) return

        const time = state.clock.getElapsedTime()

        // Update time uniform for twinkling
        if (materialRef.current) {
            materialRef.current.uniforms.uTime.value = time
        }

        // Gentle oscillating sway — never rotates out of view
        if (started) {
            // During warp, spin fast temporarily
            points.current.rotation.y += delta * 0.3
        } else {
            // Normal: gentle back-and-forth sway + very slow z-spin for variety
            points.current.rotation.y = Math.sin(time * 0.08) * 0.15
            points.current.rotation.x = Math.sin(time * 0.05) * 0.08
            points.current.rotation.z += delta * 0.005
        }

        // Mouse parallax
        points.current.position.x = THREE.MathUtils.lerp(points.current.position.x, state.pointer.x * 1.5, 0.06)
        points.current.position.y = THREE.MathUtils.lerp(points.current.position.y, state.pointer.y * 1.5, 0.06)
    })

    return (
        <points ref={points}>
            <bufferGeometry>
                <bufferAttribute attach="attributes-position" count={count} array={positions} itemSize={3} />
                <bufferAttribute attach="attributes-aSize" count={count} array={sizes} itemSize={1} />
                <bufferAttribute attach="attributes-aPhase" count={count} array={phases} itemSize={1} />
                <bufferAttribute attach="attributes-aColor" count={count} array={colors} itemSize={3} />
            </bufferGeometry>
            <shaderMaterial
                ref={materialRef}
                args={[{
                    uniforms: {
                        uTime: { value: 0 },
                        uTexture: { value: starTexture },
                        uPixelRatio: { value: Math.min(window.devicePixelRatio, 2) },
                    },
                    vertexShader: StarFieldShaderMaterial.vertexShader,
                    fragmentShader: StarFieldShaderMaterial.fragmentShader,
                    transparent: true,
                    blending: THREE.AdditiveBlending,
                    depthWrite: false,
                }]}
            />
        </points>
    )
}

// Secondary layer: faint background dust (very tiny, very numerous, barely visible)
function DustField({ count = 2000 }) {
    const mesh = useRef()

    const positions = useMemo(() => {
        const pos = new Float32Array(count * 3)
        for (let i = 0; i < count; i++) {
            pos[i * 3] = (Math.random() - 0.5) * 120
            pos[i * 3 + 1] = (Math.random() - 0.5) * 120
            pos[i * 3 + 2] = -Math.random() * 40 - 5
        }
        return pos
    }, [count])

    useFrame((state, delta) => {
        if (mesh.current) {
            const time = state.clock.getElapsedTime()
            mesh.current.rotation.y = Math.sin(time * 0.04) * 0.1
            mesh.current.rotation.z += delta * 0.003
            mesh.current.position.x = THREE.MathUtils.lerp(mesh.current.position.x, state.pointer.x * 0.8, 0.03)
            mesh.current.position.y = THREE.MathUtils.lerp(mesh.current.position.y, state.pointer.y * 0.8, 0.03)
        }
    })

    return (
        <points ref={mesh}>
            <bufferGeometry>
                <bufferAttribute attach="attributes-position" count={count} array={positions} itemSize={3} />
            </bufferGeometry>
            <pointsMaterial
                size={0.12}
                color="#8899bb"
                sizeAttenuation
                transparent
                opacity={0.4}
                blending={THREE.AdditiveBlending}
                depthWrite={false}
            />
        </points>
    )
}

// Mouse-follow light
function MouseLight() {
    const light = useRef()
    const { viewport } = useThree()

    useFrame((state) => {
        if (light.current) {
            light.current.position.x = (state.pointer.x * viewport.width) / 2
            light.current.position.y = (state.pointer.y * viewport.height) / 2
        }
    })

    return <pointLight ref={light} position={[0, 0, 5]} intensity={2} color="#ffffff" distance={20} />
}

// Cinematic title card animation variants
const titleCardVariants = {
    hidden: { opacity: 0 },
    visible: {
        opacity: 1,
        transition: {
            duration: 2.0,
            ease: [0.0, 0.0, 0.2, 1],
            staggerChildren: 0.4,
            delayChildren: 0.6,
        },
    },
    exit: {
        opacity: 0,
        filter: 'blur(16px)',
        scale: 1.06,
        transition: { duration: 1.4, ease: [0.4, 0, 1, 1] },
    },
}

const fadeChildVariants = {
    hidden: { opacity: 0, filter: 'blur(10px)', y: 15 },
    visible: {
        opacity: 1,
        filter: 'blur(0px)',
        y: 0,
        transition: { duration: 1.6, ease: [0.0, 0.0, 0.15, 1] },
    },
}

const glowTextVariants = {
    hidden: { opacity: 0, filter: 'blur(24px)', scale: 0.92 },
    visible: {
        opacity: 1,
        filter: 'blur(0px)',
        scale: 1,
        transition: { duration: 2.5, ease: [0.0, 0.0, 0.1, 1] },
    },
}

const bottomBarVariants = {
    hidden: { opacity: 0 },
    visible: {
        opacity: 1,
        transition: { duration: 1.5, delay: 2.2, ease: [0.0, 0.0, 0.2, 1] },
    },
}

export default function MilkyWayGate({ started, onEnter, warpComplete }) {
    return (
        <>
            {/* 1. Persistent Background Canvas */}
            <div className="fixed inset-0 z-0 bg-black">
                <Canvas
                    className="absolute inset-0"
                    camera={{ position: [0, 0, 15], fov: 45 }}
                    gl={{ antialias: true, alpha: false }}
                    dpr={[1, 2]}
                >
                    <DeepSpaceParallax />

                    {/* Background dust layer (depth) */}
                    <DustField />

                    {/* Main star field with custom shader twinkling */}
                    <StarField started={started} />

                    <MouseLight />

                    <EffectComposer disableNormalPass>
                        <Bloom
                            luminanceThreshold={0.2}
                            mipmapBlur
                            intensity={2.0}
                            radius={0.7}
                        />
                        <Vignette eskil={false} offset={0.1} darkness={1.1} />
                    </EffectComposer>
                </Canvas>
            </div>

            {/* 2. UI Overlay */}
            <AnimatePresence>
                {!started && (
                    <motion.div
                        variants={titleCardVariants}
                        initial="hidden"
                        animate="visible"
                        exit="exit"
                        className="absolute inset-0 flex flex-col z-10 pointer-events-auto"
                    >
                        <div className="flex justify-between items-center px-8 md:px-16 py-8">
                            <motion.div variants={fadeChildVariants} className="text-caption">NEOSS · 2024</motion.div>
                            <motion.div variants={fadeChildVariants} className="text-caption">ASTEROID SURVEILLANCE</motion.div>
                        </div>

                        <div className="flex-1 flex flex-col items-center justify-center px-8">
                            <motion.p variants={fadeChildVariants} className="text-caption mb-8">
                                NEAR EARTH OBJECT SURVEILLANCE SYSTEM
                            </motion.p>

                            <motion.h1
                                variants={glowTextVariants}
                                className="heading-xl text-center mb-16 mix-blend-screen"
                            >
                                NEOSS
                            </motion.h1>

                            <motion.button
                                variants={fadeChildVariants}
                                onClick={onEnter}
                                className="magnetic-button"
                                data-cursor-hover
                                whileHover={{ scale: 1.05, filter: 'brightness(1.2)' }}
                                whileTap={{ scale: 0.98 }}
                            >
                                <span>Enter Experience</span>
                            </motion.button>
                        </div>

                        <div className="flex justify-between items-center px-8 md:px-16 py-8">
                            <motion.div variants={bottomBarVariants} className="text-caption">POWERED BY NASA</motion.div>
                            <motion.div variants={bottomBarVariants} className="text-caption">SCROLL TO EXPLORE</motion.div>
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
        </>
    )
}
