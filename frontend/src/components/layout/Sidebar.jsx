import { Link, useLocation } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';

export default function Sidebar({ isOpen, onToggle }) {
    const location = useLocation();
    const { logout } = useAuth();

    const isActive = (path) => location.pathname === path;

    const navItems = [
        { name: 'OVERVIEW', path: '/dashboard', icon: '⊞' },
        { name: 'SOLAR MAP', path: '/dashboard/map', icon: '⚛' },
        { name: 'HAZARDS', path: '/dashboard/hazards', icon: '⚠' },
        { name: 'THREAT SCORES', path: '/dashboard/threats', icon: '◉' },
        { name: 'ALERTS', path: '/dashboard/alerts', icon: '⚡' },
    ];

    return (
        <aside className={`fixed left-0 top-0 h-full w-64 bg-black/80 backdrop-blur-xl border-r border-white/10 z-50 flex flex-col transition-transform duration-300 ease-in-out ${isOpen ? 'translate-x-0' : '-translate-x-full'}`}>
            {/* Header */}
            <div className="p-8 border-b border-white/10 flex items-center justify-between">
                <div>
                    <h1 className="text-xl font-light tracking-[0.2em] text-cyan-400">NEOSS<span className="text-white">_OS</span></h1>
                    <div className="text-[10px] text-gray-500 mt-1 tracking-widest">V.4.2.0 • ONLINE</div>
                </div>
                {/* Collapse button */}
                <button
                    onClick={onToggle}
                    className="w-7 h-7 flex items-center justify-center rounded border border-white/10 hover:bg-white/10 hover:border-cyan-500/40 transition-all duration-200 text-gray-500 hover:text-cyan-400"
                    title="Close Navigation"
                >
                    <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5">
                        <path d="M15 18l-6-6 6-6" />
                    </svg>
                </button>
            </div>

            {/* Navigation */}
            <nav className="flex-1 py-8">
                <ul className="space-y-2">
                    {navItems.map((item) => (
                        <li key={item.path}>
                            <Link
                                to={item.path}
                                className={`flex items-center gap-4 px-8 py-4 text-xs font-bold tracking-widest transition-all duration-300 relative group ${isActive(item.path) ? 'text-cyan-400 bg-white/5' : 'text-gray-400 hover:text-white hover:bg-white/5'}`}
                            >
                                {/* Active Indicator Line */}
                                {isActive(item.path) && (
                                    <div className="absolute left-0 top-0 bottom-0 w-1 bg-cyan-400 shadow-[0_0_10px_rgba(0,255,255,0.5)]" />
                                )}

                                <span className="text-lg opacity-80">{item.icon}</span>
                                <span>{item.name}</span>

                                {/* Hover Glow */}
                                <div className="absolute inset-0 bg-gradient-to-r from-cyan-400/10 to-transparent opacity-0 group-hover:opacity-100 transition-opacity" />
                            </Link>
                        </li>
                    ))}
                </ul>
            </nav>

            {/* Footer / User */}
            <div className="p-8 border-t border-white/10 space-y-4">
                <div className="flex items-center gap-3">
                    <div className="w-8 h-8 rounded-full bg-gradient-to-tr from-cyan-500 to-blue-600 border border-white/20" />
                    <div>
                        <div className="text-xs text-white font-bold tracking-wider">OFFICER</div>
                        <div className="text-[10px] text-cyan-500 tracking-widest">LEVEL 1 ACCESS</div>
                    </div>
                </div>
                <button
                    onClick={logout}
                    className="w-full py-3 border border-red-500/30 text-red-400 text-[10px] tracking-[0.2em] hover:bg-red-500/10 transition-colors uppercase"
                >
                    Terminate Session
                </button>
            </div>
        </aside>
    );
}
