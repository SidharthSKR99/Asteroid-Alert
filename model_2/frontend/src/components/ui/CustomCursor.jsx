import { useEffect, useState } from 'react'
import { motion } from 'framer-motion'

export default function CustomCursor({ isHazardous = false }) {
    // This array stores the history of mouse positions for the trail
    const [trail, setTrail] = useState(new Array(8).fill({ x: 0, y: 0 }))

    useEffect(() => {
        const handleMouseMove = (e) => {
            const { clientX, clientY } = e
            // Shift the trail positions
            setTrail(prev => [
                { x: clientX, y: clientY },
                ...prev.slice(0, prev.length - 1)
            ])
        }

        window.addEventListener('mousemove', handleMouseMove)
        return () => window.removeEventListener('mousemove', handleMouseMove)
    }, [])

    return (
        <>
            {/* SVG Filter for the "Luminous/Gooey" effect */}
            <svg className="hidden">
                <defs>
                    <filter id="goo">
                        <feGaussianBlur in="SourceGraphic" stdDeviation="6" result="blur" />
                        <feColorMatrix in="blur" mode="matrix" values="1 0 0 0 0  0 1 0 0 0  0 0 1 0 0  0 0 0 18 -7" result="goo" />
                    </filter>
                </defs>
            </svg>

            <div className="fixed inset-0 pointer-events-none z-[99999] filter" style={{ filter: 'url(#goo)' }}>
                {trail.map((pos, index) => (
                    <motion.div
                        key={index}
                        className="absolute rounded-full"
                        initial={false}
                        animate={{ x: pos.x, y: pos.y }}
                        transition={{
                            type: "spring",
                            damping: 20 + index * 5, // Each segment is slightly lazier
                            stiffness: 200 - index * 10,
                            mass: 0.5
                        }}
                        style={{
                            width: `${24 - index * 2.5}px`, // Tapering size
                            height: `${24 - index * 2.5}px`,
                            backgroundColor: isHazardous ? '#ff4d4d' : '#00f2ff', // Dynamic color
                            opacity: 1 - index * 0.12, // Fade out tail
                            boxShadow: isHazardous ? '0 0 20px #ff4d4d' : '0 0 20px #00f2ff', // Glow
                            marginLeft: '-12px', // Center alignment fix
                            marginTop: '-12px',
                        }}
                    />
                ))}
            </div>
        </>
    )
}
