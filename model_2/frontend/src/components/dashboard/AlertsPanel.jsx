import { useState, useEffect } from 'react';
import client from '../../api/client';
import socketService from '../../api/socketService';
import { useAuth } from '../../context/AuthContext';

export default function AlertsPanel() {
    const { organizationId } = useAuth();
    const [alerts, setAlerts] = useState([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        const fetchAlerts = async () => {
            try {
                const response = await client.get('/asteroids/hazardous');
                setAlerts(response.data);
            } catch (error) {
                console.error("Failed to fetch alerts", error);
            } finally {
                setLoading(false);
            }
        };

        fetchAlerts();

        const handleNewAlert = (alert) => {
            console.log("New Alert Received:", alert);
            setAlerts(prev => [alert, ...prev]);
        };

        socketService.activate();
        const alertTopic = organizationId ? `/topic/org/${organizationId}/alerts` : '/topic/alerts';
        socketService.subscribe(alertTopic, handleNewAlert);

        return () => {
            socketService.deactivate();
        };
    }, []);

    if (loading) return <div className="text-cyan-500 animate-pulse text-xs tracking-widest uppercase">Scanning Deep Space Network...</div>;

    if (alerts.length === 0) return (
        <div className="flex flex-col items-center justify-center p-8 bg-green-500/5 rounded-lg border border-green-500/20 text-green-400">
            <div className="text-2xl mb-2">✓</div>
            <div className="text-sm tracking-widest uppercase">No Active Threats Configured</div>
            <div className="text-[10px] text-green-500/50 mt-1">Global Security Nominal</div>
        </div>
    );

    return (
        <div className="space-y-4">
            <div className="flex items-center justify-between mb-2">
                <h3 className="text-red-500 text-xs uppercase tracking-[0.2em] font-bold flex items-center gap-2">
                    <span className="w-2 h-2 rounded-full bg-red-500 animate-pulse" />
                    Critical Hazards Detected
                </h3>
                <span className="text-xs text-red-400 bg-red-500/10 px-2 py-1 rounded border border-red-500/20">
                    {alerts.length} TARGETS
                </span>
            </div>

            <div className="grid gap-2 max-h-[300px] overflow-y-auto pr-2 custom-scrollbar">
                {alerts.map(asteroid => (
                    <div key={asteroid.id} className="bg-red-500/5 border-l-2 border-red-500 p-3 hover:bg-red-500/10 transition-colors cursor-pointer group">
                        <div className="flex justify-between items-start mb-1">
                            <span className="text-sm font-bold text-white group-hover:text-red-200 transition-colors">
                                {asteroid.name.replace(/[()]/g, '')}
                            </span>
                            <span className="text-[10px] text-red-400 border border-red-500/30 px-1 rounded">
                                PHA
                            </span>
                        </div>

                        <div className="grid grid-cols-2 gap-x-4 gap-y-1 text-[10px] text-gray-400">
                            <div>
                                <span className="block text-gray-600 uppercase tracking-wider text-[8px]">Diameter</span>
                                <span className="text-gray-300">{asteroid.estimatedDiameterMaxKm?.toFixed(3)} km</span>
                            </div>
                            <div>
                                <span className="block text-gray-600 uppercase tracking-wider text-[8px]">Velocity</span>
                                <span className="text-gray-300">{parseFloat(asteroid.relativeVelocityKph).toLocaleString()} km/h</span>
                            </div>
                            <div className="col-span-2">
                                <span className="block text-gray-600 uppercase tracking-wider text-[8px]">Approach</span>
                                <span className="text-red-300">
                                    {new Date(asteroid.closeApproachDate).toLocaleDateString(undefined, {
                                        weekday: 'short', year: 'numeric', month: 'short', day: 'numeric'
                                    })}
                                </span>
                            </div>
                        </div>
                    </div>
                ))}
            </div>

            <div className="pt-2 border-t border-white/5 flex items-center justify-between">
                <div className="flex items-center gap-2 text-[9px] text-gray-600 uppercase tracking-widest">
                    <span className="w-1.5 h-1.5 rounded-full bg-green-500/60 animate-pulse" />
                    Monitoring Active
                </div>
                <div className="text-[9px] text-gray-700 font-mono">
                    Last scan: {new Date().toLocaleTimeString()}
                </div>
            </div>
        </div>
    );
}
