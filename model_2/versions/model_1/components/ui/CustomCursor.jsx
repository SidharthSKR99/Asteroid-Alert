import { useEffect, useRef } from 'react'
import { motion, useMotionValue, useSpring } from 'framer-motion'

export default function CustomCursor() {
    const cursorX = useMotionValue(-100)
    const cursorY = useMotionValue(-100)

    const springConfig = { damping: 25, stiffness: 700 }
    const cursorXSpring = useSpring(cursorX, springConfig)
    const cursorYSpring = useSpring(cursorY, springConfig)

    const dotRef = useRef(null)
    const ringRef = useRef(null)

    useEffect(() => {
        const moveCursor = (e) => {
            cursorX.set(e.clientX)
            cursorY.set(e.clientY)
        }

        const handleMouseEnter = () => {
            if (ringRef.current) {
                ringRef.current.style.transform = 'scale(2)'
                ringRef.current.style.borderColor = 'rgba(255,255,255,0.8)'
            }
        }

        const handleMouseLeave = () => {
            if (ringRef.current) {
                ringRef.current.style.transform = 'scale(1)'
                ringRef.current.style.borderColor = 'rgba(255,255,255,0.3)'
            }
        }

        window.addEventListener('mousemove', moveCursor)

        // Add hover effects to interactive elements
        const interactiveElements = document.querySelectorAll('a, button, [data-cursor-hover]')
        interactiveElements.forEach(el => {
            el.addEventListener('mouseenter', handleMouseEnter)
            el.addEventListener('mouseleave', handleMouseLeave)
        })

        return () => {
            window.removeEventListener('mousemove', moveCursor)
            interactiveElements.forEach(el => {
                el.removeEventListener('mouseenter', handleMouseEnter)
                el.removeEventListener('mouseleave', handleMouseLeave)
            })
        }
    }, [cursorX, cursorY])

    return (
        <>
            {/* Cursor Dot */}
            <motion.div
                ref={dotRef}
                className="fixed top-0 left-0 w-2 h-2 bg-white rounded-full pointer-events-none z-[10000] mix-blend-difference"
                style={{
                    x: cursorXSpring,
                    y: cursorYSpring,
                    translateX: '-50%',
                    translateY: '-50%',
                }}
            />

            {/* Cursor Ring */}
            <motion.div
                ref={ringRef}
                className="fixed top-0 left-0 w-10 h-10 border border-white/30 rounded-full pointer-events-none z-[9999] transition-transform duration-300"
                style={{
                    x: cursorXSpring,
                    y: cursorYSpring,
                    translateX: '-50%',
                    translateY: '-50%',
                }}
            />
        </>
    )
}
