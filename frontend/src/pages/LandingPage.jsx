import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import api from '../api/axios';
import { CATEGORY_METADATA, getEquipmentImageUrl } from '../utils/equipmentImages';
import { 
  Search, 
  ArrowRight, 
  ShieldCheck, 
  Clock, 
  Calendar, 
  CheckCircle2, 
  Sparkles, 
  TrendingUp, 
  MapPin, 
  SlidersHorizontal,
  ChevronRight,
  Gauge
} from 'lucide-react';

const LandingPage = () => {
  const [featuredEquipment, setFeaturedEquipment] = useState([]);
  const [loading, setLoading] = useState(true);
  const [searchCategory, setSearchCategory] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const navigate = useNavigate();

  useEffect(() => {
    const fetchAvailable = async () => {
      try {
        const res = await api.get('/equipment/available');
        // Take top 4 for the editorial featured showcase
        setFeaturedEquipment(res.data.slice(0, 4));
      } catch (err) {
        console.error('Failed to fetch available equipment:', err);
      } finally {
        setLoading(false);
      }
    };
    fetchAvailable();
  }, []);

  const handleHeroSearch = (e) => {
    e.preventDefault();
    const params = new URLSearchParams();
    if (searchCategory) params.set('category', searchCategory);
    if (searchQuery) params.set('search', searchQuery);
    navigate(`/equipment?${params.toString()}`);
  };

  return (
    <div className="min-h-screen bg-ivory text-charcoal-800">
      {/* 1. Hero Section */}
      <section className="relative overflow-hidden bg-forest-900 text-ivory pt-12 pb-24 md:py-28">
        {/* Subtle background topographical texture */}
        <div className="absolute inset-0 opacity-10 pointer-events-none bg-[radial-gradient(#C8F169_1px,transparent_1px)] [background-size:24px_24px]"></div>
        
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 relative z-10">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-12 lg:gap-8 items-center">
            
            {/* Left Column: Editorial Headline & Value Prop */}
            <motion.div 
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.6 }}
              className="lg:col-span-7 space-y-6"
            >
              <div className="inline-flex items-center gap-2 px-3 py-1.5 rounded-full bg-forest-800/80 border border-forest-700 text-xs font-bold text-lime-accent uppercase tracking-widest">
                <Sparkles className="w-3.5 h-3.5" />
                Smarter Farming Starts Here
              </div>

              <h1 className="font-display text-4xl sm:text-5xl lg:text-6xl font-extrabold tracking-tight text-ivory leading-[1.1]">
                Heavy machinery for the season,{' '}
                <span className="text-lime-accent underline decoration-forest-700 underline-offset-8">
                  not the decade.
                </span>
              </h1>

              <p className="text-base sm:text-lg text-sage-200/90 max-w-2xl leading-relaxed">
                Unlock top-tier tractors, rotary tillers, and combine harvesters directly from vetted regional owners. Transparent daily rates, seamless booking, zero capital lockup.
              </p>

              {/* Direct Search & Filter Bar */}
              <form onSubmit={handleHeroSearch} className="bg-charcoal-900/90 border border-forest-700/80 p-2.5 rounded-2xl shadow-2xl backdrop-blur-md flex flex-col sm:flex-row items-stretch sm:items-center gap-2 max-w-xl">
                <div className="flex-1 flex items-center px-3 gap-2 border-b sm:border-b-0 sm:border-r border-forest-800 py-2 sm:py-0">
                  <Search className="w-4 h-4 text-lime-accent shrink-0" />
                  <input
                    type="text"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="Search by model or location..."
                    className="w-full bg-transparent text-xs text-ivory placeholder-sage-300/60 focus:outline-none"
                  />
                </div>

                <div className="w-full sm:w-44 px-3 py-2 sm:py-0">
                  <select
                    value={searchCategory}
                    onChange={(e) => setSearchCategory(e.target.value)}
                    className="w-full bg-transparent text-xs text-sage-100 focus:outline-none cursor-pointer"
                  >
                    <option value="" className="bg-forest-900 text-ivory">All Categories</option>
                    {Object.keys(CATEGORY_METADATA).map((cat) => (
                      <option key={cat} value={cat} className="bg-forest-900 text-ivory">
                        {CATEGORY_METADATA[cat].label}
                      </option>
                    ))}
                  </select>
                </div>

                <button
                  type="submit"
                  className="px-5 py-3 rounded-xl bg-lime-accent hover:bg-lime-hover text-forest-900 font-bold text-xs flex items-center justify-center gap-1.5 transition shadow-glow-lime shrink-0"
                >
                  <span>Explore</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </form>

              {/* Trust Metric Badges */}
              <div className="pt-4 flex items-center gap-8 text-xs text-sage-200/80">
                <div className="flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 text-lime-accent" />
                  <span>Spring Boot Protected</span>
                </div>
                <div className="flex items-center gap-2">
                  <Clock className="w-4 h-4 text-lime-accent" />
                  <span>Real-time Dispatch</span>
                </div>
                <div className="flex items-center gap-2">
                  <ShieldCheck className="w-4 h-4 text-lime-accent" />
                  <span>Zero Commission Markups</span>
                </div>
              </div>
            </motion.div>

            {/* Right Column: Hero Visual Asset Card */}
            <motion.div 
              initial={{ opacity: 0, scale: 0.95 }}
              animate={{ opacity: 1, scale: 1 }}
              transition={{ duration: 0.7, delay: 0.2 }}
              className="lg:col-span-5 relative"
            >
              <div className="relative rounded-3xl overflow-hidden border-2 border-forest-700 shadow-premium group">
                <img
                  src="https://images.unsplash.com/photo-1592982537447-7440770cbfc9?auto=format&fit=crop&w=1000&q=80"
                  alt="Modern John Deere Agro Tractor in Field"
                  className="w-full h-[440px] object-cover transition-transform duration-700 group-hover:scale-105"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-forest-900 via-forest-900/40 to-transparent"></div>

                {/* Floating Machine Feature Badge */}
                <div className="absolute bottom-6 left-6 right-6 p-4 rounded-2xl bg-charcoal-900/85 backdrop-blur-md border border-forest-700/80 flex items-center justify-between">
                  <div>
                    <div className="text-[10px] uppercase font-bold tracking-wider text-lime-accent">
                      Verified Listing
                    </div>
                    <div className="text-base font-bold text-ivory">John Deere 5310 4WD</div>
                    <div className="text-xs text-sage-200">55 HP • Dual Clutch • GPS Ready</div>
                  </div>
                  <div className="text-right">
                    <div className="text-xs text-sage-300">Daily Rate</div>
                    <div className="text-lg font-black text-lime-accent">₹2,800</div>
                  </div>
                </div>
              </div>
            </motion.div>

          </div>
        </div>
      </section>

      {/* 2. Platform Value Proposition / Trust Band */}
      <section className="bg-sage-100 border-y border-sage-200 py-8">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="grid grid-cols-2 md:grid-cols-4 gap-6 text-center">
            <div>
              <div className="text-2xl sm:text-3xl font-extrabold text-forest-900 font-display">10+</div>
              <div className="text-xs text-charcoal-700 font-medium mt-1">Specialized Ag Categories</div>
            </div>
            <div>
              <div className="text-2xl sm:text-3xl font-extrabold text-forest-900 font-display">100%</div>
              <div className="text-xs text-charcoal-700 font-medium mt-1">Vetted Machinery Owners</div>
            </div>
            <div>
              <div className="text-2xl sm:text-3xl font-extrabold text-forest-900 font-display">₹0</div>
              <div className="text-xs text-charcoal-700 font-medium mt-1">Idle Fleet Maintenance Cost</div>
            </div>
            <div>
              <div className="text-2xl sm:text-3xl font-extrabold text-forest-900 font-display">24/7</div>
              <div className="text-xs text-charcoal-700 font-medium mt-1">Agricultural Rental Support</div>
            </div>
          </div>
        </div>
      </section>

      {/* 3. Machinery Category Explorer */}
      <section id="categories" className="py-20 bg-ivory">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex flex-col md:flex-row md:items-end justify-between mb-12">
            <div>
              <div className="text-xs uppercase font-extrabold tracking-widest text-emerald-700 mb-2">
                Engineered For Every Season
              </div>
              <h2 className="font-display text-3xl sm:text-4xl font-extrabold text-forest-900">
                Explore Precision Machinery
              </h2>
            </div>
            <Link
              to="/equipment"
              className="mt-4 md:mt-0 inline-flex items-center gap-1.5 text-xs font-bold text-emerald-700 hover:text-forest-900 transition"
            >
              <span>View full directory</span>
              <ArrowRight className="w-4 h-4" />
            </Link>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {Object.keys(CATEGORY_METADATA).slice(0, 6).map((catKey) => {
              const cat = CATEGORY_METADATA[catKey];
              return (
                <Link
                  key={catKey}
                  to={`/equipment?category=${catKey}`}
                  className="group relative rounded-2xl overflow-hidden bg-white border border-sage-200 hover:border-forest-700/40 shadow-subtle hover:shadow-premium transition-all duration-300 flex flex-col justify-between"
                >
                  <div className="h-48 overflow-hidden relative">
                    <img
                      src={cat.image}
                      alt={cat.label}
                      className="w-full h-full object-cover transition-transform duration-500 group-hover:scale-105"
                    />
                    <div className="absolute top-3 right-3 px-2.5 py-1 rounded-full bg-forest-900/80 backdrop-blur-md text-[11px] font-bold text-lime-accent">
                      {cat.avgRate}
                    </div>
                  </div>

                  <div className="p-5 flex-1 flex flex-col justify-between">
                    <div>
                      <h3 className="font-display text-lg font-bold text-forest-900 group-hover:text-emerald-700 transition">
                        {cat.label}
                      </h3>
                      <p className="text-xs text-charcoal-700/80 mt-1.5 leading-relaxed line-clamp-2">
                        {cat.description}
                      </p>
                    </div>

                    <div className="pt-4 mt-4 border-t border-sage-100 flex items-center justify-between text-xs text-charcoal-700 font-semibold">
                      <span>{cat.popularPower}</span>
                      <span className="flex items-center gap-1 text-emerald-700 group-hover:translate-x-1 transition-transform">
                        Explore <ChevronRight className="w-3.5 h-3.5" />
                      </span>
                    </div>
                  </div>
                </Link>
              );
            })}
          </div>
        </div>
      </section>

      {/* 4. Live Featured Equipment Feed from Backend */}
      <section className="py-20 bg-sage-50 border-t border-sage-200">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex flex-col md:flex-row md:items-end justify-between mb-12">
            <div>
              <div className="text-xs uppercase font-extrabold tracking-widest text-emerald-700 mb-2">
                Live Inventory
              </div>
              <h2 className="font-display text-3xl sm:text-4xl font-extrabold text-forest-900">
                Ready For Immediate Deployment
              </h2>
            </div>
            <Link
              to="/equipment"
              className="mt-4 md:mt-0 px-4 py-2 rounded-xl bg-forest-900 text-ivory text-xs font-bold hover:bg-forest-800 transition"
            >
              Browse All Listings
            </Link>
          </div>

          {loading ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
              {[1, 2, 3, 4].map((i) => (
                <div key={i} className="animate-pulse bg-white rounded-2xl h-80 border border-sage-200"></div>
              ))}
            </div>
          ) : featuredEquipment.length === 0 ? (
            <div className="p-12 text-center bg-white rounded-2xl border border-sage-200">
              <p className="text-charcoal-700 font-medium">No live equipment currently posted.</p>
              <Link
                to="/register?role=EQUIPMENT_OWNER"
                className="mt-3 inline-block px-4 py-2 bg-emerald-700 text-white rounded-xl text-xs font-bold"
              >
                Be the first to list machinery
              </Link>
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
              {featuredEquipment.map((item) => (
                <Link
                  key={item.id}
                  to={`/equipment/${item.id}`}
                  className="group bg-white rounded-2xl overflow-hidden border border-sage-200 hover:border-emerald-700/40 shadow-subtle hover:shadow-premium transition-all duration-300 flex flex-col justify-between"
                >
                  <div className="h-44 overflow-hidden relative">
                    <img
                      src={getEquipmentImageUrl(item.imageUrl, item.category)}
                      alt={item.name}
                      onError={(e) => {
                        e.target.onerror = null;
                        e.target.src = (CATEGORY_METADATA[item.category] || CATEGORY_METADATA.TRACTOR).image;
                      }}
                      className="w-full h-full object-cover transition-transform duration-500 group-hover:scale-105"
                    />
                    <div className="absolute top-2.5 left-2.5 px-2 py-0.5 rounded-full bg-forest-900/80 backdrop-blur-md text-[10px] font-bold text-lime-accent uppercase">
                      {item.category}
                    </div>
                  </div>

                  <div className="p-4 flex-1 flex flex-col justify-between">
                    <div>
                      <h3 className="font-display font-bold text-sm text-forest-900 group-hover:text-emerald-700 transition truncate">
                        {item.name}
                      </h3>
                      <div className="flex items-center gap-1 text-[11px] text-charcoal-700/70 mt-1">
                        <MapPin className="w-3 h-3 text-emerald-700" />
                        <span className="truncate">
                          {[item.village, item.district, item.state].filter(Boolean).join(', ') || 'Regional Depot'}
                        </span>
                      </div>
                    </div>

                    <div className="pt-3 mt-3 border-t border-sage-100 flex items-center justify-between">
                      <div>
                        <span className="text-[10px] text-charcoal-700/60 block">Daily rate</span>
                        <span className="text-sm font-black text-forest-900">
                          ₹{item.dailyRate?.toLocaleString() || '0'}
                        </span>
                      </div>
                      <span className="px-2.5 py-1 rounded-lg bg-sage-100 text-forest-900 text-xs font-bold group-hover:bg-lime-accent transition">
                        Rent Now
                      </span>
                    </div>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </div>
      </section>

      {/* 5. How It Works Section */}
      <section id="how-it-works" className="py-24 bg-ivory">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="text-center max-w-2xl mx-auto mb-16">
            <div className="text-xs uppercase font-extrabold tracking-widest text-emerald-700 mb-2">
              Transparent Operations
            </div>
            <h2 className="font-display text-3xl sm:text-4xl font-extrabold text-forest-900">
              How Terra Works
            </h2>
            <p className="text-sm text-charcoal-700 mt-3">
              Rent high-grade machinery in 3 straightforward steps with certified Spring Boot contract governance.
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
            <div className="p-8 rounded-3xl bg-white border border-sage-200 shadow-subtle hover:shadow-premium transition">
              <div className="w-12 h-12 rounded-2xl bg-forest-900 text-lime-accent flex items-center justify-center font-display font-black text-xl mb-6 shadow-glow-lime">
                01
              </div>
              <h3 className="font-display text-lg font-bold text-forest-900 mb-2">
                Discover & Verify Specs
              </h3>
              <p className="text-xs text-charcoal-700/80 leading-relaxed">
                Filter verified tractors, seeders, and harvesters by category, horsepower, daily rental price, and field location.
              </p>
            </div>

            <div className="p-8 rounded-3xl bg-white border border-sage-200 shadow-subtle hover:shadow-premium transition">
              <div className="w-12 h-12 rounded-2xl bg-emerald-700 text-ivory flex items-center justify-center font-display font-black text-xl mb-6">
                02
              </div>
              <h3 className="font-display text-lg font-bold text-forest-900 mb-2">
                Book Dates Securely
              </h3>
              <p className="text-xs text-charcoal-700/80 leading-relaxed">
                Select your sowing or harvesting date range. The system computes exact daily totals and alerts the owner for approval.
              </p>
            </div>

            <div className="p-8 rounded-3xl bg-white border border-sage-200 shadow-subtle hover:shadow-premium transition">
              <div className="w-12 h-12 rounded-2xl bg-lime-accent text-forest-900 flex items-center justify-center font-display font-black text-xl mb-6 shadow-glow-lime">
                03
              </div>
              <h3 className="font-display text-lg font-bold text-forest-900 mb-2">
                Operate & Review
              </h3>
              <p className="text-xs text-charcoal-700/80 leading-relaxed">
                Equipment arrives on your farmland ready for duty. Once the contract concludes, submit your peer review.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* 6. Owner Fleet Call To Action */}
      <section className="py-20 bg-forest-900 text-ivory relative overflow-hidden">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 relative z-10">
          <div className="rounded-3xl bg-gradient-to-r from-forest-800 to-emerald-800 p-8 sm:p-12 border border-forest-700 flex flex-col lg:flex-row items-center justify-between gap-8">
            <div className="space-y-3 max-w-xl">
              <div className="text-xs font-bold text-lime-accent uppercase tracking-widest">
                Monetize Idle Machinery
              </div>
              <h2 className="font-display text-3xl sm:text-4xl font-black text-ivory">
                Own agricultural machinery? Put it to work.
              </h2>
              <p className="text-sm text-sage-200 leading-relaxed">
                Offset tractor maintenance and loans by leasing to verified neighboring farmers during downtime. Manage approvals with one click.
              </p>
            </div>

            <div className="flex flex-col sm:flex-row items-center gap-4 shrink-0">
              <Link
                to="/register?role=EQUIPMENT_OWNER"
                className="w-full sm:w-auto px-6 py-3.5 rounded-xl bg-lime-accent hover:bg-lime-hover text-forest-900 font-bold text-xs uppercase tracking-wider transition shadow-glow-lime text-center"
              >
                Register As Fleet Owner
              </Link>
              <Link
                to="/equipment"
                className="w-full sm:w-auto px-6 py-3.5 rounded-xl bg-forest-900/60 hover:bg-forest-900 text-ivory border border-forest-700 font-bold text-xs uppercase tracking-wider transition text-center"
              >
                Explore Marketplace
              </Link>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
};

export default LandingPage;
