import React, { useEffect, useState } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import api from '../api/axios';
import { CATEGORY_METADATA, getEquipmentImageUrl } from '../utils/equipmentImages';
import { 
  Search, 
  SlidersHorizontal, 
  MapPin, 
  ArrowUpDown, 
  Tractor, 
  CheckCircle, 
  RotateCcw,
  Sparkles
} from 'lucide-react';

const MarketplacePage = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const initialCategory = searchParams.get('category') || '';
  const initialSearch = searchParams.get('search') || '';

  const [equipmentList, setEquipmentList] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  // Filters state
  const [selectedCategory, setSelectedCategory] = useState(initialCategory);
  const [keyword, setKeyword] = useState(initialSearch);
  const [maxPrice, setMaxPrice] = useState('');
  const [sortBy, setSortBy] = useState('none'); // 'low-to-high' | 'high-to-low'

  useEffect(() => {
    fetchEquipment();
  }, []);

  const fetchEquipment = async () => {
    setLoading(true);
    setError(null);
    try {
      // Backend provides GET /api/equipment
      const res = await api.get('/equipment');
      setEquipmentList(res.data);
    } catch (err) {
      console.error('Failed to fetch equipment marketplace:', err);
      setError('Unable to load equipment inventory. Please ensure the backend is running.');
    } finally {
      setLoading(false);
    }
  };

  const handleResetFilters = () => {
    setSelectedCategory('');
    setKeyword('');
    setMaxPrice('');
    setSortBy('none');
    setSearchParams({});
  };

  // Helper to format equipment location
  const formatLocation = (item) => {
    const parts = [item.village, item.district, item.state].filter(Boolean);
    return parts.length > 0 ? parts.join(', ') : 'Regional Depot';
  };

  // Filter and sort machinery
  const filteredEquipment = equipmentList.filter((item) => {
    // 1. Category filter
    if (selectedCategory && item.category !== selectedCategory) {
      return false;
    }
    // 2. Keyword filter (name, description, village, district, state)
    if (keyword) {
      const q = keyword.toLowerCase();
      const matchName = item.name?.toLowerCase().includes(q);
      const matchDesc = item.description?.toLowerCase().includes(q);
      const matchLoc = formatLocation(item).toLowerCase().includes(q);
      if (!matchName && !matchDesc && !matchLoc) return false;
    }
    // 3. Max Price filter
    if (maxPrice && Number(item.dailyRate) > Number(maxPrice)) {
      return false;
    }
    return true;
  }).sort((a, b) => {
    if (sortBy === 'low-to-high') return Number(a.dailyRate) - Number(b.dailyRate);
    if (sortBy === 'high-to-low') return Number(b.dailyRate) - Number(a.dailyRate);
    return 0;
  });

  return (
    <div className="min-h-screen bg-ivory text-charcoal-800 py-10">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        
        {/* Header Breadcrumbs & Title */}
        <div className="mb-8">
          <div className="flex items-center gap-2 text-xs font-semibold text-emerald-700 uppercase tracking-widest mb-1">
            <Link to="/" className="hover:underline">Home</Link>
            <span>/</span>
            <span>Marketplace</span>
          </div>
          <h1 className="font-display text-3xl sm:text-4xl font-extrabold text-forest-900">
            Agricultural Machinery Marketplace
          </h1>
          <p className="text-xs sm:text-sm text-charcoal-700/80 mt-1">
            Explore certified tractors, harvest combines, and field equipment available across regional centers.
          </p>
        </div>

        {/* Filter Controls Bar */}
        <div className="bg-white rounded-2xl border border-sage-200 shadow-subtle p-5 mb-8">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            
            {/* Search Input */}
            <div className="relative">
              <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                Keywords
              </label>
              <div className="flex items-center bg-sage-50 rounded-xl px-3 border border-sage-200">
                <Search className="w-4 h-4 text-emerald-700 shrink-0" />
                <input
                  type="text"
                  value={keyword}
                  onChange={(e) => setKeyword(e.target.value)}
                  placeholder="Model, make, or town..."
                  className="w-full bg-transparent p-2 text-xs text-charcoal-800 focus:outline-none"
                />
              </div>
            </div>

            {/* Category Select */}
            <div>
              <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                Category
              </label>
              <select
                value={selectedCategory}
                onChange={(e) => setSelectedCategory(e.target.value)}
                className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
              >
                <option value="">All Categories</option>
                {Object.keys(CATEGORY_METADATA).map((catKey) => (
                  <option key={catKey} value={catKey}>
                    {CATEGORY_METADATA[catKey].label}
                  </option>
                ))}
              </select>
            </div>

            {/* Max Daily Rate */}
            <div>
              <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                Max Rate (₹/day)
              </label>
              <input
                type="number"
                value={maxPrice}
                onChange={(e) => setMaxPrice(e.target.value)}
                placeholder="e.g. 5000"
                className="w-full bg-sage-50 rounded-xl p-2 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
              />
            </div>

            {/* Sort Order */}
            <div>
              <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                Sort Pricing
              </label>
              <select
                value={sortBy}
                onChange={(e) => setSortBy(e.target.value)}
                className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
              >
                <option value="none">Default Ordering</option>
                <option value="low-to-high">Rate: Low to High</option>
                <option value="high-to-low">Rate: High to Low</option>
              </select>
            </div>
          </div>

          <div className="mt-4 pt-4 border-t border-sage-100 flex items-center justify-between">
            <span className="text-xs text-charcoal-700/80 font-medium">
              Showing <strong className="text-forest-900">{filteredEquipment.length}</strong> available machines
            </span>
            <button
              onClick={handleResetFilters}
              className="inline-flex items-center gap-1.5 text-xs font-bold text-emerald-700 hover:text-forest-900"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              Reset Filters
            </button>
          </div>
        </div>

        {/* Content Listing Grid */}
        {loading ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
            {[1, 2, 3, 4, 5, 6, 7, 8].map((n) => (
              <div key={n} className="bg-white rounded-2xl h-80 border border-sage-200 animate-pulse"></div>
            ))}
          </div>
        ) : error ? (
          <div className="p-8 bg-red-50 rounded-2xl border border-red-200 text-center">
            <p className="text-xs text-red-700 font-bold">{error}</p>
            <button
              onClick={fetchEquipment}
              className="mt-3 px-4 py-2 bg-red-600 text-white rounded-xl text-xs font-bold"
            >
              Retry
            </button>
          </div>
        ) : filteredEquipment.length === 0 ? (
          <div className="bg-white rounded-3xl border border-sage-200 p-16 text-center shadow-subtle">
            <Tractor className="w-12 h-12 text-sage-300 mx-auto mb-4" />
            <h3 className="font-display text-lg font-bold text-forest-900">
              No matching equipment found
            </h3>
            <p className="text-xs text-charcoal-700/70 max-w-md mx-auto mt-1 mb-6">
              Try adjusting your category filter, clearing your search keywords, or resetting your price ceiling.
            </p>
            <button
              onClick={handleResetFilters}
              className="px-5 py-2.5 rounded-xl bg-forest-900 text-ivory text-xs font-bold hover:bg-forest-800 transition"
            >
              Clear All Filters
            </button>
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
            {filteredEquipment.map((item) => {
              const isAvailable = item.status === 'AVAILABLE';
              return (
                <div
                  key={item.id}
                  className="bg-white rounded-2xl overflow-hidden border border-sage-200 hover:border-emerald-700/50 shadow-subtle hover:shadow-premium transition-all duration-300 flex flex-col justify-between group"
                >
                  <div className="h-48 overflow-hidden relative">
                    <img
                      src={getEquipmentImageUrl(item.imageUrl, item.category)}
                      alt={item.name}
                      className="w-full h-full object-cover transition-transform duration-500 group-hover:scale-105"
                    />
                    
                    {/* Status Pill */}
                    <div className="absolute top-2.5 left-2.5">
                      <span
                        className={`px-2.5 py-0.5 rounded-full text-[10px] font-extrabold uppercase tracking-wider backdrop-blur-md ${
                          isAvailable
                            ? 'bg-forest-900/85 text-lime-accent'
                            : 'bg-amber-900/85 text-amber-200'
                        }`}
                      >
                        {item.status}
                      </span>
                    </div>

                    {/* Category Pill */}
                    <div className="absolute top-2.5 right-2.5 px-2 py-0.5 rounded-full bg-charcoal-900/80 backdrop-blur-md text-[10px] font-bold text-sage-100">
                      {item.category}
                    </div>
                  </div>

                  <div className="p-4 flex-1 flex flex-col justify-between">
                    <div>
                      <h3 className="font-display font-bold text-base text-forest-900 group-hover:text-emerald-700 transition truncate">
                        {item.name}
                      </h3>
                      
                      <div className="flex items-center gap-1.5 text-xs text-charcoal-700/70 mt-1">
                        <MapPin className="w-3.5 h-3.5 text-emerald-700 shrink-0" />
                        <span className="truncate">{formatLocation(item)}</span>
                      </div>

                      <p className="text-xs text-charcoal-700/80 line-clamp-2 mt-2 leading-relaxed">
                        {item.description || 'Verified agricultural machinery in prime operational condition.'}
                      </p>
                    </div>

                    <div className="pt-4 mt-4 border-t border-sage-100 flex items-center justify-between">
                      <div>
                        <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block">
                          Daily Rate
                        </span>
                        <span className="text-base font-black text-forest-900">
                          ₹{item.dailyRate?.toLocaleString() || '0'}
                        </span>
                      </div>

                      <Link
                        to={`/equipment/${item.id}`}
                        className="px-3.5 py-1.5 rounded-xl bg-forest-900 text-ivory text-xs font-bold hover:bg-lime-accent hover:text-forest-900 transition shadow-sm"
                      >
                        View & Rent
                      </Link>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};

export default MarketplacePage;
