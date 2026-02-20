import axios from 'axios';

// Create axios instance with base URL for Spring Boot Backend
const client = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
    headers: {
        'Content-Type': 'application/json'
    }
});

// Add a request interceptor to attach the JWT token
client.interceptors.request.use(
    (config) => {
        const token = localStorage.getItem('token');
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    (error) => {
        return Promise.reject(error);
    }
);

// Add a response interceptor to handle 401 errors (token expiration)
client.interceptors.response.use(
    (response) => response,
    (error) => {
        if (error.response && error.response.status === 401) {
            // Auto-logout if token is invalid
            localStorage.removeItem('token');
            // We'll let the AuthContext handle the redirect via state change
            // or we could force reload: window.location.href = '/login';
        }
        return Promise.reject(error);
    }
);

export default client;
