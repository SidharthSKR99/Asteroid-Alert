import { createContext, useContext, useState, useEffect } from 'react';
import { jwtDecode } from 'jwt-decode';
import client from '../api/client';

const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
    const [user, setUser] = useState(null);
    const [token, setToken] = useState(localStorage.getItem('token'));
    const [organizationId, setOrganizationId] = useState(null);
    const [loading, setLoading] = useState(true);

    const decodeAndSetUser = (jwt) => {
        try {
            const decoded = jwtDecode(jwt);

            // Check expiry
            if (decoded.exp * 1000 < Date.now()) {
                logout();
                return;
            }

            setUser({
                id: decoded.sub,
                email: decoded.email,
                role: decoded.role,
                organizationId: decoded.organizationId,
            });
            setOrganizationId(decoded.organizationId || null);
        } catch (err) {
            console.error('Invalid token:', err);
            logout();
        }
    };

    useEffect(() => {
        if (token) {
            decodeAndSetUser(token);
        }
        setLoading(false);
    }, [token]);

    // login(email, password) — makes the API call, stores token
    const login = async (email, password) => {
        const res = await client.post('/auth/login', { email, password });
        const jwt = res.data.token;
        localStorage.setItem('token', jwt);
        setToken(jwt);
    };

    // register(email, password, firstName, lastName, orgSlug) — makes the API call
    const register = async (email, password, firstName, lastName, organizationSlug) => {
        const res = await client.post('/auth/register', {
            email,
            password,
            firstName,
            lastName,
            organizationSlug,
        });
        const jwt = res.data.token;
        localStorage.setItem('token', jwt);
        setToken(jwt);
    };

    const isAuthenticated = !!token && !!user;

    const logout = () => {
        localStorage.removeItem('token');
        setToken(null);
        setUser(null);
        setOrganizationId(null);
    };

    return (
        <AuthContext.Provider value={{ user, token, organizationId, isAuthenticated, loading, login, register, logout }}>
            {children}
        </AuthContext.Provider>
    );
};

export const useAuth = () => {
    const context = useContext(AuthContext);
    if (context === null) {
        throw new Error('useAuth must be used within an AuthProvider');
    }
    return context;
};

export default AuthContext;
