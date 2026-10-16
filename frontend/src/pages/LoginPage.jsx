import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Tractor, Lock, Mail, AlertCircle, ArrowRight, Sparkles } from 'lucide-react';

const LoginPage = () => {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const { login, loading, authError } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    const result = await login(email.trim(), password);
    if (result.success) {
      const role = result.user.role;
      if (role === 'EQUIPMENT_OWNER') {
        navigate('/dashboard/owner');
      } else if (role === 'ADMIN') {
        navigate('/dashboard/admin');
      } else {
        navigate('/dashboard/farmer');
      }
    }
  };

  return (
    <div className="min-h-[85vh] bg-ivory flex items-center justify-center py-12 px-4 sm:px-6 lg:px-8">
      <div className="max-w-md w-full space-y-8 bg-white p-8 sm:p-10 rounded-3xl border border-sage-200 shadow-premium">
        
        {/* Brand Header */}
        <div className="text-center">
          <Link to="/" className="inline-flex items-center gap-2 group mb-4">
            <div className="w-10 h-10 rounded-xl bg-lime-accent flex items-center justify-center text-forest-900 font-bold shadow-glow-lime">
              <Tractor className="w-5 h-5 text-forest-900" />
            </div>
            <span className="font-display font-black text-2xl tracking-tight text-forest-900">
              TERRA<span className="text-emerald-700">.</span>
            </span>
          </Link>

          <h2 className="font-display text-2xl font-extrabold text-forest-900">
            Sign in to your portal
          </h2>
          <p className="text-xs text-charcoal-700/70 mt-1">
            Access your bookings, active rentals, and machinery fleet.
          </p>
        </div>

        {authError && (
          <div className="p-3 bg-red-50 rounded-xl border border-red-200 flex items-center gap-2 text-xs text-red-700 font-medium">
            <AlertCircle className="w-4 h-4 text-red-600 shrink-0" />
            <span>{authError}</span>
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
              Email Address
            </label>
            <div className="flex items-center bg-sage-50 rounded-xl px-3 border border-sage-200">
              <Mail className="w-4 h-4 text-emerald-700 shrink-0" />
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="farmer@example.com"
                required
                className="w-full bg-transparent p-2.5 text-xs text-charcoal-800 focus:outline-none"
              />
            </div>
          </div>

          <div>
            <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
              Account Password
            </label>
            <div className="flex items-center bg-sage-50 rounded-xl px-3 border border-sage-200">
              <Lock className="w-4 h-4 text-emerald-700 shrink-0" />
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                required
                className="w-full bg-transparent p-2.5 text-xs text-charcoal-800 focus:outline-none"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full py-3 rounded-xl bg-forest-900 hover:bg-forest-800 text-ivory font-bold text-xs uppercase tracking-wider transition shadow-sm flex items-center justify-center gap-2 disabled:opacity-50"
          >
            {loading ? 'Authenticating...' : 'Sign In with HTTP Basic'}
            {!loading && <ArrowRight className="w-4 h-4 text-lime-accent" />}
          </button>
        </form>

        <div className="pt-4 border-t border-sage-100 text-center text-xs text-charcoal-700/80">
          <span>Don't have an account yet? </span>
          <Link to="/register" className="font-bold text-emerald-700 hover:underline">
            Register now
          </Link>
        </div>

      </div>
    </div>
  );
};

export default LoginPage;
