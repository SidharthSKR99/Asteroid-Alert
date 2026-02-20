import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Canvas } from '@react-three/fiber';
import { Stars } from '@react-three/drei';

export default function RegisterPage() {
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [firstName, setFirstName] = useState('');
    const [lastName, setLastName] = useState('');
    const [organizationSlug, setOrganizationSlug] = useState('demo-org');
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);
    const { register } = useAuth();
    const navigate = useNavigate();

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError('');
        setLoading(true);
        try {
            await register(email, password, firstName, lastName, organizationSlug);
            navigate('/dashboard', { replace: true });
        } catch (err) {
            if (err.response) {
                setError(err.response.data?.error || 'Registration failed');
            } else if (err.request) {
                setError('Cannot reach server. Is the backend running on port 8080?');
            } else {
                setError('Registration failed: ' + err.message);
            }
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="relative min-h-screen bg-black text-white flex items-center justify-center overflow-hidden">
            {/* Simple Starfield Background */}
            <div className="absolute inset-0 z-0 opacity-50">
                <Canvas>
                    <Stars radius={100} depth={50} count={5000} factor={4} saturation={0} fade speed={1} />
                </Canvas>
            </div>

            <div className="relative z-10 w-full max-w-2xl min-h-[700px] p-16 backdrop-blur-xl bg-white/5 border border-white/10 rounded-3xl shadow-2xl flex flex-col justify-center">
                <h2 className="text-5xl font-light mb-12 text-center tracking-widest uppercase">NEOSS Register</h2>

                {error && (
                    <div className="mb-8 p-4 bg-red-500/20 border border-red-500/50 rounded-lg text-red-300 text-center text-sm">
                        {error}
                    </div>
                )}

                <form onSubmit={handleSubmit} className="space-y-6">
                    <div className="grid grid-cols-2 gap-6">
                        <div>
                            <label className="block text-sm uppercase tracking-wider text-gray-400 mb-3">First Name</label>
                            <input
                                type="text"
                                value={firstName}
                                onChange={(e) => setFirstName(e.target.value)}
                                className="w-full bg-black/50 border border-white/20 p-4 rounded-lg text-lg text-white focus:outline-none focus:border-cyan-400 transition-colors"
                                placeholder="John"
                                required
                            />
                        </div>
                        <div>
                            <label className="block text-sm uppercase tracking-wider text-gray-400 mb-3">Last Name</label>
                            <input
                                type="text"
                                value={lastName}
                                onChange={(e) => setLastName(e.target.value)}
                                className="w-full bg-black/50 border border-white/20 p-4 rounded-lg text-lg text-white focus:outline-none focus:border-cyan-400 transition-colors"
                                placeholder="Doe"
                                required
                            />
                        </div>
                    </div>
                    <div>
                        <label className="block text-sm uppercase tracking-wider text-gray-400 mb-3">Email</label>
                        <input
                            type="email"
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                            className="w-full bg-black/50 border border-white/20 p-5 rounded-lg text-xl text-white focus:outline-none focus:border-cyan-400 transition-colors"
                            placeholder="officer@neoss.nasa.gov"
                            required
                        />
                    </div>
                    <div>
                        <label className="block text-sm uppercase tracking-wider text-gray-400 mb-3">Password</label>
                        <input
                            type="password"
                            value={password}
                            onChange={(e) => setPassword(e.target.value)}
                            className="w-full bg-black/50 border border-white/20 p-5 rounded-lg text-xl text-white focus:outline-none focus:border-cyan-400 transition-colors"
                            placeholder="••••••••"
                            required
                        />
                    </div>
                    <div>
                        <label className="block text-sm uppercase tracking-wider text-gray-400 mb-3">Organization</label>
                        <input
                            type="text"
                            value={organizationSlug}
                            onChange={(e) => setOrganizationSlug(e.target.value)}
                            className="w-full bg-black/50 border border-white/20 p-5 rounded-lg text-xl text-white focus:outline-none focus:border-cyan-400 transition-colors"
                            placeholder="demo-org"
                            required
                        />
                    </div>
                    <button
                        type="submit"
                        disabled={loading}
                        className="w-full bg-white text-black py-6 text-xl uppercase tracking-widest font-bold hover:bg-cyan-400 transition-colors duration-500 mt-4 rounded-lg disabled:opacity-50"
                    >
                        {loading ? 'Registering...' : 'Create Account'}
                    </button>
                </form>

                <div className="mt-8 text-center">
                    <a href="/login" className="text-gray-400 hover:text-white uppercase tracking-wider text-sm">
                        Already an Officer? <span className="text-cyan-400 border-b border-cyan-400">Login</span>
                    </a>
                </div>
            </div>
        </div>
    );
}
