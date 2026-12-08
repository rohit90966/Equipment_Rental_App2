import React, { useEffect, useState, useMemo } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import api from '../api/axios';
import { CATEGORY_METADATA, getEquipmentImageUrl } from '../utils/equipmentImages';
import { 
  Search, 
  MapPin, 
  Tractor, 
  RotateCcw,
  Navigation,
  Map as MapIcon,
  LayoutGrid,
  Compass
} from 'lucide-react';
import { MapContainer, TileLayer, Marker, Popup, useMap } from 'react-leaflet';
import L from 'leaflet';

// Fix Leaflet's missing marker icon in bundled environments
delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon-2x.png',
  iconUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon.png',
  shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-shadow.png',
});

// Green marker for equipment listings
const equipmentMarkerIcon = L.icon({
  iconUrl: 'https://raw.githubusercontent.com/pointhi/leaflet-color-markers/master/img/marker-icon-2x-green.png',
  shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-shadow.png',
  iconSize: [25, 41],
  iconAnchor: [12, 41],
  popupAnchor: [1, -34],
  shadowSize: [41, 41]
});

// Blue marker for user's current location
const userLocationIcon = L.icon({
  iconUrl: 'https://raw.githubusercontent.com/pointhi/leaflet-color-markers/master/img/marker-icon-2x-blue.png',
  shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-shadow.png',
  iconSize: [25, 41],
  iconAnchor: [12, 41],
  popupAnchor: [1, -34],
  shadowSize: [41, 41]
});

// Haversine formula to compute great-circle distance between two GPS coordinates in km
function haversineKm(lat1, lon1, lat2, lon2) {
  const R = 6371; // Earth's mean radius in kilometres
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos((lat1 * Math.PI) / 180) *
      Math.cos((lat2 * Math.PI) / 180) *
      Math.sin(dLon / 2) *
      Math.sin(dLon / 2);
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  return Math.round(R * c * 10) / 10; // Rounded to 1 decimal place
}

// Component to dynamically fit all markers in map view
function MapBoundsUpdater({ center, items }) {
  const map = useMap();
  useEffect(() => {
    if (center) {
      map.setView(center, 10);
    } else if (items && items.length > 0) {
      const validPoints = items
        .filter((i) => i.latitude && i.longitude)
        .map((i) => [i.latitude, i.longitude]);
      if (validPoints.length > 0) {
        const bounds = L.latLngBounds(validPoints);
        map.fitBounds(bounds, { padding: [50, 50], maxZoom: 12 });
      }
    }
  }, [center, items, map]);
  return null;
}

