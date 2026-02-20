import { useEffect, useCallback, useState } from 'react';
import client from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import socketService from '../../api/socketService';
import useAsteroidStore from '../../store/useAsteroidStore';

const RISK_COLORS = {
    CRITICAL: { bg: 'rgba(239, 68, 68, 0.12)', border: '#ef4444', text: '#fca5a5', bar: '#ef4444' },
    HIGH: { bg: 'rgba(249, 115, 22, 0.12)', border: '#f97316', text: '#fdba74', bar: '#f97316' },
    MEDIUM: { bg: 'rgba(234, 179, 8, 0.10)', border: '#eab308', text: '#fde047', bar: '#eab308' },
    LOW: { bg: 'rgba(6, 182, 212, 0.08)', border: '#06b6d4', text: '#67e8f9', bar: '#06b6d4' },
    MINIMAL: { bg: 'rgba(107, 114, 128, 0.08)', border: '#4b5563', text: '#9ca3af', bar: '#6b7280' },
};

export default function ThreatPanel() {
    const { user } = useAuth();

    // Zustand Store
    const threats = useAsteroidStore((state) => state.threats);
    const loading = useAsteroidStore((state) => state.loading);
    const selectedId = useAsteroidStore((state) => state.selectedId);
    const setThreats = useAsteroidStore((state) => state.setThreats);
    const setLoading = useAsteroidStore((state) => state.setLoading);
    const setSelectedId = useAsteroidStore((state) => state.setSelectedId);
    const updateThreat = useAsteroidStore((state) => state.updateThreat);

    // Local state for detail view (keep local as it's UI transient)
    const [detail, setDetail] = useState(null);

    useEffect(() => {
        let cancelled = false;

        // Initial Fetch
        setLoading(true);
        client.get('/threat/scores').then(res => {
            if (!cancelled) setThreats(res.data);
        }).catch(console.error)
            .finally(() => { if (!cancelled) setLoading(false); });

        // WebSocket Subscription – org-scoped
        const threatTopic = user?.organizationId
            ? `/topic/org/${user.organizationId}/threat-scores`
            : '/topic/asteroids';
        socketService.subscribe(threatTopic, (message) => {
            updateThreat(message);
        });

        return () => { cancelled = true; };
    }, [user, setThreats, setLoading, updateThreat]);

    const handleSelect = useCallback((id) => {
        if (selectedId === id) {
            setSelectedId(null);
            setDetail(null);
            return;
        }
        setSelectedId(id);
        setDetail(null);
        // Fire and forget — don't block UI
        client.get(`/threat/score/${id}`)
            .then(res => setDetail(res.data))
            .catch(() => setDetail(null));
    }, [selectedId, setSelectedId]);

    if (loading) return (
        <div className="flex items-center justify-center h-full">
            <div className="text-cyan-500 animate-pulse text-xs tracking-widest uppercase">Initializing ML Threat Analysis...</div>
        </div>
    );

    const counts = { CRITICAL: 0, HIGH: 0, MEDIUM: 0, LOW: 0, MINIMAL: 0 };
    threats.forEach(t => { counts[t.riskLevel] = (counts[t.riskLevel] || 0) + 1; });

    return (
        <div className="bg-white/5 rounded-lg border border-white/10 overflow-hidden flex flex-col h-full">
            {/* Header */}
            <div className="p-4 border-b border-white/10 flex-shrink-0">
                <div className="flex justify-between items-center mb-3">
                    <div>
                        <h2 className="text-lg font-light text-white tracking-[0.15em]">THREAT ANALYSIS</h2>
                        <div className="text-[9px] text-gray-500 mt-0.5 uppercase tracking-widest">ML Risk Classification • scikit-learn</div>
                    </div>
                    <div className="text-2xl text-cyan-400 font-mono">{threats.length}</div>
                </div>
                <div className="flex gap-1.5 flex-wrap">
                    {Object.entries(counts).filter(([, v]) => v > 0).map(([level, count]) => (
                        <div key={level} className="flex items-center gap-1 px-1.5 py-0.5 rounded border text-[9px] uppercase tracking-wider"
                            style={{ borderColor: RISK_COLORS[level]?.border + '30', backgroundColor: RISK_COLORS[level]?.bg, color: RISK_COLORS[level]?.text }}>
                            <span className="w-1.5 h-1.5 rounded-full" style={{ backgroundColor: RISK_COLORS[level]?.border }} />
                            {count} {level}
                        </div>
                    ))}
                </div>
            </div>

            {/* Threat list */}
            <div className="flex-1 overflow-y-auto custom-scrollbar">
                <table className="w-full border-collapse">
                    <thead className="bg-white/5 sticky top-0 z-10">
                        <tr>
                            <th className="text-left p-3 text-[9px] uppercase tracking-widest text-gray-500 font-medium border-b border-white/10 w-[30%]">Name</th>
                            <th className="text-left p-3 text-[9px] uppercase tracking-widest text-gray-500 font-medium border-b border-white/10 w-[35%]">Risk Score</th>
                            <th className="text-left p-3 text-[9px] uppercase tracking-widest text-gray-500 font-medium border-b border-white/10">Level</th>
                            <th className="text-right p-3 text-[9px] uppercase tracking-widest text-gray-500 font-medium border-b border-white/10">Miss Dist (km)</th>
                            <th className="text-right p-3 text-[9px] uppercase tracking-widest text-gray-500 font-medium border-b border-white/10">Date</th>
                        </tr>
                    </thead>
                    <tbody>
                        {threats.map(t => {
                            const colors = RISK_COLORS[t.riskLevel] || RISK_COLORS.MINIMAL;
                            const isSelected = selectedId === t.id;

                            return (
                                <tr key={t.id}
                                    onClick={() => handleSelect(t.id)}
                                    className="border-b border-white/5 hover:bg-white/[0.03] cursor-pointer transition-colors"
                                    style={isSelected ? { backgroundColor: colors.bg } : {}}
                                >
                                    <td className="p-3 text-xs font-bold text-white truncate max-w-[200px]">
                                        {t.name?.replace(/[()]/g, '')}
                                    </td>
                                    <td className="p-3">
                                        <div className="flex items-center gap-2">
                                            <div className="flex-1 h-1.5 bg-white/5 rounded-full overflow-hidden">
                                                <div className="h-full rounded-full"
                                                    style={{ width: `${t.riskScore || 0}%`, backgroundColor: colors.bar, boxShadow: `0 0 6px ${colors.bar}40` }} />
                                            </div>
                                            <span className="text-xs font-mono font-bold w-8 text-right" style={{ color: colors.text }}>
                                                {t.riskScore || 0}
                                            </span>
                                        </div>
                                    </td>
                                    <td className="p-3">
                                        <span className="text-[9px] px-1.5 py-0.5 rounded border uppercase tracking-widest font-bold"
                                            style={{ color: colors.text, borderColor: colors.border + '40', backgroundColor: colors.bg }}>
                                            {t.riskLevel}
                                        </span>
                                    </td>
                                    <td className="p-3 text-[10px] text-gray-400 font-mono text-right">
                                        {parseFloat(t.missDistanceKm || 0).toLocaleString()}
                                    </td>
                                    <td className="p-3 text-[10px] text-gray-400 text-right">
                                        {t.closeApproachDate || 'N/A'}
                                    </td>
                                </tr>
                            );
                        })}
                    </tbody>
                </table>
            </div>

            {/* Detail panel at bottom (no inline expansion) */}
            {selectedId && (
                <div className="flex-shrink-0 border-t border-white/10 p-4 max-h-[200px] overflow-y-auto"
                    style={{ backgroundColor: (RISK_COLORS[threats.find(t => t.id === selectedId)?.riskLevel] || RISK_COLORS.MINIMAL).bg }}>
                    {detail?.breakdown ? (
                        <div className="space-y-2">
                            <div className="text-[9px] text-gray-500 uppercase tracking-widest mb-2">
                                Factor Contributions — {threats.find(t => t.id === selectedId)?.name?.replace(/[()]/g, '')}
                            </div>
                            <div className="grid grid-cols-2 gap-x-6 gap-y-1.5">
                                {Object.entries(detail.breakdown).map(([factor, value]) => {
                                    const colors = RISK_COLORS[threats.find(t => t.id === selectedId)?.riskLevel] || RISK_COLORS.MINIMAL;
                                    return (
                                        <div key={factor} className="flex items-center gap-2">
                                            <span className="text-[9px] text-gray-400 w-28 truncate uppercase">{factor.replace(/([A-Z])/g, ' $1').trim()}</span>
                                            <div className="flex-1 h-1 bg-white/5 rounded-full overflow-hidden">
                                                <div className="h-full rounded-full"
                                                    style={{ width: `${Math.min(100, Math.abs(parseFloat(value)) * 3)}%`, backgroundColor: colors.bar }} />
                                            </div>
                                            <span className="text-[9px] font-mono w-8 text-right" style={{ color: colors.text }}>
                                                {parseFloat(value).toFixed(1)}
                                            </span>
                                        </div>
                                    );
                                })}
                            </div>
                        </div>
                    ) : (
                        <div className="text-cyan-500 animate-pulse text-[9px] tracking-widest uppercase">Loading breakdown...</div>
                    )}
                </div>
            )}
        </div>
    );
}
