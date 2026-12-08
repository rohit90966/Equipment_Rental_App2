import React, { useState, useEffect, useRef } from 'react';
import { MapContainer, TileLayer, Marker, useMap, useMapEvents } from 'react-leaflet';
import L from 'leaflet';
import { MapPin, Navigation, Loader2 } from 'lucide-react';

// Fix Leaflet's missing marker icon in Vite/Webpack builds
delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon-2x.png',
  iconUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon.png',
  shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-shadow.png',
});

// Custom farm marker icon
const farmMarkerIcon = L.icon({
  iconUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon.png',
  iconRetinaUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon-2x.png',
  shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-shadow.png',
  iconSize: [25, 41],
  iconAnchor: [12, 41],
  popupAnchor: [1, -34],
  shadowSize: [41, 41]
});

// Default center: India center (approx Nagpur / central agricultural zone)
const DEFAULT_CENTER = [20.5937, 78.9629];
const DEFAULT_ZOOM = 5;

// Component to smoothly pan the map when position updates
function ChangeView({ center, zoom }) {
  const map = useMap();
  useEffect(() => {
    if (center && center[0] && center[1]) {
      map.setView(center, zoom || 14);
    }
  }, [center, zoom, map]);
  return null;
}

// Click on map to reposition marker
function MapClickHandler({ onLocationSelect }) {
  useMapEvents({
    click(e) {
      onLocationSelect(e.latlng.lat, e.latlng.lng);
    },
  });
  return null;
}

