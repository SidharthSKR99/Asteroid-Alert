import api from './client';

export const fetchAsteroids = async () => {
    const response = await api.get('/asteroids/organization');
    return response.data;
};

export const fetchHazardousAsteroids = async () => {
    const response = await api.get('/asteroids/hazardous');
    return response.data;
};

export const fetchAsteroidById = async (id) => {
    const response = await api.get(`/asteroids/${id}`);
    return response.data;
};

export const syncAsteroids = async () => {
    const response = await api.post('/asteroids/sync');
    return response.data;
};
