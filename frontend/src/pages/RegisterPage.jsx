import React, { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Tractor, User, Mail, Lock, Phone, MapPin, AlertCircle, ArrowRight } from 'lucide-react';

const RegisterPage = () => {
  const [searchParams] = useSearchParams();
  const initialRole = searchParams.get('role') || 'FARMER';

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [phone, setPhone] = useState('');
  const [role, setRole] = useState(initialRole);
  const [address, setAddress] = useState('');

  const { register, loading, authError } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    const result = await register({
      fullName: fullName.trim(),
      email: email.trim(),
      password,
      phone: phone.trim(),
      role,
      address: address.trim(),
    });

    if (result.success) {
      if (role === 'EQUIPMENT_OWNER') {
        navigate('/dashboard/owner');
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
            Create your account
          </h2>
          <p className="text-xs text-charcoal-700/70 mt-1">
            Join India's next-generation agricultural mechanization network.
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
              Account Type *
            </label>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => setRole('FARMER')}
                className={`py-2 px-3 rounded-xl text-xs font-bold transition border ${
                  role === 'FARMER'
                    ? 'bg-forest-900 text-ivory border-forest-900'
                    : 'bg-sage-50 text-charcoal-700 border-sage-200 hover:bg-sage-100'
                }`}
              >
                🌾 Renter / Farmer
              </button>
              <button
                type="button"
                onClick={() => setRole('EQUIPMENT_OWNER')}
                className={`py-2 px-3 rounded-xl text-xs font-bold transition border ${
                  role === 'EQUIPMENT_OWNER'
                    ? 'bg-forest-900 text-ivory border-forest-900'
                    : 'bg-sage-50 text-charcoal-700 border-sage-200 hover:bg-sage-100'
                }`}
              >
                🚜 Fleet Owner
              </button>
            </div>
          </div>

          <div>
            <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
              Full Legal Name *
            </label>
            <div className="flex items-center bg-sage-50 rounded-xl px-3 border border-sage-200">
              <User className="w-4 h-4 text-emerald-700 shrink-0" />
              <input
                type="text"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                placeholder="e.g. Ramesh Kumar"
                required
                className="w-full bg-transparent p-2.5 text-xs text-charcoal-800 focus:outline-none"
              />
            </div>
          </div>

          <div>
            <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
              Email Address *
            </label>
            <div className="flex items-center bg-sage-50 rounded-xl px-3 border border-sage-200">
              <Mail className="w-4 h-4 text-emerald-700 shrink-0" />
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="ramesh@example.com"
                required
                className="w-full bg-transparent p-2.5 text-xs text-charcoal-800 focus:outline-none"
              />
            </div>
          </div>

          <div>
            <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
              Password *
            </label>
            <div className="flex items-center bg-sage-50 rounded-xl px-3 border border-sage-200">
              <Lock className="w-4 h-4 text-emerald-700 shrink-0" />
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="At least 6 characters"
                required
                minLength={6}
                className="w-full bg-transparent p-2.5 text-xs text-charcoal-800 focus:outline-none"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                Phone Number
              </label>
              <div className="flex items-center bg-sage-50 rounded-xl px-3 border border-sage-200">
                <Phone className="w-4 h-4 text-emerald-700 shrink-0" />
                <input
                  type="tel"
                  value={phone}
                  onChange={(e) => setPhone(e.target.value)}
                  placeholder="9876543210"
                  required
                  className="w-full bg-transparent p-2.5 text-xs text-charcoal-800 focus:outline-none"
                />
              </div>
            </div>

            <div>
              <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                Village / City
              </label>
              <div className="flex items-center bg-sage-50 rounded-xl px-3 border border-sage-200">
                <MapPin className="w-4 h-4 text-emerald-700 shrink-0" />
                <input
                  type="text"
                  value={address}
                  onChange={(e) => setAddress(e.target.value)}
                  placeholder="Bathinda, Punjab"
                  className="w-full bg-transparent p-2.5 text-xs text-charcoal-800 focus:outline-none"
                />
              </div>
            </div>
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full py-3 rounded-xl bg-lime-accent hover:bg-lime-hover text-forest-900 font-bold text-xs uppercase tracking-wider transition shadow-glow-lime flex items-center justify-center gap-2 disabled:opacity-50"
          >
            {loading ? 'Creating Account...' : 'Complete Registration'}
            {!loading && <ArrowRight className="w-4 h-4 text-forest-900" />}
          </button>
        </form>

        <div className="pt-4 border-t border-sage-100 text-center text-xs text-charcoal-700/80">
          <span>Already registered? </span>
          <Link to="/login" className="font-bold text-emerald-700 hover:underline">
            Sign In here
          </Link>
        </div>

      </div>
    </div>
  );
};

export default RegisterPage;