export default function LocationPicker({
  latitude,
  longitude,
  pickupAddress,
  onChange,
  disabled = false,
}) {
  const [position, setPosition] = useState(
    latitude && longitude ? [Number(latitude), Number(longitude)] : null
  );
  const [address, setAddress] = useState(pickupAddress || '');
  const [isLocating, setIsLocating] = useState(false);
  const [isGeocoding, setIsGeocoding] = useState(false);
  const [geoError, setGeoError] = useState(null);
  const markerRef = useRef(null);

  useEffect(() => {
    if (latitude && longitude) {
      setPosition([Number(latitude), Number(longitude)]);
    }
  }, [latitude, longitude]);

  useEffect(() => {
    if (pickupAddress !== undefined) {
      setAddress(pickupAddress || '');
    }
  }, [pickupAddress]);

  // Reverse geocode via OpenStreetMap Nominatim
  const reverseGeocode = async (lat, lng) => {
    setIsGeocoding(true);
    setGeoError(null);
    try {
      const response = await fetch(
        `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${lat}&lon=${lng}`,
        {
          headers: {
            'Accept': 'application/json',
          },
        }
      );
      if (response.ok) {
        const data = await response.json();
        const displayAddress = data.display_name || `${lat.toFixed(6)}, ${lng.toFixed(6)}`;
        setAddress(displayAddress);
        onChange({
          latitude: Number(lat.toFixed(6)),
          longitude: Number(lng.toFixed(6)),
          pickupAddress: displayAddress,
        });
      } else {
        // Fallback without address update if API fails
        onChange({
          latitude: Number(lat.toFixed(6)),
          longitude: Number(lng.toFixed(6)),
          pickupAddress: address,
        });
      }
    } catch (err) {
      console.warn('Reverse geocoding failed:', err);
      onChange({
        latitude: Number(lat.toFixed(6)),
        longitude: Number(lng.toFixed(6)),
        pickupAddress: address,
      });
    } finally {
      setIsGeocoding(false);
    }
  };

  // Browser Geolocation
  const handleUseCurrentLocation = () => {
    if (!navigator.geolocation) {
      setGeoError('Geolocation is not supported by your browser.');
      return;
    }

    setIsLocating(true);
    setGeoError(null);

    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const lat = pos.coords.latitude;
        const lng = pos.coords.longitude;
        setPosition([lat, lng]);
        reverseGeocode(lat, lng);
        setIsLocating(false);
      },
      (err) => {
        setIsLocating(false);
        if (err.code === 1) {
          setGeoError('Location permission was denied. Please pick on the map or type address manually.');
        } else {
          setGeoError('Could not determine your location. Please pick on the map manually.');
        }
      },
      { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
    );
  };

  // Handle marker drag end
  const handleMarkerDragEnd = () => {
    const marker = markerRef.current;
    if (marker != null) {
      const newPos = marker.getLatLng();
      setPosition([newPos.lat, newPos.lng]);
      reverseGeocode(newPos.lat, newPos.lng);
    }
  };

  // Handle map click
  const handleMapClick = (lat, lng) => {
    if (disabled) return;
    setPosition([lat, lng]);
    reverseGeocode(lat, lng);
  };

  // Handle manual address input change
  const handleAddressChange = (e) => {
    const newAddress = e.target.value;
    setAddress(newAddress);
    onChange({
      latitude: position ? Number(position[0].toFixed(6)) : null,
      longitude: position ? Number(position[1].toFixed(6)) : null,
      pickupAddress: newAddress,
    });
  };

  return (
    <div className="space-y-3">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
        <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700">
          Equipment Pickup Location (GPS & Address)
        </label>
        <button
          type="button"
          onClick={handleUseCurrentLocation}
          disabled={disabled || isLocating}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-emerald-50 hover:bg-emerald-100 text-emerald-800 text-xs font-bold transition border border-emerald-200 disabled:opacity-50"
        >
          {isLocating ? (
            <>
              <Loader2 className="w-3.5 h-3.5 animate-spin" />
              <span>Detecting GPS...</span>
            </>
          ) : (
            <>
              <Navigation className="w-3.5 h-3.5 text-emerald-700" />
              <span>Use my current location</span>
            </>
          )}
        </button>
      </div>

      {geoError && (
        <div className="p-2.5 bg-amber-50 text-amber-800 text-xs rounded-xl border border-amber-200">
          {geoError}
        </div>
      )}

      {/* Leaflet Map */}
      <div className="rounded-2xl overflow-hidden border border-sage-200 h-64 w-full relative z-0">
        <MapContainer
          center={position || DEFAULT_CENTER}
          zoom={position ? 14 : DEFAULT_ZOOM}
          scrollWheelZoom={false}
          style={{ height: '100%', width: '100%' }}
        >
          <TileLayer
            attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
            url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
          />
          {position && (
            <>
              <ChangeView center={position} zoom={14} />
              <Marker
                position={position}
                draggable={!disabled}
                eventHandlers={{
                  dragend: handleMarkerDragEnd,
                }}
                ref={markerRef}
                icon={farmMarkerIcon}
              />
            </>
          )}
          <MapClickHandler onLocationSelect={handleMapClick} />
        </MapContainer>

        {isGeocoding && (
          <div className="absolute top-2 right-2 z-[1000] bg-white/90 backdrop-blur-sm px-2.5 py-1 rounded-lg text-[10px] font-bold text-forest-900 shadow-sm flex items-center gap-1.5">
            <Loader2 className="w-3 h-3 animate-spin text-emerald-700" />
            Resolving address...
          </div>
        )}
      </div>

      <p className="text-[11px] text-charcoal-700/60">
        Tip: Click on the map or drag the pin to set the exact machinery pickup spot.
      </p>

      {/* Coordinates readout + manual address input */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
        <div>
          <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block mb-0.5">
            Coordinates
          </span>
          <div className="p-2 bg-sage-50 rounded-xl border border-sage-200 text-forest-900 font-mono text-[11px]">
            {position ? (
              `${position[0].toFixed(5)}, ${position[1].toFixed(5)}`
            ) : (
              <span className="text-charcoal-700/40">Not set (click map)</span>
            )}
          </div>
        </div>
        <div>
          <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block mb-0.5">
            Pickup Address / Landmark
          </span>
          <input
            type="text"
            value={address}
            onChange={handleAddressChange}
            disabled={disabled}
            placeholder="e.g. Near Kisan Mandi, Pune-Solapur Highway"
            className="w-full bg-sage-50 rounded-xl p-2 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
          />
        </div>
      </div>
    </div>
  );
}
