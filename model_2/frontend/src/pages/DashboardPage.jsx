import DashboardLayout from '../components/layout/DashboardLayout';
import SolarSystemMap from '../components/scenes/SolarSystemMap';
import AlertsPanel from '../components/dashboard/AlertsPanel';
import HazardsView from '../components/dashboard/HazardsView';
import ThreatPanel from '../components/dashboard/ThreatPanel';

import { useState, useEffect } from 'react';
import { useLocation } from 'react-router-dom';
import { fetchAsteroids } from '../api/asteroidApi';

export default function DashboardPage() {
    const location = useLocation();

    const isOverview = location.pathname === '/dashboard' || location.pathname === '/dashboard/';
    const isMap = location.pathname.includes('/map');
    const isHazards = location.pathname.includes('/hazards');
    const isThreats = location.pathname.includes('/threats');
    const isAlerts = location.pathname.includes('/alerts');

    // Dynamic stats for overview
    const [stats, setStats] = useState({ total: 0, hazardous: 0, critical: 0 });
    useEffect(() => {
        if (isOverview || isAlerts) {
            fetchAsteroids().then(data => {
                const critical = data.filter(a => a.riskLevel === 'CRITICAL' || a.riskLevel === 'HIGH').length;
                setStats({ total: data.length, hazardous: data.filter(a => a.isPotentiallyHazardous).length, critical });
            }).catch(() => { });
        }
    }, [isOverview, isAlerts]);

    return (
        <DashboardLayout>
            <div className={`grid gap-8 h-[calc(100vh-140px)] ${isMap || isHazards || isThreats ? 'grid-cols-1' : 'grid-cols-1 lg:grid-cols-3'
                }`}>

                {/* 1. SOLAR MAP (Overview + Map) */}
                {(isOverview || isMap) && (
                    <div className={`${isMap ? 'h-full' : 'lg:col-span-2'} rounded-lg relative overflow-hidden group transition-all duration-500`}>
                        <SolarSystemMap />
                    </div>
                )}

                {/* 2. HAZARDS TABLE */}
                {isHazards && (
                    <div className="h-full">
                        <HazardsView />
                    </div>
                )}

                {/* 3. THREAT SCORES */}
                {isThreats && (
                    <div className="h-full">
                        <ThreatPanel />
                    </div>
                )}

                {/* 4. ALERTS + OVERVIEW PANEL */}
                {(isOverview || isAlerts) && (
                    <div className={`${isAlerts ? 'h-full lg:col-span-3 grid grid-cols-1 lg:grid-cols-2 gap-8' : 'space-y-8'} transition-all duration-500`}>
                        <div className={`bg-white/[0.03] p-6 rounded-lg border border-white/10 relative overflow-hidden`}>
                            {/* Subtle top accent line */}
                            <div className="absolute top-0 left-0 right-0 h-[1px] bg-gradient-to-r from-transparent via-cyan-500/30 to-transparent" />
                            <h3 className="text-gray-500 text-[10px] uppercase tracking-[0.25em] mb-4 flex items-center gap-2">
                                <span className="w-1 h-1 rounded-full bg-cyan-500/60" />
                                System Overview
                            </h3>
                            <div className="grid grid-cols-3 gap-4 mb-2">
                                <div>
                                    <div className="text-[9px] text-gray-600 uppercase tracking-widest mb-1">Status</div>
                                    <div className={`text-lg font-light tracking-wider ${stats.critical > 0 ? 'text-red-400' : 'text-green-400'}`}>
                                        {stats.critical > 0 ? 'ALERT' : 'NOMINAL'}
                                    </div>
                                </div>
                                <div>
                                    <div className="text-[9px] text-gray-600 uppercase tracking-widest mb-1">Tracking</div>
                                    <div className="text-lg text-white font-light tracking-wider">{stats.total}</div>
                                </div>
                                <div>
                                    <div className="text-[9px] text-gray-600 uppercase tracking-widest mb-1">Hazardous</div>
                                    <div className="text-lg text-red-400 font-light tracking-wider">{stats.hazardous}</div>
                                </div>
                            </div>
                        </div>

                        <div className={`bg-white/[0.03] p-6 rounded-lg border border-white/10 flex flex-col relative overflow-hidden ${isAlerts ? 'flex-1 min-h-[500px]' : 'h-[400px]'}`}>
                            <div className="absolute top-0 left-0 right-0 h-[1px] bg-gradient-to-r from-transparent via-white/10 to-transparent" />
                            <AlertsPanel />
                        </div>
                    </div>
                )}
            </div>
        </DashboardLayout>
    );
}
