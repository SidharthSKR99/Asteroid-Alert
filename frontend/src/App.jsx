import { useState, useEffect } from 'react'
import { Routes, Route } from 'react-router-dom'
import { Canvas } from '@react-three/fiber'
import { EffectComposer, Bloom, ChromaticAberration } from '@react-three/postprocessing'
import './index.css'
import ShootingStarCursor from './components/effects/ShootingStarCursor'

// Pages
import LandingPage from './pages/LandingPage'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import DashboardPage from './pages/DashboardPage'
import PrivateRoute from './components/auth/PrivateRoute'

function App() {
  const [isMobile, setIsMobile] = useState(false)

  useEffect(() => {
    const checkMobile = () => {
      setIsMobile(window.innerWidth < 768 || 'ontouchstart' in window)
    }
    checkMobile()
    window.addEventListener('resize', checkMobile)
    return () => window.removeEventListener('resize', checkMobile)
  }, [])

  return (
    <div className="relative bg-black min-h-screen text-white">
      {/* Custom 3D Cursor (Persistent across all routes) */}
      {!isMobile && (
        <div className="fixed inset-0 z-[9999] pointer-events-none">
          <Canvas
            eventSource={document.body}
            style={{ pointerEvents: 'none' }}
            gl={{ alpha: true, antialias: false, stencil: false, depth: false }}
            camera={{ position: [0, 0, 10], fov: 75 }}
            dpr={1}
          >
            <ShootingStarCursor />
            <EffectComposer disableNormalPass>
              <Bloom luminanceThreshold={1} intensity={2} radius={0.5} mipmapBlur />
              <ChromaticAberration offset={[0.002, 0.002]} />
            </EffectComposer>
          </Canvas>
        </div>
      )}

      {/* Noise Overlay (Cinematic Grain) */}
      <div className="noise-overlay" />

      {/* Main Content Router */}
      <Routes>
        <Route path="/" element={<LandingPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />

        {/* Protected Routes */}
        <Route
          path="/dashboard/*"
          element={
            <PrivateRoute>
              <DashboardPage />
            </PrivateRoute>
          }
        />
      </Routes>
    </div>
  )
}

export default App
