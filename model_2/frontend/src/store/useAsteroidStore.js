import { create } from 'zustand';

const useAsteroidStore = create((set, get) => ({
    threats: [],
    loading: true,
    selectedId: null,

    // Actions
    setThreats: (threats) => set({ threats, loading: false }),
    setLoading: (loading) => set({ loading }),
    setSelectedId: (id) => set({ selectedId: id }),

    // For WebSocket updates
    updateThreat: (updatedThreat) => set((state) => {
        const { threats } = state;
        const idx = threats.findIndex(t => t.id === updatedThreat.asteroidId);

        if (idx !== -1) {
            const newThreats = [...threats];
            // Merge existing data with update
            newThreats[idx] = { ...newThreats[idx], ...updatedThreat, id: updatedThreat.asteroidId };
            return { threats: newThreats };
        }

        // Optionally handle new threats if they aren't in the initial list
        // For now, we only update existing ones to maintain sort order or wait for re-fetch
        return { threats };
    }),
}));

export default useAsteroidStore;
