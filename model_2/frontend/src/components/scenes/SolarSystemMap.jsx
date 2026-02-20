import { useState, useEffect, useMemo } from 'react';
import { fetchAsteroids } from '../../api/asteroidApi';

const RISK_COLORS = {
    CRITICAL: '#ef4444',
    HIGH: '#f97316',
    MEDIUM: '#eab308',
    LOW: '#06b6d4',
    MINIMAL: '#4b5563',
};

// Generate deterministic star positions once
const STARS = Array.from({ length: 120 }, (_, i) => ({
    cx: ((i * 7919 + 104729) % 500),
    cy: ((i * 6271 + 73867) % 500),
    r: (i % 5 === 0) ? 0.8 : 0.4,
    opacity: 0.15 + (i % 7) * 0.05,
    twinkle: (i % 8 === 0),
}));

export default function SolarSystemMap() {
    const [asteroids, setAsteroids] = useState([]);
    const [hoveredId, setHoveredId] = useState(null);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        const loadData = async () => {
            try {
                const data = await fetchAsteroids();
                setAsteroids(data);
            } catch (err) {
                console.error("Failed to load map data", err);
            } finally {
                setLoading(false);
            }
        };
        loadData();
    }, []);

    // Map asteroids to radar coordinates
    const mappedAsteroids = useMemo(() => {
        return asteroids.map((ast, i) => {
            const distKm = ast.missDistanceKm ? parseFloat(ast.missDistanceKm) : 5_000_000;
            const maxDist = 75_000_000;
            const normalizedDist = Math.min(distKm / maxDist, 1);
            const radius = 40 + normalizedDist * 200;

            const hash = (ast.neoReferenceId || String(i)).split('').reduce((a, c) => a + c.charCodeAt(0), 0);
            const angle = (hash * 137.508) * (Math.PI / 180);

            return {
                ...ast,
                cx: 250 + radius * Math.cos(angle),
                cy: 250 + radius * Math.sin(angle),
                r: Math.max(2, Math.min(8, (ast.estimatedDiameterMaxKm || 0.1) * 6)),
                color: RISK_COLORS[ast.riskLevel] || RISK_COLORS.MINIMAL,
                distKm,
            };
        });
    }, [asteroids]);

    const hovered = mappedAsteroids.find(a => a.id === hoveredId);

    // Count by risk level for the summary strip
    const riskCounts = useMemo(() => {
        const counts = { CRITICAL: 0, HIGH: 0, MEDIUM: 0, LOW: 0, MINIMAL: 0 };
        asteroids.forEach(a => { counts[a.riskLevel] = (counts[a.riskLevel] || 0) + 1; });
        return counts;
    }, [asteroids]);

    if (loading) return (
        <div className="flex items-center justify-center h-full bg-black/40 rounded-lg border border-white/10">
            <div className="flex flex-col items-center gap-3">
                <div className="w-8 h-8 border border-cyan-500/30 border-t-cyan-400 rounded-full animate-spin" />
                <div className="text-cyan-500 animate-pulse text-xs tracking-widest uppercase">Scanning Orbital Grid...</div>
            </div>
        </div>
    );

    return (
        <div className="relative w-full h-full bg-black/40 rounded-lg border border-white/10 overflow-hidden">
            {/* CSS Animations */}
            <style>{`
                @keyframes radarSweep { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
                @keyframes subtlePulse { 0%, 100% { opacity: 0.6; } 50% { opacity: 0.9; } }
                @keyframes scanLine { 0% { transform: translateY(-100%); } 100% { transform: translateY(100%); } }
                @keyframes twinkle { 0%, 100% { opacity: 0.2; } 50% { opacity: 0.7; } }
                .radar-sweep { animation: radarSweep 12s linear infinite; transform-origin: 250px 250px; }
                .scan-line { animation: scanLine 8s linear infinite; }
            `}</style>

            {/* Scan line effect */}
            <div className="absolute inset-0 pointer-events-none z-[1] overflow-hidden opacity-[0.03]">
                <div className="scan-line w-full h-[2px] bg-gradient-to-r from-transparent via-cyan-400 to-transparent" />
            </div>

            {/* Corner decorations */}
            <div className="absolute top-0 left-0 w-12 h-12 border-l border-t border-cyan-500/20 pointer-events-none z-10" />
            <div className="absolute top-0 right-0 w-12 h-12 border-r border-t border-cyan-500/20 pointer-events-none z-10" />
            <div className="absolute bottom-0 left-0 w-12 h-12 border-l border-b border-cyan-500/20 pointer-events-none z-10" />
            <div className="absolute bottom-0 right-0 w-12 h-12 border-r border-b border-cyan-500/20 pointer-events-none z-10" />

            {/* Header */}
            <div className="absolute top-4 left-5 z-10 pointer-events-none">
                <div className="flex items-center gap-2 mb-1">
                    <div className="w-1.5 h-1.5 rounded-full bg-cyan-400 shadow-[0_0_6px_rgba(34,211,238,0.6)]" />
                    <div className="text-[10px] tracking-[0.3em] text-cyan-500/80 uppercase">Proximity Radar</div>
                </div>
                <div className="text-lg font-light text-white/90 tracking-[0.15em]">NEAR-EARTH OBJECT MAP</div>
                <div className="text-[9px] text-gray-600 mt-1 flex items-center gap-3">
                    <span>{asteroids.length} objects tracked</span>
                    <span className="text-gray-700">•</span>
                    <span>Risk-coded overlay</span>
                </div>
            </div>

            {/* Legend */}
            <div className="absolute top-4 right-5 z-10 space-y-1.5">
                {Object.entries(RISK_COLORS).map(([level, color]) => (
                    <div key={level} className="flex items-center gap-2 text-[9px] tracking-widest uppercase">
                        <span className="w-1.5 h-1.5 rounded-full" style={{ backgroundColor: color, boxShadow: `0 0 4px ${color}60` }} />
                        <span className="text-gray-500" style={{ color: color + 'aa' }}>{level}</span>
                    </div>
                ))}
            </div>

            {/* Risk summary strip at bottom */}
            <div className="absolute bottom-4 left-5 right-5 z-10 pointer-events-none">
                <div className="flex items-center gap-3">
                    {/* Distance labels */}
                    <div className="text-[7px] text-gray-700 space-y-0 leading-relaxed font-mono">
                        <div>R1: 7.5M km</div>
                        <div>R2: 25M km</div>
                        <div>R3: 50M km</div>
                        <div>R4: 75M km</div>
                    </div>

                    <div className="flex-1" />

                    {/* Risk count pills */}
                    <div className="flex items-center gap-1.5">
                        {Object.entries(riskCounts).filter(([, v]) => v > 0).map(([level, count]) => (
                            <div key={level}
                                className="flex items-center gap-1 px-1.5 py-0.5 rounded text-[8px] font-mono"
                                style={{ color: RISK_COLORS[level], backgroundColor: RISK_COLORS[level] + '10', border: `1px solid ${RISK_COLORS[level]}20` }}>
                                <span className="w-1 h-1 rounded-full" style={{ backgroundColor: RISK_COLORS[level] }} />
                                {count}
                            </div>
                        ))}
                    </div>
                </div>
            </div>

            {/* SVG Radar */}
            <svg viewBox="0 0 500 500" className="w-full h-full" style={{ minHeight: '400px' }}>
                <defs>
                    <radialGradient id="earthGlow" cx="50%" cy="50%">
                        <stop offset="0%" stopColor="#06b6d4" stopOpacity="0.25" />
                        <stop offset="40%" stopColor="#0e7490" stopOpacity="0.08" />
                        <stop offset="100%" stopColor="#06b6d4" stopOpacity="0" />
                    </radialGradient>
                    <radialGradient id="earthCore" cx="40%" cy="35%">
                        <stop offset="0%" stopColor="#67e8f9" />
                        <stop offset="40%" stopColor="#2563eb" />
                        <stop offset="100%" stopColor="#1e3a5f" />
                    </radialGradient>
                    <linearGradient id="sweepGrad">
                        <stop offset="0%" stopColor="#06b6d4" stopOpacity="0.12" />
                        <stop offset="50%" stopColor="#06b6d4" stopOpacity="0.02" />
                        <stop offset="100%" stopColor="transparent" stopOpacity="0" />
                    </linearGradient>
                    <filter id="glow">
                        <feGaussianBlur stdDeviation="2" result="blur" />
                        <feMerge>
                            <feMergeNode in="blur" />
                            <feMergeNode in="SourceGraphic" />
                        </feMerge>
                    </filter>
                    <filter id="softGlow">
                        <feGaussianBlur stdDeviation="4" result="blur" />
                        <feMerge>
                            <feMergeNode in="blur" />
                            <feMergeNode in="SourceGraphic" />
                        </feMerge>
                    </filter>
                </defs>

                {/* Star field */}
                {STARS.map((star, i) => (
                    <circle key={`star-${i}`} cx={star.cx} cy={star.cy} r={star.r}
                        fill="white" opacity={star.opacity}>
                        {star.twinkle && (
                            <animate attributeName="opacity"
                                values={`${star.opacity};${star.opacity + 0.3};${star.opacity}`}
                                dur={`${3 + (i % 4)}s`} repeatCount="indefinite" />
                        )}
                    </circle>
                ))}

                {/* Background grid lines */}
                {[0, 45, 90, 135].map(angle => (
                    <line key={angle}
                        x1={250 + 240 * Math.cos(angle * Math.PI / 180)}
                        y1={250 + 240 * Math.sin(angle * Math.PI / 180)}
                        x2={250 - 240 * Math.cos(angle * Math.PI / 180)}
                        y2={250 - 240 * Math.sin(angle * Math.PI / 180)}
                        stroke="#0e3340" strokeWidth="0.3" strokeDasharray="2,8"
                        opacity="0.5"
                    />
                ))}

                {/* Concentric distance rings */}
                {[60, 120, 180, 240].map((r, i) => (
                    <circle key={r} cx="250" cy="250" r={r}
                        fill="none" stroke="#0e3340" strokeWidth="0.4"
                        strokeDasharray={i === 0 ? "none" : "3,8"}
                        opacity={0.4 + i * 0.08}
                    />
                ))}

                {/* Radar sweep */}
                <g className="radar-sweep">
                    <path
                        d={`M 250 250 L ${250 + 240} 250 A 240 240 0 0 0 ${250 + 240 * Math.cos(-30 * Math.PI / 180)} ${250 + 240 * Math.sin(-30 * Math.PI / 180)} Z`}
                        fill="url(#sweepGrad)"
                        opacity="0.5"
                    />
                    <line x1="250" y1="250" x2={250 + 240} y2="250"
                        stroke="#06b6d4" strokeWidth="0.4" opacity="0.3"
                    />
                </g>

                {/* Earth glow */}
                <circle cx="250" cy="250" r="35" fill="url(#earthGlow)" filter="url(#softGlow)" />

                {/* Earth orbit ring */}
                <circle cx="250" cy="250" r="14" fill="none" stroke="#3b82f6" strokeWidth="0.3" opacity="0.2">
                    <animate attributeName="r" values="14;16;14" dur="4s" repeatCount="indefinite" />
                    <animate attributeName="opacity" values="0.2;0.1;0.2" dur="4s" repeatCount="indefinite" />
                </circle>

                {/* Earth */}
                <circle cx="250" cy="250" r="8" fill="url(#earthCore)" filter="url(#glow)">
                    <animate attributeName="r" values="8;8.3;8" dur="4s" repeatCount="indefinite" />
                </circle>
                {/* Earth highlight */}
                <circle cx="248" cy="248" r="2.5" fill="white" opacity="0.15" />

                <text x="250" y="268" textAnchor="middle" fill="#60a5fa" fontSize="6"
                    fontFamily="monospace" letterSpacing="2" opacity="0.7">EARTH</text>

                {/* Threat lines from Earth to critical/high asteroids */}
                {mappedAsteroids.filter(a => a.riskLevel === 'CRITICAL' || a.riskLevel === 'HIGH').map(ast => (
                    <line key={`line-${ast.id}`}
                        x1="250" y1="250" x2={ast.cx} y2={ast.cy}
                        stroke={ast.color} strokeWidth="0.3" opacity="0.08"
                        strokeDasharray="4,8"
                    />
                ))}

                {/* Asteroid dots */}
                {mappedAsteroids.map(ast => (
                    <g key={ast.id}
                        onMouseEnter={() => setHoveredId(ast.id)}
                        onMouseLeave={() => setHoveredId(null)}
                        style={{ cursor: 'pointer' }}
                    >
                        {/* Outer glow for critical */}
                        {ast.riskLevel === 'CRITICAL' && (
                            <circle cx={ast.cx} cy={ast.cy} r={ast.r + 4} fill="none"
                                stroke={ast.color} strokeWidth="0.5" opacity="0.3">
                                <animate attributeName="r" values={`${ast.r + 3};${ast.r + 7};${ast.r + 3}`} dur="2.5s" repeatCount="indefinite" />
                                <animate attributeName="opacity" values="0.3;0.08;0.3" dur="2.5s" repeatCount="indefinite" />
                            </circle>
                        )}

                        {/* Secondary glow for high */}
                        {ast.riskLevel === 'HIGH' && (
                            <circle cx={ast.cx} cy={ast.cy} r={ast.r + 3} fill="none"
                                stroke={ast.color} strokeWidth="0.4" opacity="0.2">
                                <animate attributeName="r" values={`${ast.r + 2};${ast.r + 5};${ast.r + 2}`} dur="3s" repeatCount="indefinite" />
                                <animate attributeName="opacity" values="0.2;0.05;0.2" dur="3s" repeatCount="indefinite" />
                            </circle>
                        )}

                        {/* The dot */}
                        <circle cx={ast.cx} cy={ast.cy} r={hoveredId === ast.id ? ast.r + 2 : ast.r}
                            fill={ast.color} opacity={hoveredId === ast.id ? 1 : 0.8}
                            filter={hoveredId === ast.id ? 'url(#glow)' : undefined}
                            style={{ transition: 'all 0.2s ease-out' }}
                        />

                        {/* Label on hover */}
                        {hoveredId === ast.id && (
                            <>
                                {/* Connector line */}
                                <line x1={ast.cx} y1={ast.cy - ast.r - 3} x2={ast.cx} y2={ast.cy - ast.r - 14}
                                    stroke={ast.color} strokeWidth="0.5" opacity="0.5" />

                                {/* Tooltip background */}
                                <rect x={ast.cx - 55} y={ast.cy - ast.r - 40} width="110" height="24"
                                    rx="3" fill="rgba(0,0,0,0.9)" stroke={ast.color} strokeWidth="0.5" opacity="0.95" />

                                {/* Name text */}
                                <text x={ast.cx} y={ast.cy - ast.r - 27} textAnchor="middle"
                                    fill="white" fontSize="6" fontFamily="monospace" fontWeight="bold"
                                    letterSpacing="0.5">
                                    {ast.name?.replace(/[()]/g, '')}
                                </text>

                                {/* Info text */}
                                <text x={ast.cx} y={ast.cy - ast.r - 19} textAnchor="middle"
                                    fill={ast.color} fontSize="5" fontFamily="monospace" opacity="0.9">
                                    {ast.riskLevel || 'MINIMAL'} • {parseFloat(ast.missDistanceKm || 0).toLocaleString()} km
                                </text>
                            </>
                        )}
                    </g>
                ))}
            </svg>

            {/* Hover detail panel */}
            {hovered && (
                <div className="absolute bottom-14 right-5 z-10 min-w-[200px] pointer-events-none"
                    style={{ animation: 'fadeIn 0.15s ease-out' }}>
                    <style>{`@keyframes fadeIn { from { opacity: 0; transform: translateY(4px); } to { opacity: 1; transform: translateY(0); } }`}</style>
                    <div className="bg-black/95 backdrop-blur-sm rounded-lg p-3 border border-white/10"
                        style={{ borderColor: hovered.color + '40', boxShadow: `0 0 20px ${hovered.color}08` }}>
                        <div className="flex items-center justify-between mb-2">
                            <div className="text-xs font-bold text-white tracking-wide">{hovered.name?.replace(/[()]/g, '')}</div>
                            <div className="text-[9px] px-1.5 py-0.5 rounded font-mono font-bold"
                                style={{ color: hovered.color, backgroundColor: hovered.color + '15', border: `1px solid ${hovered.color}30` }}>
                                {hovered.riskLevel || 'N/A'}
                            </div>
                        </div>
                        <div className="grid grid-cols-2 gap-x-4 gap-y-1.5 text-[9px]">
                            <div>
                                <span className="text-gray-600 block uppercase tracking-wider text-[7px]">Risk Score</span>
                                <span className="font-bold font-mono" style={{ color: hovered.color }}>{hovered.riskScore || 0}<span className="text-gray-600">/100</span></span>
                            </div>
                            <div>
                                <span className="text-gray-600 block uppercase tracking-wider text-[7px]">Distance</span>
                                <span className="text-gray-300 font-mono">{parseFloat(hovered.missDistanceKm || 0).toLocaleString()} km</span>
                            </div>
                            <div>
                                <span className="text-gray-600 block uppercase tracking-wider text-[7px]">Velocity</span>
                                <span className="text-gray-300 font-mono">{parseFloat(hovered.relativeVelocityKph || 0).toLocaleString()} km/h</span>
                            </div>
                            <div>
                                <span className="text-gray-600 block uppercase tracking-wider text-[7px]">Diameter</span>
                                <span className="text-gray-300 font-mono">{hovered.estimatedDiameterMaxKm?.toFixed(3) || '—'} km</span>
                            </div>
                        </div>
                        {/* Mini risk bar */}
                        <div className="mt-2 h-1 bg-white/5 rounded-full overflow-hidden">
                            <div className="h-full rounded-full transition-all duration-500"
                                style={{ width: `${hovered.riskScore || 0}%`, backgroundColor: hovered.color, boxShadow: `0 0 6px ${hovered.color}40` }} />
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}