const MarketplacePage = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const initialCategory = searchParams.get('category') || '';
  const initialSearch = searchParams.get('search') || '';

  const [equipmentList, setEquipmentList] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  // Filters state — DEFAULT SORT IS BY DISTANCE
  const [selectedCategory, setSelectedCategory] = useState(initialCategory);
  const [keyword, setKeyword] = useState(initialSearch);
  const [maxPrice, setMaxPrice] = useState('');
  const [sortBy, setSortBy] = useState('distance'); // 'distance' (default) | 'low-to-high' | 'high-to-low' | 'none'

  // Automatic Geolocation State (no button required)
  const [userCoords, setUserCoords] = useState(null); // { lat, lng }
  const [locationStatus, setLocationStatus] = useState('detecting'); // 'detecting' | 'resolved' | 'unavailable'

  // View Mode: 'grid' or 'split' (map + list)
  const [viewMode, setViewMode] = useState('grid');
  const [selectedEquipmentForPopup, setSelectedEquipmentForPopup] = useState(null);

  // 1. Fetch equipment from backend on mount
  useEffect(() => {
    fetchEquipment();
  }, []);

  // 2. Automatically request user location on page load (without any button)
  useEffect(() => {
    if (!navigator.geolocation) {
      setLocationStatus('unavailable');
      return;
    }

    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setUserCoords({
          lat: pos.coords.latitude,
          lng: pos.coords.longitude,
        });
        setLocationStatus('resolved');
      },
      (err) => {
        console.warn('Geolocation not granted or unavailable:', err.message);
        setLocationStatus('unavailable');
      },
      { enableHighAccuracy: true, timeout: 10000, maximumAge: 300000 }
    );
  }, []);

  const fetchEquipment = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await api.get('/equipment');
      setEquipmentList(res.data);
    } catch (err) {
      console.error('Failed to fetch equipment:', err);
      setError('Unable to load equipment inventory. Please ensure the backend is running.');
    } finally {
      setLoading(false);
    }
  };

  const handleResetFilters = () => {
    setSelectedCategory('');
    setKeyword('');
    setMaxPrice('');
    setSortBy('distance');
    setSearchParams({});
  };

  const formatLocation = (item) => {
    if (item.pickupAddress) return item.pickupAddress;
    const parts = [item.village, item.district, item.state].filter(Boolean);
    return parts.length > 0 ? parts.join(', ') : 'Regional Depot';
  };

  // 3. Automatically enrich equipment with distance relative to userCoords
  const enrichedEquipment = useMemo(() => {
    return equipmentList.map((item) => {
      if (userCoords && item.latitude != null && item.longitude != null) {
        const dist = haversineKm(userCoords.lat, userCoords.lng, item.latitude, item.longitude);
        return { ...item, distanceKm: dist };
      }
      return item;
    });
  }, [equipmentList, userCoords]);

  // 4. Filter and sort equipment — default sort by distance (nearest first)
  const filteredEquipment = useMemo(() => {
    return enrichedEquipment
      .filter((item) => {
        // Category filter
        if (selectedCategory && item.category !== selectedCategory) {
          return false;
        }
        // Keyword filter
        if (keyword) {
          const q = keyword.toLowerCase();
          const matchName = item.name?.toLowerCase().includes(q);
          const matchDesc = item.description?.toLowerCase().includes(q);
          const matchLoc = formatLocation(item).toLowerCase().includes(q);
          if (!matchName && !matchDesc && !matchLoc) return false;
        }
        // Max Price filter
        if (maxPrice && Number(item.dailyRate) > Number(maxPrice)) {
          return false;
        }
        return true;
      })
      .sort((a, b) => {
        if (sortBy === 'distance') {
          // Items with calculated distance come first, sorted ascending (nearest first)
          const distA = a.distanceKm != null ? a.distanceKm : Infinity;
          const distB = b.distanceKm != null ? b.distanceKm : Infinity;
          if (distA !== distB) return distA - distB;
          return (a.id || 0) - (b.id || 0);
        }
        if (sortBy === 'low-to-high') return Number(a.dailyRate) - Number(b.dailyRate);
        if (sortBy === 'high-to-low') return Number(b.dailyRate) - Number(a.dailyRate);
        return 0;
      });
  }, [enrichedEquipment, selectedCategory, keyword, maxPrice, sortBy]);

  // Equipment with valid coordinates for Leaflet Map
  const mapItems = useMemo(() => {
    return filteredEquipment.filter((item) => item.latitude != null && item.longitude != null);
  }, [filteredEquipment]);

  const defaultCenter = userCoords
    ? [userCoords.lat, userCoords.lng]
    : mapItems.length > 0
    ? [mapItems[0].latitude, mapItems[0].longitude]
    : [20.5937, 78.9629];

  return (
    <div className="min-h-screen bg-ivory text-charcoal-800 py-8">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 space-y-6">
        
        {/* Header Breadcrumbs & Title */}
        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
          <div>
            <div className="flex items-center gap-2 text-xs font-semibold text-emerald-700 uppercase tracking-widest mb-1">
              <Link to="/" className="hover:underline">Home</Link>
              <span>/</span>
              <span>Marketplace</span>
            </div>
            <h1 className="font-display text-3xl sm:text-4xl font-extrabold text-forest-900">
              Agricultural Machinery Marketplace
            </h1>
            <p className="text-xs sm:text-sm text-charcoal-700/80 mt-1 flex items-center gap-1.5 flex-wrap">
              <span>Verified tractors, harvesters, and implements.</span>
              {locationStatus === 'resolved' && (
                <span className="inline-flex items-center gap-1 font-bold text-emerald-800 bg-emerald-50 px-2 py-0.5 rounded-full border border-emerald-200 text-[11px]">
                  <span className="w-1.5 h-1.5 rounded-full bg-emerald-600 animate-pulse"></span>
                  Sorted by distance from your location
                </span>
              )}
            </p>
          </div>

          {/* View Mode Toggle: Grid vs Map & List */}
          <div className="flex bg-white rounded-xl p-1 border border-sage-200 shadow-sm self-start md:self-auto">
            <button
              onClick={() => setViewMode('grid')}
              className={`px-3 py-1.5 rounded-lg text-xs font-bold transition flex items-center gap-1.5 ${
                viewMode === 'grid'
                  ? 'bg-forest-900 text-ivory'
                  : 'text-charcoal-700 hover:text-forest-900'
              }`}
            >
              <LayoutGrid className="w-3.5 h-3.5" />
              <span>Grid</span>
            </button>
            <button
              onClick={() => setViewMode('split')}
              className={`px-3 py-1.5 rounded-lg text-xs font-bold transition flex items-center gap-1.5 ${
                viewMode === 'split'
                  ? 'bg-forest-900 text-ivory'
                  : 'text-charcoal-700 hover:text-forest-900'
              }`}
            >
              <MapIcon className="w-3.5 h-3.5" />
              <span>Map & List</span>
            </button>
          </div>
        </div>

        {/* Filter Controls Bar */}
        <div className="bg-white rounded-2xl border border-sage-200 shadow-subtle p-5">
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
                  placeholder="Model, make, or location..."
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

            {/* Sort Order — DEFAULT: Nearest First */}
            <div>
              <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                Sort Order
              </label>
              <select
                value={sortBy}
                onChange={(e) => setSortBy(e.target.value)}
                className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
              >
                <option value="distance">Distance: Nearest First (Default)</option>
                <option value="low-to-high">Daily Rate: Low to High</option>
                <option value="high-to-low">Daily Rate: High to Low</option>
                <option value="none">Standard Inventory</option>
              </select>
            </div>
          </div>

          <div className="mt-4 pt-4 border-t border-sage-100 flex items-center justify-between">
            <span className="text-xs text-charcoal-700/80 font-medium">
              Showing <strong className="text-forest-900">{filteredEquipment.length}</strong> machines
              {userCoords && ' (ordered by proximity)'}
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

        {/* Content Section: Grid View vs Split Map View */}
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
              Try clearing your search keywords or adjusting your category/price ceiling.
            </p>
            <button
              onClick={handleResetFilters}
              className="px-5 py-2.5 rounded-xl bg-forest-900 text-ivory text-xs font-bold hover:bg-forest-800 transition"
            >
              Clear All Filters
            </button>
          </div>
        ) : viewMode === 'split' ? (
          /* Split View: Left List (5 cols), Right Map (7 cols) */
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
            
            {/* List Column (sorted by distance) */}
            <div className="lg:col-span-5 space-y-4 max-h-[720px] overflow-y-auto pr-1">
              {filteredEquipment.map((item) => {
                const hasGps = item.latitude != null && item.longitude != null;

                return (
                  <div
                    key={item.id}
                    className="bg-white rounded-2xl p-4 border border-sage-200 hover:border-emerald-700/50 shadow-subtle transition flex gap-4 cursor-pointer"
                    onClick={() => setSelectedEquipmentForPopup(item)}
                  >
                    <div className="w-28 h-28 rounded-xl overflow-hidden shrink-0 relative bg-forest-900">
                      <img
                        src={getEquipmentImageUrl(item.imageUrl, item.category)}
                        alt={item.name}
                        onError={(e) => {
                          e.target.onerror = null;
                          e.target.src = (CATEGORY_METADATA[item.category] || CATEGORY_METADATA.TRACTOR).image;
                        }}
                        className="w-full h-full object-cover"
                      />
                      {item.distanceKm != null && (
                        <div className="absolute bottom-1.5 left-1.5 px-2 py-0.5 rounded-md bg-forest-900/90 text-[10px] font-extrabold text-lime-accent backdrop-blur-sm">
                          {item.distanceKm.toFixed(1)} km
                        </div>
                      )}
                    </div>

                    <div className="flex-1 flex flex-col justify-between">
                      <div>
                        <div className="flex items-center justify-between">
                          <span className="text-[10px] uppercase font-bold text-emerald-800 bg-emerald-50 px-2 py-0.5 rounded-md">
                            {item.category}
                          </span>
                          <span className="text-xs font-black text-forest-900">
                            ₹{item.dailyRate?.toLocaleString()} / day
                          </span>
                        </div>
                        <h4 className="font-display font-bold text-sm text-forest-900 mt-1 truncate">
                          {item.name}
                        </h4>
                        <div className="flex items-center gap-1 text-[11px] text-charcoal-700/70 mt-1">
                          <MapPin className="w-3 h-3 text-emerald-700 shrink-0" />
                          <span className="truncate">{formatLocation(item)}</span>
                        </div>
                      </div>

                      <div className="pt-2 border-t border-sage-100 flex items-center justify-between">
                        {hasGps && (
                          <a
                            href={`https://www.google.com/maps/dir/?api=1&destination=${item.latitude},${item.longitude}`}
                            target="_blank"
                            rel="noopener noreferrer"
                            onClick={(e) => e.stopPropagation()}
                            className="inline-flex items-center gap-1 text-[11px] text-emerald-800 hover:text-emerald-950 font-bold"
                          >
                            <Navigation className="w-3 h-3" />
                            <span>Route</span>
                          </a>
                        )}
                        <Link
                          to={`/equipment/${item.id}`}
                          onClick={(e) => e.stopPropagation()}
                          className="px-3 py-1 bg-forest-900 text-ivory text-xs font-bold rounded-lg hover:bg-forest-800 transition ml-auto"
                        >
                          Details
                        </Link>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>

            {/* Sticky Interactive Map Column */}
            <div className="lg:col-span-7 sticky top-24 rounded-3xl overflow-hidden border-2 border-sage-200 shadow-premium h-[720px] bg-sage-50 relative z-0">
              <MapContainer
                center={defaultCenter}
                zoom={10}
                scrollWheelZoom={true}
                style={{ height: '100%', width: '100%' }}
              >
                <TileLayer
                  attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
                  url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
                />

                <MapBoundsUpdater
                  center={selectedEquipmentForPopup && selectedEquipmentForPopup.latitude ? [selectedEquipmentForPopup.latitude, selectedEquipmentForPopup.longitude] : null}
                  items={mapItems}
                />

                {/* User's Current Location Marker */}
                {userCoords && (
                  <Marker position={[userCoords.lat, userCoords.lng]} icon={userLocationIcon}>
                    <Popup>
                      <div className="text-xs p-1">
                        <p className="font-bold text-forest-900">Your Location</p>
                        <p className="text-[11px] text-charcoal-700">Reference point for sorting machinery</p>
                      </div>
                    </Popup>
                  </Marker>
                )}

                {/* Equipment Markers */}
                {mapItems.map((eq) => (
                  <Marker
                    key={eq.id}
                    position={[eq.latitude, eq.longitude]}
                    icon={equipmentMarkerIcon}
                    eventHandlers={{
                      click: () => setSelectedEquipmentForPopup(eq),
                    }}
                  >
                    <Popup>
                      <div className="w-52 p-1 space-y-2 text-xs">
                        <div className="h-24 rounded-lg overflow-hidden relative">
                          <img
                            src={getEquipmentImageUrl(eq.imageUrl, eq.category)}
                            alt={eq.name}
                            onError={(e) => {
                              e.target.onerror = null;
                              e.target.src = (CATEGORY_METADATA[eq.category] || CATEGORY_METADATA.TRACTOR).image;
                            }}
                            className="w-full h-full object-cover"
                          />
                          {eq.distanceKm != null && (
                            <span className="absolute bottom-1 right-1 px-1.5 py-0.5 rounded bg-forest-900/90 text-lime-accent text-[10px] font-bold">
                              {eq.distanceKm.toFixed(1)} km away
                            </span>
                          )}
                        </div>
                        <div>
                          <h4 className="font-bold text-forest-900 text-sm leading-tight">{eq.name}</h4>
                          <p className="text-[11px] text-charcoal-700/80 truncate mt-0.5">{formatLocation(eq)}</p>
                          <p className="font-black text-emerald-800 mt-1">₹{eq.dailyRate?.toLocaleString()} / day</p>
                        </div>
                        <div className="flex items-center gap-1.5 pt-1 border-t border-sage-100">
                          <a
                            href={`https://www.google.com/maps/dir/?api=1&destination=${eq.latitude},${eq.longitude}`}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="flex-1 text-center py-1 bg-sage-100 hover:bg-sage-200 text-forest-900 font-bold rounded text-[11px] transition flex items-center justify-center gap-1"
                          >
                            <Navigation className="w-3 h-3" />
                            <span>Navigate</span>
                          </a>
                          <Link
                            to={`/equipment/${eq.id}`}
                            className="flex-1 text-center py-1 bg-forest-900 hover:bg-forest-800 text-ivory font-bold rounded text-[11px] transition"
                          >
                            View
                          </Link>
                        </div>
                      </div>
                    </Popup>
                  </Marker>
                ))}
              </MapContainer>
            </div>

          </div>
        ) : (
          /* Standard Card Grid View (sorted by distance by default) */
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
            {filteredEquipment.map((item) => {
              const isAvailable = item.status === 'AVAILABLE';
              const hasGps = item.latitude != null && item.longitude != null;

              return (
                <div
                  key={item.id}
                  className="bg-white rounded-2xl overflow-hidden border border-sage-200 hover:border-emerald-700/50 shadow-subtle hover:shadow-premium transition-all duration-300 flex flex-col justify-between group"
                >
                  <div className="h-48 overflow-hidden relative">
                    <img
                      src={getEquipmentImageUrl(item.imageUrl, item.category)}
                      alt={item.name}
                      onError={(e) => {
                        e.target.onerror = null;
                        e.target.src = (CATEGORY_METADATA[item.category] || CATEGORY_METADATA.TRACTOR).image;
                      }}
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

                    {/* Distance Badge (automatically displayed) */}
                    {item.distanceKm != null && (
                      <div className="absolute bottom-2.5 right-2.5 px-2.5 py-0.5 rounded-full bg-forest-900/90 text-lime-accent font-extrabold text-[10px] backdrop-blur-sm shadow-sm flex items-center gap-1">
                        <Navigation className="w-3 h-3" />
                        <span>{item.distanceKm.toFixed(1)} km away</span>
                      </div>
                    )}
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

                      <div className="flex items-center gap-1.5">
                        {hasGps && (
                          <a
                            href={`https://www.google.com/maps/dir/?api=1&destination=${item.latitude},${item.longitude}`}
                            target="_blank"
                            rel="noopener noreferrer"
                            title="Get directions in external map"
                            className="p-1.5 rounded-lg border border-sage-200 text-emerald-800 hover:bg-sage-50 transition"
                          >
                            <Navigation className="w-3.5 h-3.5" />
                          </a>
                        )}
                        <Link
                          to={`/equipment/${item.id}`}
                          className="px-3.5 py-1.5 rounded-xl bg-forest-900 text-ivory text-xs font-bold hover:bg-lime-accent hover:text-forest-900 transition shadow-sm"
                        >
                          View & Rent
                        </Link>
                      </div>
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
