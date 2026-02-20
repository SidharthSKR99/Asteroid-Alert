import { useRef } from 'react'
import { motion, useInView } from 'framer-motion'
import { Canvas, useFrame } from '@react-three/fiber'

// Mini radar visualization
function RadarCanvas() {
    return (
        <Canvas camera={{ position: [0, 0, 5], fov: 50 }}>
            <color attach="background" args={['#0a0a0a']} />
            <Radar />
            <ambientLight intensity={0.5} />
        </Canvas>
    )
}

function Radar() {
    const sweepRef = useRef()
    const rings = [1, 2, 3]

    useFrame((state, delta) => {
        if (sweepRef.current) {
            sweepRef.current.rotation.z -= delta * 2
        }
    })

    return (
        <group>
            {/* Rings */}
            {rings.map((r) => (
                <mesh key={r}>
                    <ringGeometry args={[r * 0.8 - 0.02, r * 0.8, 64]} />
                    <meshBasicMaterial color="#ffffff" opacity={0.1} transparent />
                </mesh>
            ))}

            {/* Sweep line */}
            <group ref={sweepRef}>
                <mesh>
                    <planeGeometry args={[2.5, 0.02]} />
                    <meshBasicMaterial color="#ffffff" opacity={0.8} transparent />
                </mesh>
            </group>

            {/* Blips */}
            <mesh position={[1.2, 0.8, 0]}>
                <circleGeometry args={[0.1, 32]} />
                <meshBasicMaterial color="#ff4444" />
            </mesh>
            <mesh position={[-0.8, 1.5, 0]}>
                <circleGeometry args={[0.06, 32]} />
                <meshBasicMaterial color="#ffaa00" />
            </mesh>
        </group>
    )
}

const features = [
    {
        id: 'live-radar',
        title: 'Live Radar',
        description: 'Real-time tracking of near-Earth objects with live position updates from NASA JPL.',
        index: '001',
        size: 'large',
        hasRadar: true
    },
    {
        id: 'kafka',
        title: 'Event Stream',
        description: 'Kafka-powered event processing for instant hazard detection.',
        index: '002',
        size: 'small',
        tech: 'KAFKA'
    },
    {
        id: 'api',
        title: 'NASA NEO API',
        description: 'Direct integration with NASA Near Earth Object feed.',
        index: '003',
        size: 'small',
        tech: 'REST API'
    },
    {
        id: 'alerts',
        title: 'Instant Alerts',
        description: 'WebSocket-based real-time notifications for hazardous approaches.',
        index: '004',
        size: 'medium',
        tech: 'WEBSOCKET'
    },
    {
        id: 'spring',
        title: 'Spring Boot Backend',
        description: 'Production-grade REST API with JWT authentication.',
        index: '005',
        size: 'small',
        tech: 'JAVA'
    },
    {
        id: 'auth',
        title: 'Multi-tenant Auth',
        description: 'Organization-based access control with role permissions.',
        index: '006',
        size: 'small',
        tech: 'JWT'
    }
]

function FeatureCard({ feature, index }) {
    const ref = useRef(null)
    const isInView = useInView(ref, { once: true, margin: "-10%" })

    const sizeClasses = {
        large: 'col-span-12 md:col-span-8 row-span-2',
        medium: 'col-span-12 md:col-span-4 row-span-2',
        small: 'col-span-12 md:col-span-4 row-span-1'
    }

    return (
        <motion.div
            ref={ref}
            initial={{ opacity: 0, y: 40 }}
            animate={isInView ? { opacity: 1, y: 0 } : {}}
            transition={{ duration: 0.6, delay: index * 0.1 }}
            className={`${sizeClasses[feature.size]} group`}
        >
            <div
                className="h-full p-8 border border-white/10 bg-[#0a0a0a] 
                   transition-all duration-500 hover:border-white/30
                   flex flex-col"
                data-cursor-hover
            >
                {/* Header */}
                <div className="flex justify-between items-start mb-6">
                    <span className="text-caption text-white/30">/ {feature.index}</span>
                    {feature.tech && (
                        <span className="text-caption px-3 py-1 border border-white/20">
                            {feature.tech}
                        </span>
                    )}
                </div>

                {/* Radar Visualization */}
                {feature.hasRadar && (
                    <div className="flex-1 min-h-[200px] mb-6">
                        <RadarCanvas />
                    </div>
                )}

                {/* Content */}
                <div className={feature.hasRadar ? '' : 'mt-auto'}>
                    <h3 className="text-xl md:text-2xl font-medium mb-3 group-hover:text-white transition-colors">
                        {feature.title}
                    </h3>
                    <p className="text-body text-sm leading-relaxed">
                        {feature.description}
                    </p>
                </div>

                {/* Hover indicator */}
                <motion.div
                    className="mt-6 flex items-center gap-2 opacity-0 group-hover:opacity-100 transition-opacity"
                >
                    <span className="text-caption">Learn more</span>
                    <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1} d="M17 8l4 4m0 0l-4 4m4-4H3" />
                    </svg>
                </motion.div>
            </div>
        </motion.div>
    )
}

export default function BentoGrid() {
    return (
        <section className="relative py-32 px-8 md:px-16 lg:px-24 bg-black">
            {/* Section Header */}
            <motion.div
                initial={{ opacity: 0, y: 30 }}
                whileInView={{ opacity: 1, y: 0 }}
                transition={{ duration: 0.8 }}
                viewport={{ once: true }}
                className="mb-20"
            >
                <p className="text-caption mb-4">/ 003 — TECHNOLOGY</p>

                <div className="grid grid-cols-12 gap-8">
                    <div className="col-span-12 md:col-span-6">
                        <h2 className="heading-lg">Built for scale</h2>
                    </div>
                    <div className="col-span-12 md:col-span-4 md:col-start-9 flex items-end">
                        <p className="text-body">
                            A production-ready architecture designed for real-time data processing
                            and instant notification delivery.
                        </p>
                    </div>
                </div>
            </motion.div>

            {/* Grid */}
            <div className="grid grid-cols-12 gap-4 auto-rows-[minmax(180px,auto)]">
                {features.map((feature, index) => (
                    <FeatureCard key={feature.id} feature={feature} index={index} />
                ))}
            </div>

            {/* CTA */}
            <motion.div
                initial={{ opacity: 0 }}
                whileInView={{ opacity: 1 }}
                transition={{ duration: 1, delay: 0.5 }}
                viewport={{ once: true }}
                className="mt-20 text-center"
            >
                <button className="magnetic-button" data-cursor-hover>
                    <span>Explore Dashboard</span>
                </button>
            </motion.div>

            {/* Footer */}
            <div className="mt-32 pt-8 border-t border-white/10">
                <div className="flex flex-col md:flex-row justify-between items-start md:items-center gap-8">
                    <div>
                        <p className="text-2xl font-medium mb-2">NEOSS</p>
                        <p className="text-caption">Near Earth Object Surveillance System</p>
                    </div>

                    <div className="flex gap-8">
                        <p className="text-caption">Built with React · Spring Boot · Kafka</p>
                    </div>

                    <p className="text-caption text-white/30">© 2024</p>
                </div>
            </div>
        </section>
    )
}
