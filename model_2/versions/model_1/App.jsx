import { useState, useEffect } from 'react'
import './index.css'
import CustomCursor from './components/ui/CustomCursor'
import MilkyWayGate from './components/scenes/MilkyWayGate'
import HeroSection from './components/sections/HeroSection'
import QuotesSection from './components/sections/QuotesSection'
import BentoGrid from './components/sections/BentoGrid'

function App() {
  const [started, setStarted] = useState(false)
  const [warpComplete, setWarpComplete] = useState(false)
  const [isMobile, setIsMobile] = useState(false)

  useEffect(() => {
    // Check if mobile
    const checkMobile = () => {
      setIsMobile(window.innerWidth < 768 || 'ontouchstart' in window)
    }
    checkMobile()
    window.addEventListener('resize', checkMobile)
    return () => window.removeEventListener('resize', checkMobile)
  }, [])

  const handleEnter = () => {
    setStarted(true)
    // After warp animation completes, show content
    setTimeout(() => setWarpComplete(true), 1500)
  }

  return (
    <div className="relative bg-black min-h-screen">
      {/* Custom Cursor (desktop only) */}
      {!isMobile && <CustomCursor />}

      {/* Noise Overlay */}
      <div className="noise-overlay" />

      {/* Phase 1: Milky Way Gate */}
      <MilkyWayGate
        started={started}
        onEnter={handleEnter}
        warpComplete={warpComplete}
      />

      {/* Phases 2-4: Main Content */}
      {warpComplete && (
        <main className="relative z-10">
          <HeroSection />
          <QuotesSection />
          <BentoGrid />
        </main>
      )}
    </div>
  )
}

export default App
