import { useState } from 'react';
import Sidebar from './Sidebar';

export default function DashboardLayout({ children }) {
    const [sidebarOpen, setSidebarOpen] = useState(true);

    return (
        <div className="min-h-screen bg-black text-white font-mono selection:bg-cyan-500 selection:text-black">
            {/* Background Texture (Subtle Grid) */}
            <div className="fixed inset-0 z-0 bg-[linear-gradient(rgba(255,255,255,0.03)_1px,transparent_1px),linear-gradient(90deg,rgba(255,255,255,0.03)_1px,transparent_1px)] bg-[size:50px_50px] pointer-events-none" />

            <Sidebar isOpen={sidebarOpen} onToggle={() => setSidebarOpen(prev => !prev)} />

            <main className={`relative z-10 min-h-screen transition-all duration-300 ease-in-out ${sidebarOpen ? 'ml-64' : 'ml-0'}`}>
                {/* Top Bar */}
                <div className="h-16 border-b border-white/5 flex items-center justify-between px-8 bg-black/50 backdrop-blur-md sticky top-0 z-40">
                    {/* Toggle button when sidebar is hidden */}
                    <div className="flex items-center gap-4">
                        {!sidebarOpen && (
                            <button
                                onClick={() => setSidebarOpen(true)}
                                className="w-8 h-8 flex items-center justify-center rounded border border-white/10 hover:bg-white/5 hover:border-cyan-500/30 transition-all duration-200 text-gray-400 hover:text-cyan-400"
                                title="Open Navigation"
                            >
                                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                                    <path d="M3 12h18M3 6h18M3 18h18" />
                                </svg>
                            </button>
                        )}
                        <div className="text-[10px] text-gray-500 tracking-[0.2em]">ORBITAL SURVEILLANCE FEED // LIVE</div>
                    </div>
                    <div className="flex gap-4 text-[10px] tracking-wider">
                        <span className="text-green-500">● SYSTEM NOMINAL</span>
                        <span className="text-cyan-500">● DATA STREAM: CONNECTED</span>
                    </div>
                </div>

                {/* Content Area */}
                <div className="p-8">
                    {children}
                </div>
            </main>
        </div>
    );
}
