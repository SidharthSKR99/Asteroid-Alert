import { useState, useEffect } from 'react'
import MilkyWayGate from '../components/scenes/MilkyWayGate'
import HeroSection from '../components/sections/HeroSection'
import QuotesSection from '../components/sections/QuotesSection'
import BentoGrid from '../components/sections/BentoGrid'

export default function LandingPage() {
    const [started, setStarted] = useState(false)
    const [warpComplete, setWarpComplete] = useState(false)

    const handleEnter = () => {
        setStarted(true)
        // After warp animation completes, show content
        setTimeout(() => setWarpComplete(true), 1500)
    }

    return (
        <>
            <MilkyWayGate
                started={started}
                onEnter={handleEnter}
                warpComplete={warpComplete}
            />

            {warpComplete && (
                <main className="relative z-10">
                    <div className="absolute top-0 right-0 p-8 z-50">
                        <a href="/login" className="magnetic-button" data-cursor-hover>
                            <span>Login</span>
                        </a>
                    </div>
                    <HeroSection />
                    <QuotesSection />
                    <BentoGrid />
                </main>
            )}
        </>
    )
}
