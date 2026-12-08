import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/axios';
import { useAuth } from '../context/AuthContext';
import { CATEGORY_METADATA, getEquipmentImageUrl } from '../utils/equipmentImages';
import { 
  PlusCircle, 
  Tractor, 
  Calendar, 
  Check, 
  X, 
  MapPin, 
  Clock, 
  Upload, 
  AlertCircle,
  Play,
  CheckCircle2,
  Trash2,
  Images
} from 'lucide-react';
import LocationPicker from '../components/LocationPicker';

const OwnerDashboard = () => {
  const { user } = useAuth();
  const [myEquipment, setMyEquipment] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  // New Equipment Modal
  const [modalOpen, setModalOpen] = useState(false);
  const [formName, setFormName] = useState('');
  const [formCategory, setFormCategory] = useState('TRACTOR');
  const [formDailyRate, setFormDailyRate] = useState('');
  const [formSecurityDeposit, setFormSecurityDeposit] = useState('0');
  const [formVillage, setFormVillage] = useState('');
  const [formDistrict, setFormDistrict] = useState('');
  const [formState, setFormState] = useState('');
  const [formPostalCode, setFormPostalCode] = useState('');
  const [formDescription, setFormDescription] = useState('');
  const [formLatitude, setFormLatitude] = useState(null);
  const [formLongitude, setFormLongitude] = useState(null);
  const [formPickupAddress, setFormPickupAddress] = useState('');
  const [formImageFiles, setFormImageFiles] = useState([]); // Multiple images
  const [formSubmitting, setFormSubmitting] = useState(false);
  const [formError, setFormError] = useState(null);

  // Bookings on owner's fleet
  const [fleetBookings, setFleetBookings] = useState([]);
  const [statusActionLoading, setStatusActionLoading] = useState(null);

  useEffect(() => {
    loadOwnerData();
  }, []);

  const loadOwnerData = async () => {
    setLoading(true);
    try {
      // 1. Fetch owner equipment via GET /api/equipment/my-equipment
      const eqRes = await api.get('/equipment/my-equipment');
      setMyEquipment(eqRes.data);

      // 2. Fetch all bookings for each equipment
      const allBookings = [];
      for (const eq of eqRes.data) {
        try {
          const bRes = await api.get(`/bookings/equipment/${eq.id}`);
          if (Array.isArray(bRes.data)) {
            allBookings.push(...bRes.data.map((b) => ({ ...b, equipmentName: eq.name })));
          }
        } catch (e) {
          // No bookings or not permitted
        }
      }
      setFleetBookings(allBookings);
    } catch (err) {
      console.error('Failed to load owner fleet:', err);
      setError('Could not retrieve your equipment fleet.');
    } finally {
      setLoading(false);
    }
  };

  // Add Equipment Form Submit (multipart/form-data)
  // Backend endpoint: POST /api/equipment matching EquipmentCreateRequest
  const handleCreateEquipment = async (e) => {
    e.preventDefault();
    setFormSubmitting(true);
    setFormError(null);

    try {
      const formData = new FormData();
      formData.append('name', formName.trim());
      formData.append('category', formCategory);
      formData.append('dailyRate', formDailyRate);
      if (formSecurityDeposit) {
        formData.append('securityDeposit', formSecurityDeposit);
      }
      formData.append('village', formVillage.trim());
      formData.append('district', formDistrict.trim());
      formData.append('state', formState.trim());
      if (formPostalCode.trim()) {
        formData.append('postalCode', formPostalCode.trim());
      }
      formData.append('description', formDescription.trim());

      // GPS Coordinates & Pickup Address
      if (formLatitude != null) {
        formData.append('latitude', formLatitude);
      }
      if (formLongitude != null) {
        formData.append('longitude', formLongitude);
      }
      if (formPickupAddress.trim()) {
        formData.append('pickupAddress', formPickupAddress.trim());
      }

      // First image as primary image
      if (formImageFiles.length > 0) {
        formData.append('image', formImageFiles[0]);
      }

      const res = await api.post('/equipment', formData, {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      });

      const createdEquipment = res.data;

      // Upload remaining photos (if any) to POST /api/equipment/{id}/images
      if (formImageFiles.length > 1 && createdEquipment?.id) {
        for (let i = 1; i < formImageFiles.length; i++) {
          try {
            const imgData = new FormData();
            imgData.append('image', formImageFiles[i]);
            await api.post(`/equipment/${createdEquipment.id}/images`, imgData, {
              headers: { 'Content-Type': 'multipart/form-data' },
            });
          } catch (uploadErr) {
            console.warn(`Failed to upload secondary image #${i}:`, uploadErr);
          }
        }
      }

      // Reset form & close modal
      setFormName('');
      setFormDailyRate('');
      setFormSecurityDeposit('0');
      setFormVillage('');
      setFormDistrict('');
      setFormState('');
      setFormPostalCode('');
      setFormDescription('');
      setFormLatitude(null);
      setFormLongitude(null);
      setFormPickupAddress('');
      setFormImageFiles([]);
      setModalOpen(false);

      // Reload fleet list
      await loadOwnerData();
    } catch (err) {
      console.error('Create equipment failed:', err);
      // Backend GlobalExceptionHandler returns validationErrors map or message
      const valErrors = err.response?.data?.validationErrors;
      let errorMsg = err.response?.data?.message || 'Failed to add equipment.';
      if (valErrors && typeof valErrors === 'object') {
        const errorList = Object.entries(valErrors).map(([field, msg]) => `${field}: ${msg}`);
        errorMsg = errorList.join(' | ');
      }
      setFormError(errorMsg);
    } finally {
      setFormSubmitting(false);
    }
  };

  // Format location helper
  const formatLocation = (eq) => {
    const parts = [eq.village, eq.district, eq.state].filter(Boolean);
    return parts.length > 0 ? parts.join(', ') : 'Regional Depot';
  };

  // Owner status update on bookings: PUT /api/bookings/{id}/status
  const handleUpdateBookingStatus = async (bookingId, newStatus) => {
    setStatusActionLoading(bookingId);
    try {
      await api.put(`/bookings/${bookingId}/status`, { status: newStatus }, {
        params: { status: newStatus },
      });
      await loadOwnerData();
    } catch (err) {
      alert(err.response?.data?.message || 'Status transition not permitted.');
    } finally {
      setStatusActionLoading(null);
    }
  };

  return (
    <div className="min-h-screen bg-ivory text-charcoal-800 py-10">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 space-y-10">
        
        {/* Header Strip */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-6 border-b border-sage-200">
          <div>
            <div className="text-xs font-bold uppercase tracking-wider text-emerald-700">
              Fleet Owner Hub
            </div>
            <h1 className="font-display text-3xl font-extrabold text-forest-900">
              Machinery Fleet Operations
            </h1>
            <p className="text-xs sm:text-sm text-charcoal-700/80">
              Manage equipment listings, track rental requests, and authorize field deployments.
            </p>
          </div>

          <button
            onClick={() => setModalOpen(true)}
            className="px-4 py-2.5 rounded-xl bg-lime-accent hover:bg-lime-hover text-forest-900 font-bold text-xs flex items-center gap-1.5 transition shadow-glow-lime"
          >
            <PlusCircle className="w-4 h-4 text-forest-900" />
            Add New Machinery
          </button>
        </div>

        {/* Section 1: Fleet Equipment Grid */}
        <div>
          <div className="flex items-center justify-between mb-6">
            <h2 className="font-display text-xl font-bold text-forest-900">
              My Machinery Listings ({myEquipment.length})
            </h2>
          </div>

          {loading ? (
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-6">
              {[1, 2, 3].map((n) => (
                <div key={n} className="bg-white rounded-2xl h-64 border border-sage-200 animate-pulse"></div>
              ))}
            </div>
          ) : myEquipment.length === 0 ? (
            <div className="p-12 text-center bg-white rounded-3xl border border-sage-200 shadow-subtle">
              <Tractor className="w-12 h-12 text-sage-300 mx-auto mb-3" />
              <h3 className="font-display text-base font-bold text-forest-900">
                No equipment listed in your fleet
              </h3>
              <p className="text-xs text-charcoal-700/70 max-w-sm mx-auto mt-1 mb-5">
                Register your tractors, harvesters, or implements to begin earning daily rental income.
              </p>
              <button
                onClick={() => setModalOpen(true)}
                className="px-4 py-2 bg-forest-900 text-ivory rounded-xl text-xs font-bold"
              >
                List Your First Machine
              </button>
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {myEquipment.map((eq) => (
                <div
                  key={eq.id}
                  className="bg-white rounded-2xl overflow-hidden border border-sage-200 shadow-subtle flex flex-col justify-between"
                >
                  <div className="h-44 overflow-hidden relative">
                    <img
                      src={getEquipmentImageUrl(eq.imageUrl, eq.category)}
                      alt={eq.name}
                      onError={(e) => {
                        e.target.onerror = null;
                        e.target.src = (CATEGORY_METADATA[eq.category] || CATEGORY_METADATA.TRACTOR).image;
                      }}
                      className="w-full h-full object-cover"
                    />
                    <div className="absolute top-2.5 left-2.5 px-2 py-0.5 rounded-full bg-forest-900/85 backdrop-blur-md text-[10px] font-bold text-lime-accent">
                      {eq.status}
                    </div>
                    <div className="absolute top-2.5 right-2.5 px-2 py-0.5 rounded-full bg-charcoal-900/80 backdrop-blur-md text-[10px] font-bold text-sage-100">
                      {eq.category}
                    </div>
                  </div>

                  <div className="p-4 flex-1 flex flex-col justify-between">
                    <div>
                      <h3 className="font-display font-bold text-base text-forest-900 truncate">
                        {eq.name}
                      </h3>
                      <div className="flex items-center gap-1 text-xs text-charcoal-700/70 mt-1">
                        <MapPin className="w-3.5 h-3.5 text-emerald-700 shrink-0" />
                        <span className="truncate">{formatLocation(eq)}</span>
                      </div>
                    </div>

                    <div className="pt-3 mt-3 border-t border-sage-100 flex items-center justify-between">
                      <div>
                        <span className="text-[10px] text-charcoal-700/60 block">Daily Rate</span>
                        <span className="text-base font-black text-forest-900">
                          ₹{eq.dailyRate?.toLocaleString()}
                        </span>
                      </div>

                      <Link
                        to={`/equipment/${eq.id}`}
                        className="px-3 py-1.5 rounded-lg bg-sage-100 hover:bg-forest-900 hover:text-ivory text-xs font-bold transition"
                      >
                        Public View
                      </Link>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Section 2: Incoming Rental Booking Requests */}
        <div className="bg-white rounded-3xl border border-sage-200 shadow-subtle overflow-hidden">
          <div className="p-6 border-b border-sage-100 flex items-center justify-between">
            <div>
              <h2 className="font-display text-lg font-bold text-forest-900">
                Incoming Rental Requests & Status Control
              </h2>
              <p className="text-xs text-charcoal-700/70">
                Approve, reject, or mark active deployments for your equipment fleet.
              </p>
            </div>
            <span className="text-xs font-semibold text-charcoal-700/60">
              {fleetBookings.length} Requests
            </span>
          </div>

          {fleetBookings.length === 0 ? (
            <div className="p-12 text-center text-xs text-charcoal-700/60">
              No booking requests received for your fleet yet.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="bg-sage-50/70 text-charcoal-700/80 font-bold uppercase tracking-wider text-[10px] border-b border-sage-100">
                    <th className="py-3.5 px-6">Booking</th>
                    <th className="py-3.5 px-6">Machinery</th>
                    <th className="py-3.5 px-6">Renter ID</th>
                    <th className="py-3.5 px-6">Schedule</th>
                    <th className="py-3.5 px-6">Total Value</th>
                    <th className="py-3.5 px-6">Status</th>
                    <th className="py-3.5 px-6 text-right">Owner Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-sage-100">
                  {fleetBookings.map((b) => (
                    <tr key={b.id} className="hover:bg-sage-50/40 transition">
                      <td className="py-4 px-6 font-bold text-forest-900">#{b.id}</td>
                      <td className="py-4 px-6 font-medium text-forest-900">
                        {b.equipmentName || `Equipment #${b.equipmentId}`}
                      </td>
                      <td className="py-4 px-6 text-charcoal-700">Renter #{b.renterId}</td>
                      <td className="py-4 px-6 text-charcoal-700">
                        {b.startDate} to {b.endDate}
                      </td>
                      <td className="py-4 px-6 font-bold text-forest-900">
                        ₹{b.totalAmount?.toLocaleString() || '0'}
                      </td>
                      <td className="py-4 px-6">
                        <span
                          className={`px-2.5 py-1 rounded-full text-[10px] font-extrabold uppercase tracking-wider ${
                            b.status === 'PENDING_PAYMENT'
                              ? 'bg-amber-100 text-amber-800 border border-amber-300'
                              : b.status === 'PENDING'
                              ? 'bg-blue-100 text-blue-800 border border-blue-300'
                              : b.status === 'APPROVED'
                              ? 'bg-emerald-100 text-emerald-800 border border-emerald-300'
                              : b.status === 'ACTIVE'
                              ? 'bg-lime-100 text-forest-900 border border-lime-300'
                              : b.status === 'COMPLETED'
                              ? 'bg-sage-200 text-forest-900 border border-sage-300'
                              : 'bg-red-100 text-red-800 border border-red-300'
                          }`}
                        >
                          {b.status === 'PENDING_PAYMENT'
                            ? 'Awaiting payment'
                            : b.status === 'PENDING'
                            ? 'Awaiting your approval'
                            : b.status === 'APPROVED'
                            ? 'Approved'
                            : b.status === 'ACTIVE'
                            ? 'Active'
                            : b.status === 'COMPLETED'
                            ? 'Completed'
                            : b.status}
                        </span>
                      </td>
                      <td className="py-4 px-6 text-right space-x-2">
                        {b.status === 'PENDING_PAYMENT' && (
                          <span className="text-[11px] text-charcoal-700/60 italic">
                            Unpaid - awaiting payment
                          </span>
                        )}
                        {b.status === 'PENDING' && (
                          <>
                            <button
                              onClick={() => handleUpdateBookingStatus(b.id, 'APPROVED')}
                              disabled={statusActionLoading === b.id}
                              className="px-2.5 py-1 rounded-lg bg-emerald-700 hover:bg-emerald-800 text-white font-bold text-[11px] transition shadow-sm"
                            >
                              Approve
                            </button>
                            <button
                              onClick={() => handleUpdateBookingStatus(b.id, 'REJECTED')}
                              disabled={statusActionLoading === b.id}
                              className="px-2.5 py-1 rounded-lg bg-red-100 hover:bg-red-200 text-red-700 font-bold text-[11px] transition"
                            >
                              Reject
                            </button>
                          </>
                        )}
                        {b.status === 'APPROVED' && (
                          <button
                            onClick={() => handleUpdateBookingStatus(b.id, 'ACTIVE')}
                            disabled={statusActionLoading === b.id}
                            className="px-2.5 py-1 rounded-lg bg-lime-accent hover:bg-lime-hover text-forest-900 font-bold text-[11px] transition"
                          >
                            Mark Active
                          </button>
                        )}
                        {b.status === 'ACTIVE' && (
                          <button
                            onClick={() => handleUpdateBookingStatus(b.id, 'COMPLETED')}
                            disabled={statusActionLoading === b.id}
                            className="px-2.5 py-1 rounded-lg bg-forest-900 hover:bg-forest-800 text-ivory font-bold text-[11px] transition"
                          >
                            Mark Completed
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

      </div>

      {/* Add Equipment Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-charcoal-900/70 backdrop-blur-sm">
          <div className="bg-white rounded-3xl max-w-xl w-full p-8 border border-sage-200 shadow-2xl space-y-6 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between pb-4 border-b border-sage-100">
              <div>
                <h3 className="font-display text-xl font-bold text-forest-900">
                  Register New Machinery
                </h3>
                <p className="text-xs text-charcoal-700/70">
                  Add specifications, location, and photos to list your equipment on the marketplace.
                </p>
              </div>
              <button
                onClick={() => setModalOpen(false)}
                className="p-1 rounded-lg text-charcoal-700/60 hover:bg-sage-100"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {formError && (
              <div className="p-3 bg-red-50 text-red-700 text-xs rounded-xl font-medium border border-red-200">
                {formError}
              </div>
            )}

            <form onSubmit={handleCreateEquipment} className="space-y-4">
              <div>
                <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                  Equipment Name & Model *
                </label>
                <input
                  type="text"
                  value={formName}
                  onChange={(e) => setFormName(e.target.value)}
                  placeholder="e.g. Mounted Disc Plough"
                  required
                  className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                    Category *
                  </label>
                  <select
                    value={formCategory}
                    onChange={(e) => setFormCategory(e.target.value)}
                    className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                  >
                    {Object.keys(CATEGORY_METADATA).map((cat) => (
                      <option key={cat} value={cat}>
                        {CATEGORY_METADATA[cat].label}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                    Daily Rate (₹) *
                  </label>
                  <input
                    type="number"
                    value={formDailyRate}
                    onChange={(e) => setFormDailyRate(e.target.value)}
                    placeholder="e.g. 1200"
                    required
                    min="1"
                    className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                  />
                </div>
              </div>

              {/* Exact Location Fields required by Backend EquipmentCreateRequest */}
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div>
                  <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                    Village / Town *
                  </label>
                  <input
                    type="text"
                    value={formVillage}
                    onChange={(e) => setFormVillage(e.target.value)}
                    placeholder="e.g. Haveli"
                    required
                    className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                  />
                </div>

                <div>
                  <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                    District *
                  </label>
                  <input
                    type="text"
                    value={formDistrict}
                    onChange={(e) => setFormDistrict(e.target.value)}
                    placeholder="e.g. Pune"
                    required
                    className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                  />
                </div>

                <div>
                  <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                    State *
                  </label>
                  <input
                    type="text"
                    value={formState}
                    onChange={(e) => setFormState(e.target.value)}
                    placeholder="e.g. Maharashtra"
                    required
                    className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                    Postal Code (Optional)
                  </label>
                  <input
                    type="text"
                    value={formPostalCode}
                    onChange={(e) => setFormPostalCode(e.target.value)}
                    placeholder="e.g. 411001"
                    maxLength={10}
                    className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                  />
                </div>

                <div>
                  <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                    Security Deposit (₹)
                  </label>
                  <input
                    type="number"
                    value={formSecurityDeposit}
                    onChange={(e) => setFormSecurityDeposit(e.target.value)}
                    placeholder="e.g. 0"
                    min="0"
                    className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                  Machinery Details & Specifications *
                </label>
                <textarea
                  value={formDescription}
                  onChange={(e) => setFormDescription(e.target.value)}
                  rows={3}
                  required
                  placeholder="Horsepower, clutch specs, soil types, implements included, diesel usage..."
                  className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                />
              </div>

              {/* GPS Coordinates & Interactive Map LocationPicker */}
              <div className="pt-2 border-t border-sage-100">
                <LocationPicker
                  latitude={formLatitude}
                  longitude={formLongitude}
                  pickupAddress={formPickupAddress}
                  onChange={({ latitude, longitude, pickupAddress }) => {
                    setFormLatitude(latitude);
                    setFormLongitude(longitude);
                    setFormPickupAddress(pickupAddress);
                  }}
                />
              </div>

              {/* Multiple Machinery Photographs */}
              <div>
                <div className="flex items-center justify-between mb-1">
                  <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700">
                    Machinery Photographs (Up to 5 images)
                  </label>
                  <span className="text-[10px] text-charcoal-700/60 font-semibold">
                    {formImageFiles.length} / 5 selected
                  </span>
                </div>

                <div className="border-2 border-dashed border-sage-200 rounded-xl p-4 text-center bg-sage-50/50 hover:bg-sage-50 transition cursor-pointer relative">
                  <input
                    type="file"
                    accept="image/*"
                    multiple
                    disabled={formImageFiles.length >= 5}
                    onChange={(e) => {
                      const files = Array.from(e.target.files || []);
                      const combined = [...formImageFiles, ...files].slice(0, 5);
                      setFormImageFiles(combined);
                    }}
                    className="absolute inset-0 opacity-0 cursor-pointer w-full h-full disabled:cursor-not-allowed"
                  />
                  <Upload className="w-6 h-6 text-emerald-700 mx-auto mb-1" />
                  <span className="text-xs text-charcoal-700 font-semibold block">
                    Click to select machinery photos
                  </span>
                  <span className="text-[10px] text-charcoal-700/60">
                    JPG, PNG up to 10MB each. The first image serves as the listing thumbnail.
                  </span>
                </div>

                {/* Selected Image Badges */}
                {formImageFiles.length > 0 && (
                  <div className="flex flex-wrap gap-2 mt-2">
                    {formImageFiles.map((file, idx) => (
                      <div
                        key={idx}
                        className="flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-sage-100 text-forest-900 text-[11px] font-medium"
                      >
                        <span className="text-emerald-700 font-bold">#{idx + 1}</span>
                        <span className="truncate max-w-[120px]">{file.name}</span>
                        <button
                          type="button"
                          onClick={() => setFormImageFiles(formImageFiles.filter((_, i) => i !== idx))}
                          className="text-red-500 hover:text-red-700 ml-1"
                        >
                          &times;
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              <div className="pt-4 flex items-center justify-end gap-3">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-charcoal-700 hover:bg-sage-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={formSubmitting}
                  className="px-5 py-2.5 rounded-xl bg-forest-900 hover:bg-forest-800 text-ivory text-xs font-bold transition disabled:opacity-50"
                >
                  {formSubmitting ? 'Registering...' : 'Register Equipment'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default OwnerDashboard;
