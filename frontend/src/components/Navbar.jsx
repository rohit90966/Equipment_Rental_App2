import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useThemeCookie } from '../context/ThemeCookieContext';
import { 
  Tractor, 
  Menu, 
  X, 
  User, 
  LogOut, 
  LayoutDashboard, 
  PlusCircle, 
  Moon, 
  Sun,
  ShieldCheck,
  ChevronDown
} from 'lucide-react';

const Navbar = () => {
  const { user, isAuthenticated, logout, logoutAll, isOwner, isFarmer, isAdmin } = useAuth();
  const { theme, updateTheme, resetThemeCookie } = useThemeCookie();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [profileDropdownOpen, setProfileDropdownOpen] = useState(false);
  const [cookieSettingsOpen, setCookieSettingsOpen] = useState(false);
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    setProfileDropdownOpen(false);
    navigate('/');
  };

  const handleLogoutAll = async () => {
    await logoutAll();
    setProfileDropdownOpen(false);
    navigate('/');
  };

  const getDashboardLink = () => {
    if (isAdmin) return '/dashboard/admin';
    if (isOwner) return '/dashboard/owner';
    return '/dashboard/farmer';
  };

  return (
    <header className="sticky top-0 z-50 bg-forest-900/95 backdrop-blur-md border-b border-forest-800 text-ivory transition-all duration-200">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-20">
          {/* Logo & Brand Identity */}
          <Link to="/" className="flex items-center gap-3 group">
            <div className="w-11 h-11 rounded-xl bg-lime-accent flex items-center justify-center text-forest-900 font-bold transition-transform duration-300 group-hover:scale-105 shadow-glow-lime">
              <Tractor className="w-6 h-6 text-forest-900" />
            </div>
            <div className="flex flex-col">
              <span className="font-display font-extrabold text-2xl tracking-tight text-ivory">
                TERRA<span className="text-lime-accent">.</span>
              </span>
              <span className="text-[10px] uppercase font-bold tracking-widest text-sage-200/70 -mt-1">
                Precision Ag Rentals
              </span>
            </div>
          </Link>

          {/* Desktop Navigation */}
          <nav className="hidden md:flex items-center gap-8">
            <Link
              to="/equipment"
              className="text-sage-100/90 hover:text-lime-accent font-medium text-sm transition-colors"
            >
              Marketplace
            </Link>
            <a
              href="/#how-it-works"
              className="text-sage-100/90 hover:text-lime-accent font-medium text-sm transition-colors"
            >
              How It Works
            </a>
            <a
              href="/#categories"
              className="text-sage-100/90 hover:text-lime-accent font-medium text-sm transition-colors"
            >
              Machinery Types
            </a>
            {isOwner && (
              <Link
                to="/dashboard/owner"
                className="text-sage-100/90 hover:text-lime-accent font-medium text-sm flex items-center gap-1.5 transition-colors"
              >
                <PlusCircle className="w-4 h-4 text-lime-accent" />
                List Equipment
              </Link>
            )}
          </nav>

          {/* Right Actions & Auth */}
          <div className="hidden md:flex items-center gap-4">
            {/* Theme Preference Cookie Modal Toggle */}
            <div className="relative">
              <button
                onClick={() => setCookieSettingsOpen(!cookieSettingsOpen)}
                title="Theme & Cookie Preferences"
                className="p-2 rounded-lg bg-forest-800/80 hover:bg-forest-700 text-sage-200 transition-colors border border-forest-700/60 flex items-center gap-1.5 text-xs"
              >
                {theme === 'dark' ? <Moon className="w-4 h-4 text-lime-accent" /> : <Sun className="w-4 h-4 text-amber-300" />}
                <span className="capitalize">{theme}</span>
              </button>

              {cookieSettingsOpen && (
                <div className="absolute right-0 mt-2 w-64 rounded-xl bg-charcoal-900 border border-forest-700 shadow-2xl p-4 text-xs z-50 text-sage-100">
                  <div className="font-bold text-sm text-ivory mb-1">Display Preference</div>
                  <p className="text-[11px] text-sage-300 mb-3">
                    Stored in browser cookie <code className="bg-forest-900 px-1 py-0.5 rounded text-lime-accent">terra_theme</code>.
                  </p>
                  <div className="grid grid-cols-2 gap-2 mb-3">
                    <button
                      onClick={() => { updateTheme('light'); setCookieSettingsOpen(false); }}
                      className={`px-3 py-1.5 rounded-lg font-medium transition ${theme === 'light' ? 'bg-lime-accent text-forest-900 font-bold' : 'bg-forest-800 hover:bg-forest-700'}`}
                    >
                      Light Mode
                    </button>
                    <button
                      onClick={() => { updateTheme('dark'); setCookieSettingsOpen(false); }}
                      className={`px-3 py-1.5 rounded-lg font-medium transition ${theme === 'dark' ? 'bg-lime-accent text-forest-900 font-bold' : 'bg-forest-800 hover:bg-forest-700'}`}
                    >
                      Dark Mode
                    </button>
                  </div>
                  <button
                    onClick={() => { resetThemeCookie(); setCookieSettingsOpen(false); }}
                    className="w-full text-center text-[11px] text-amber-300/90 hover:underline pt-2 border-t border-forest-800"
                  >
                    Reset Cookie to Default
                  </button>
                </div>
              )}
            </div>

            {isAuthenticated ? (
              <div className="relative">
                <button
                  onClick={() => setProfileDropdownOpen(!profileDropdownOpen)}
                  className="flex items-center gap-3 px-3 py-1.5 rounded-xl bg-forest-800 hover:bg-forest-700 transition border border-forest-700/70"
                >
                  <div className="w-8 h-8 rounded-full bg-emerald-700 flex items-center justify-center font-bold text-xs text-lime-accent">
                    {user?.fullName?.charAt(0) || 'U'}
                  </div>
                  <div className="text-left">
                    <div className="text-xs font-bold text-ivory leading-tight truncate max-w-[120px]">
                      {user?.fullName || 'User'}
                    </div>
                    <div className="text-[10px] text-lime-accent font-semibold tracking-wide">
                      {user?.role?.replace('_', ' ')}
                    </div>
                  </div>
                  <ChevronDown className="w-4 h-4 text-sage-300" />
                </button>

                {profileDropdownOpen && (
                  <div className="absolute right-0 mt-2 w-56 rounded-xl bg-charcoal-900 border border-forest-700 shadow-2xl py-2 z-50">
                    <div className="px-4 py-2 border-b border-forest-800">
                      <p className="text-xs text-sage-300">Signed in as</p>
                      <p className="text-xs font-bold text-ivory truncate">{user?.email}</p>
                    </div>

                    <Link
                      to={getDashboardLink()}
                      onClick={() => setProfileDropdownOpen(false)}
                      className="flex items-center gap-2.5 px-4 py-2.5 text-xs text-sage-100 hover:bg-forest-800 hover:text-lime-accent transition"
                    >
                      <LayoutDashboard className="w-4 h-4" />
                      Dashboard & Bookings
                    </Link>

                    {isAdmin && (
                      <Link
                        to="/dashboard/admin"
                        onClick={() => setProfileDropdownOpen(false)}
                        className="flex items-center gap-2.5 px-4 py-2.5 text-xs text-sage-100 hover:bg-forest-800 hover:text-lime-accent transition"
                      >
                        <ShieldCheck className="w-4 h-4" />
                        Admin Controls
                      </Link>
                    )}

                    <button
                      onClick={handleLogout}
                      className="w-full flex items-center gap-2.5 px-4 py-2.5 text-xs text-red-400 hover:bg-red-950/40 hover:text-red-300 transition text-left"
                    >
                      <LogOut className="w-4 h-4" />
                      Sign Out
                    </button>

                    <button
                      onClick={handleLogoutAll}
                      className="w-full flex items-center gap-2.5 px-4 py-2 text-[11px] text-amber-300/90 hover:bg-forest-800 transition text-left"
                    >
                      <ShieldCheck className="w-3.5 h-3.5" />
                      Sign Out All Devices
                    </button>
                  </div>
                )}
              </div>
            ) : (
              <div className="flex items-center gap-3">
                <Link
                  to="/login"
                  className="px-4 py-2 text-xs font-semibold text-sage-100 hover:text-lime-accent transition"
                >
                  Sign In
                </Link>
                <Link
                  to="/register"
                  className="px-4 py-2 text-xs font-bold bg-lime-accent hover:bg-lime-hover text-forest-900 rounded-xl transition shadow-glow-lime transform hover:-translate-y-0.5"
                >
                  Join Terra
                </Link>
              </div>
            )}
          </div>

          {/* Mobile menu trigger */}
          <div className="flex items-center gap-2 md:hidden">
            <button
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              className="p-2 rounded-lg bg-forest-800 text-sage-100 hover:text-lime-accent transition"
            >
              {mobileMenuOpen ? <X className="w-6 h-6" /> : <Menu className="w-6 h-6" />}
            </button>
          </div>
        </div>
      </div>

      {/* Mobile Drawer */}
      {mobileMenuOpen && (
        <div className="md:hidden bg-forest-900 border-b border-forest-800 px-4 pt-2 pb-6 space-y-3">
          <Link
            to="/equipment"
            onClick={() => setMobileMenuOpen(false)}
            className="block px-3 py-2 text-sm font-medium text-sage-100 hover:bg-forest-800 rounded-lg"
          >
            Marketplace
          </Link>
          <a
            href="/#how-it-works"
            onClick={() => setMobileMenuOpen(false)}
            className="block px-3 py-2 text-sm font-medium text-sage-100 hover:bg-forest-800 rounded-lg"
          >
            How It Works
          </a>
          <a
            href="/#categories"
            onClick={() => setMobileMenuOpen(false)}
            className="block px-3 py-2 text-sm font-medium text-sage-100 hover:bg-forest-800 rounded-lg"
          >
            Machinery Types
          </a>

          {isAuthenticated ? (
            <div className="pt-3 border-t border-forest-800 space-y-2">
              <Link
                to={getDashboardLink()}
                onClick={() => setMobileMenuOpen(false)}
                className="block px-3 py-2 text-sm font-bold text-lime-accent hover:bg-forest-800 rounded-lg"
              >
                My Dashboard
              </Link>
              <button
                onClick={() => { handleLogout(); setMobileMenuOpen(false); }}
                className="w-full text-left px-3 py-2 text-sm text-red-400 hover:bg-forest-800 rounded-lg"
              >
                Sign Out ({user?.fullName})
              </button>
            </div>
          ) : (
            <div className="pt-3 border-t border-forest-800 grid grid-cols-2 gap-2">
              <Link
                to="/login"
                onClick={() => setMobileMenuOpen(false)}
                className="block text-center py-2 text-sm font-medium bg-forest-800 rounded-lg"
              >
                Sign In
              </Link>
              <Link
                to="/register"
                onClick={() => setMobileMenuOpen(false)}
                className="block text-center py-2 text-sm font-bold bg-lime-accent text-forest-900 rounded-lg"
              >
                Join Terra
              </Link>
            </div>
          )}
        </div>
      )}
    </header>
  );
};

export default Navbar;
