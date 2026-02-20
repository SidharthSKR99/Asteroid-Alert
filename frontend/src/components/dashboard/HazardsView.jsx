import { useState, useEffect } from 'react';
import client from '../../api/client';

const RISK_COLORS = {
    CRITICAL: { bg: 'rgba(239,68,68,0.15)', border: '#ef4444', text: '#fca5a5' },
    HIGH: { bg: 'rgba(249,115,22,0.15)', border: '#f97316', text: '#fdba74' },
    MEDIUM: { bg: 'rgba(234,179,8,0.12)', border: '#eab308', text: '#fde047' },
    LOW: { bg: 'rgba(6,182,212,0.1)', border: '#06b6d4', text: '#67e8f9' },
    MINIMAL: { bg: 'rgba(107,114,128,0.1)', border: '#4b5563', text: '#9ca3af' },
};

export default function HazardsView() {
    const [asteroids, setAsteroids] = useState([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        const fetchData = async () => {
            try {
                const response = await client.get('/asteroids/hazardous');
                setAsteroids(response.data);
            } catch (error) {
                console.error("Failed to fetch hazards", error);
            } finally {
                setLoading(false);
            }
        };
        fetchData();
    }, []);

    if (loading) return <div className="text-cyan-500 animate-pulse text-xs tracking-widest uppercase p-8">Loading Planetary Threat Database...</div>;

    return (
        <div className="bg-white/5 rounded-lg border border-white/10 overflow-hidden flex flex-col h-full">
            <div className="p-6 border-b border-white/10 flex justify-between items-center">
                <div>
                    <h2 className="text-xl font-light text-white tracking-[0.2em]">HAZARDOUS OBJECT INVENTORY</h2>
                    <div className="text-[10px] text-gray-500 mt-1 uppercase tracking-widest">Classification: PHA (Potentially Hazardous Asteroids)</div>
                </div>
                <div className="text-2xl text-red-500 font-mono">{asteroids.length}</div>
            </div>

            <div className="flex-1 overflow-auto custom-scrollbar">
                <table className="w-full text-left border-collapse">
                    <thead className="bg-white/5 sticky top-0 backdrop-blur-md">
                        <tr>
                            <th className="p-4 text-[10px] uppercase tracking-widest text-gray-400 font-medium border-b border-white/10">Designation</th>
                            <th className="p-4 text-[10px] uppercase tracking-widest text-gray-400 font-medium border-b border-white/10">Risk</th>
                            <th className="p-4 text-[10px] uppercase tracking-widest text-gray-400 font-medium border-b border-white/10">Diameter (km)</th>
                            <th className="p-4 text-[10px] uppercase tracking-widest text-gray-400 font-medium border-b border-white/10">Velocity (km/h)</th>
                            <th className="p-4 text-[10px] uppercase tracking-widest text-gray-400 font-medium border-b border-white/10">Miss Distance (km)</th>
                            <th className="p-4 text-[10px] uppercase tracking-widest text-gray-400 font-medium border-b border-white/10">Approach Date</th>
                            <th className="p-4 text-[10px] uppercase tracking-widest text-gray-400 font-medium border-b border-white/10">Status</th>
                        </tr>
                    </thead>
                    <tbody className="divide-y divide-white/5">
                        {asteroids.map((ast) => {
                            const colors = RISK_COLORS[ast.riskLevel] || RISK_COLORS.MINIMAL;
                            return (
                                <tr key={ast.id} className="hover:bg-white/5 transition-colors group">
                                    <td className="p-4 text-sm font-bold text-white group-hover:text-cyan-400 transition-colors bg-gradient-to-r from-transparent via-transparent to-transparent group-hover:from-cyan-500/5 group-hover:via-transparent group-hover:to-transparent">
                                        {ast.name.replace(/[()]/g, '')}
                                    </td>
                                    <td className="p-4">
                                        <div className="flex items-center gap-2">
                                            <div className="w-16">
                                                <div className="h-1.5 bg-white/5 rounded-full overflow-hidden">
                                                    <div className="h-full rounded-full transition-all duration-700"
                                                        style={{ width: `${ast.riskScore || 0}%`, backgroundColor: colors.border }} />
                                                </div>
                                            </div>
                                            <span className="inline-flex items-center gap-1 px-1.5 py-0.5 rounded border text-[9px] uppercase tracking-widest font-bold"
                                                style={{ color: colors.text, borderColor: colors.border + '40', backgroundColor: colors.bg }}>
                                                <span className="w-1 h-1 rounded-full" style={{ backgroundColor: colors.border }} />
                                                {ast.riskScore || 0}
                                            </span>
                                        </div>
                                    </td>
                                    <td className="p-4 text-xs text-gray-300 font-mono">
                                        {ast.estimatedDiameterMaxKm?.toFixed(3)}
                                    </td>
                                    <td className="p-4 text-xs text-gray-300 font-mono">
                                        {parseFloat(ast.relativeVelocityKph).toLocaleString()}
                                    </td>
                                    <td className="p-4 text-xs text-gray-300 font-mono">
                                        {parseFloat(ast.missDistanceKm).toLocaleString()}
                                    </td>
                                    <td className="p-4 text-xs text-gray-300">
                                        {new Date(ast.closeApproachDate).toLocaleDateString()}
                                    </td>
                                    <td className="p-4">
                                        <span className="inline-flex items-center gap-2 px-2 py-1 rounded border border-red-500/20 bg-red-500/10 text-[10px] text-red-400 uppercase tracking-widest">
                                            <span className="w-1.5 h-1.5 rounded-full bg-red-500 animate-pulse" />
                                            Active
                                        </span>
                                    </td>
                                </tr>
                            );
                        })}
                    </tbody>
                </table>
            </div>
        </div>
    );
}
