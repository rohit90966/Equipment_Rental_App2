import React, { useEffect, useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import api from '../api/axios';
import { useAuth } from '../context/AuthContext';
import { CATEGORY_METADATA, getEquipmentImageUrl } from '../utils/equipmentImages';
import { 
  Calendar, 
  MapPin, 
  ShieldCheck, 
  User, 
  Star, 
  AlertCircle, 
  CheckCircle2, 
  Clock, 
  Sparkles,
  ArrowLeft,
  CreditCard,
  ExternalLink,
  Navigation,
  Compass
} from 'lucide-react';
import { initiateRazorpayCheckout } from '../services/razorpayService';
import { MapContainer, TileLayer, Marker, Popup } from 'react-leaflet';
import L from 'leaflet';

// Fix Leaflet's missing marker icon
delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon-2x.png',
  iconUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon.png',
  shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-shadow.png',
});

const equipmentPinIcon = L.icon({
  iconUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon.png',
  iconRetinaUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon-2x.png',
  shadowUrl: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-shadow.png',
  iconSize: [25, 41],
  iconAnchor: [12, 41],
  popupAnchor: [1, -34],
  shadowSize: [41, 41]
});

const EquipmentDetailPage = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user, isAuthenticated } = useAuth();

  const [equipment, setEquipment] = useState(null);
  const [reviews, setReviews] = useState([]);
  const [activeImageIndex, setActiveImageIndex] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  // Booking Form & Payment Flow State
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [bookingLoading, setBookingLoading] = useState(false);
  const [bookingError, setBookingError] = useState(null);
  const [createdBooking, setCreatedBooking] = useState(null);
  const [paymentState, setPaymentState] = useState('IDLE'); // 'IDLE' | 'AWAITING_PAYMENT' | 'PROCESSING_PAYMENT' | 'PAYMENT_SUCCESS' | 'PAYMENT_FAILED'
  const [paymentDetails, setPaymentDetails] = useState(null);
  const [paymentError, setPaymentError] = useState(null);

  // Review Submission State (if user has a completed booking for this equipment)
  const [eligibleBookings, setEligibleBookings] = useState([]);
  const [selectedBookingId, setSelectedBookingId] = useState('');
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [reviewLoading, setReviewLoading] = useState(false);
  const [reviewSuccess, setReviewSuccess] = useState(false);
  const [reviewError, setReviewError] = useState(null);

  const formatLocation = (eq) => {
    if (!eq) return 'Regional Depot';
    const parts = [eq.village, eq.district, eq.state].filter(Boolean);
    return parts.length > 0 ? parts.join(', ') : 'Regional Depot';
  };

  useEffect(() => {
    fetchEquipmentAndReviews();
  }, [id, isAuthenticated]);

  const fetchEquipmentAndReviews = async () => {
    setLoading(true);
    try {
      const eqRes = await api.get(`/equipment/${id}`);
      setEquipment(eqRes.data);

      let loadedReviews = [];
      // Fetch reviews via GET /api/reviews/equipment/{equipmentId}
      try {
        const revRes = await api.get(`/reviews/equipment/${id}`);
        loadedReviews = revRes.data || [];
        setReviews(loadedReviews);
      } catch (e) {
        console.warn('Reviews not yet available for this item');
      }

      if (isAuthenticated) {
        try {
          const bkgRes = await api.get('/bookings/my-bookings');
          const completedForMachine = (bkgRes.data || []).filter(
            (b) =>
              b.equipmentId === Number(id) &&
              b.status === 'COMPLETED' &&
              !loadedReviews.some((r) => r.bookingId === b.id)
          );
          setEligibleBookings(completedForMachine);
          setSelectedBookingId(completedForMachine.length > 0 ? String(completedForMachine[0].id) : '');
        } catch {
          setEligibleBookings([]);
        }
      } else {
        setEligibleBookings([]);
        setSelectedBookingId('');
      }
    } catch (err) {
      console.error('Failed to load equipment detail:', err);
      setError('Equipment not found or temporarily unavailable.');
    } finally {
      setLoading(false);
    }
  };

  // Calculate rental day duration & pricing
  const calculateDays = () => {
    if (!startDate || !endDate) return 0;
    const s = new Date(startDate);
    const e = new Date(endDate);
    const diffTime = e - s;
    const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24)) + 1;
    return diffDays > 0 ? diffDays : 0;
  };

  const days = calculateDays();
  const dailyRate = equipment?.dailyRate || 0;
  const estimatedTotal = days * dailyRate;

  // Submit Booking to Backend: POST /api/bookings
  const handleBookingSubmit = async (e) => {
    e.preventDefault();
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }
    if (days <= 0) {
      setBookingError('End date must be on or after start date.');
      return;
    }

    setBookingLoading(true);
    setBookingError(null);

    try {
      const payload = {
        equipmentId: Number(id),
        startDate: startDate,
        endDate: endDate,
      };

      // 1. Create booking in pending-payment state (status: PENDING_PAYMENT)
      const res = await api.post('/bookings', payload);
      const bkg = res.data;
      setCreatedBooking(bkg);
      setPaymentState('AWAITING_PAYMENT');

      // 2. Open Razorpay Checkout automatically
      triggerCheckout(bkg);

    } catch (err) {
      console.error('Booking failed:', err);
      setBookingError(
        err.response?.data?.message || 'Could not place booking request. Please verify dates.'
      );
    } finally {
      setBookingLoading(false);
    }
  };

  const triggerCheckout = (bkg) => {
    setPaymentError(null);

    const precreatedOrder = bkg.orderId ? {
      order_id: bkg.orderId,
      amount: bkg.checkoutAmount,
      currency: bkg.checkoutCurrency,
      keyId: bkg.razorpayKeyId,
    } : null;

    initiateRazorpayCheckout({
      bookingId: bkg.id,
      equipmentName: equipment.name,
      user: {
        fullName: user?.fullName,
        email: user?.email,
        phone: user?.phone,
      },
      precreatedOrder,
      onProcessing: () => {
        setPaymentState('PROCESSING_PAYMENT');
      },
      onSuccess: ({ paymentId, orderId }) => {
        setPaymentState('PAYMENT_SUCCESS');
        setPaymentDetails({ paymentId, orderId });
      },
      onError: (errMsg) => {
        setPaymentState('PAYMENT_FAILED');
        setPaymentError(errMsg);
      },
      onDismiss: () => {
        setPaymentState((prev) => (prev === 'PAYMENT_SUCCESS' ? prev : 'AWAITING_PAYMENT'));
      },
    });
  };

  const handleCancelPendingBooking = async () => {
    if (!createdBooking) return;
    if (!window.confirm('Cancel this unpaid reservation?')) return;
    try {
      await api.put(`/bookings/${createdBooking.id}/cancel`);
      setCreatedBooking(null);
      setPaymentState('IDLE');
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to cancel booking.');
    }
  };

  // Submit Review to Backend: POST /api/reviews
  const handleReviewSubmit = async (e) => {
    e.preventDefault();
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }
    if (!selectedBookingId) {
      setReviewError('You need a completed booking for this equipment to submit a review.');
      return;
    }
    setReviewLoading(true);
    setReviewError(null);
    try {
      await api.post('/reviews', {
        bookingId: Number(selectedBookingId),
        rating: Number(rating),
        comment: comment.trim(),
      });
      setReviewSuccess(true);
      setComment('');
      await fetchEquipmentAndReviews();
    } catch (err) {
      setReviewError(err.response?.data?.message || 'Failed to submit review.');
    } finally {
      setReviewLoading(false);
    }
  };

  if (loading) {
    return (
      <div className="min-h-screen bg-ivory flex items-center justify-center p-8">
        <div className="animate-spin rounded-full h-10 w-10 border-4 border-emerald-700 border-t-transparent"></div>
      </div>
    );
  }

  if (error || !equipment) {
    return (
      <div className="min-h-screen bg-ivory py-20 px-4 text-center">
        <AlertCircle className="w-12 h-12 text-red-500 mx-auto mb-4" />
        <h2 className="text-xl font-bold text-forest-900">{error || 'Equipment not found'}</h2>
        <Link
          to="/equipment"
          className="mt-4 inline-block px-4 py-2 bg-forest-900 text-ivory rounded-xl text-xs font-bold"
        >
          Back to Marketplace
        </Link>
      </div>
    );
  }

  const categoryMeta = CATEGORY_METADATA[equipment.category] || CATEGORY_METADATA.TRACTOR;
  const isAvailable = equipment.status === 'AVAILABLE';

  return (
    <div className="min-h-screen bg-ivory text-charcoal-800 py-10">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        
        {/* Navigation Breadcrumb */}
        <div className="mb-6 flex items-center gap-2">
          <Link
            to="/equipment"
            className="inline-flex items-center gap-1.5 text-xs font-bold text-emerald-700 hover:text-forest-900 transition"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            <span>Back to Marketplace</span>
          </Link>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-10">
          
          {/* Main Details (Left 7 cols) */}
          <div className="lg:col-span-7 space-y-8">
            {/* Multi-Image Showcase Gallery */}
            {(() => {
              const galleryImages = (equipment.imageUrls && equipment.imageUrls.length > 0)
                ? equipment.imageUrls
                : [equipment.imageUrl].filter(Boolean);
              const activeImage = galleryImages[activeImageIndex] || equipment.imageUrl;

              return (
                <div className="space-y-3">
                  <div className="rounded-3xl overflow-hidden border-2 border-sage-200 shadow-premium relative bg-forest-900 h-[420px]">
                    <img
                      src={getEquipmentImageUrl(activeImage, equipment.category)}
                      alt={equipment.name}
                      onError={(e) => {
                        e.target.onerror = null;
                        e.target.src = categoryMeta.image;
                      }}
                      className="w-full h-full object-cover transition-all duration-300"
                    />
                    <div className="absolute top-4 left-4 flex gap-2">
                      <span
                        className={`px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wider backdrop-blur-md ${
                          isAvailable
                            ? 'bg-forest-900/90 text-lime-accent'
                            : 'bg-amber-900/90 text-amber-200'
                        }`}
                      >
                        {equipment.status}
                      </span>
                      <span className="px-3 py-1 rounded-full bg-charcoal-900/80 backdrop-blur-md text-xs font-bold text-ivory">
                        {equipment.category}
                      </span>
                    </div>

                    {/* Image Counter Badge */}
                    {galleryImages.length > 1 && (
                      <div className="absolute bottom-4 right-4 px-3 py-1 rounded-full bg-charcoal-900/80 backdrop-blur-md text-xs font-bold text-ivory">
                        {activeImageIndex + 1} / {galleryImages.length}
                      </div>
                    )}
                  </div>

                  {/* Thumbnail Row */}
                  {galleryImages.length > 1 && (
                    <div className="flex gap-2 overflow-x-auto pb-1">
                      {galleryImages.map((imgUrl, idx) => (
                        <button
                          key={idx}
                          type="button"
                          onClick={() => setActiveImageIndex(idx)}
                          className={`h-16 w-20 rounded-xl overflow-hidden border-2 shrink-0 transition-all ${
                            idx === activeImageIndex
                              ? 'border-emerald-700 ring-2 ring-emerald-700/30'
                              : 'border-sage-200 hover:border-sage-400 opacity-70 hover:opacity-100'
                          }`}
                        >
                          <img
                            src={getEquipmentImageUrl(imgUrl, equipment.category)}
                            alt={`Thumbnail ${idx + 1}`}
                            onError={(e) => {
                              e.target.onerror = null;
                              e.target.src = categoryMeta.image;
                            }}
                            className="w-full h-full object-cover"
                          />
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              );
            })()}

            {/* Equipment Name & Core Attributes */}
            <div className="bg-white rounded-3xl p-8 border border-sage-200 shadow-subtle space-y-6">
              <div>
                <h1 className="font-display text-3xl font-extrabold text-forest-900">
                  {equipment.name}
                </h1>
                <div className="flex items-center gap-3 text-xs text-charcoal-700/80 mt-2">
                  <span className="flex items-center gap-1">
                    <MapPin className="w-3.5 h-3.5 text-emerald-700" />
                    {[equipment.village, equipment.district, equipment.state].filter(Boolean).join(', ') || 'Regional Depot'}
                    {equipment.postalCode ? ` - ${equipment.postalCode}` : ''}
                  </span>
                  <span>•</span>
                  <span className="flex items-center gap-1">
                    <User className="w-3.5 h-3.5 text-emerald-700" />
                    Owner ID #{equipment.ownerId} {equipment.ownerName ? `(${equipment.ownerName})` : ''}
                  </span>
                </div>
              </div>

              <div>
                <h3 className="text-xs font-bold uppercase tracking-wider text-charcoal-700 mb-2">
                  Machinery Description
                </h3>
                <p className="text-sm text-charcoal-700/85 leading-relaxed">
                  {equipment.description || categoryMeta.description}
                </p>
              </div>

              {/* Verified Agritech Spec Checklist */}
              <div className="pt-6 border-t border-sage-100">
                <h3 className="text-xs font-bold uppercase tracking-wider text-charcoal-700 mb-4">
                  Field Readiness Standards
                </h3>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs text-charcoal-700">
                  <div className="flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-emerald-700 shrink-0" />
                    <span>Hydraulic & PTO system pressure checked</span>
                  </div>
                  <div className="flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-emerald-700 shrink-0" />
                    <span>Lubrication & oil reservoirs fully serviced</span>
                  </div>
                  <div className="flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-emerald-700 shrink-0" />
                    <span>Pre-dispatch tire & track inspection passed</span>
                  </div>
                  <div className="flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-emerald-700 shrink-0" />
                    <span>Owner verified on Spring Boot contract register</span>
                  </div>
                </div>
              </div>
            </div>

            {/* Equipment Pickup Location & Interactive Leaflet Map */}
            {equipment.latitude && equipment.longitude && (
              <div className="bg-white rounded-3xl p-8 border border-sage-200 shadow-subtle space-y-4">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                  <div>
                    <h3 className="font-display text-xl font-bold text-forest-900 flex items-center gap-2">
                      <MapPin className="w-5 h-5 text-emerald-700" />
                      Equipment Pickup Location
                    </h3>
                    <p className="text-xs text-charcoal-700/80 mt-1">
                      {equipment.pickupAddress || `${equipment.village || ''}, ${equipment.district || ''}, ${equipment.state || ''}`}
                    </p>
                  </div>

                  {/* External Directions Buttons (No Google Maps API keys required) */}
                  <div className="flex items-center gap-2">
                    <a
                      href={`https://www.google.com/maps/dir/?api=1&destination=${equipment.latitude},${equipment.longitude}`}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-forest-900 text-ivory text-xs font-bold hover:bg-forest-800 transition shadow-sm"
                    >
                      <Navigation className="w-3.5 h-3.5" />
                      <span>Directions</span>
                      <ExternalLink className="w-3 h-3 opacity-70" />
                    </a>
                    <a
                      href={`https://www.openstreetmap.org/directions?engine=fossgis_osrm_car&route=;${equipment.latitude}%2C${equipment.longitude}`}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-sage-100 text-forest-900 text-xs font-bold hover:bg-sage-200 transition"
                    >
                      <Compass className="w-3.5 h-3.5 text-emerald-700" />
                      <span>OSM Route</span>
                    </a>
                  </div>
                </div>

                {/* Leaflet Map */}
                <div className="rounded-2xl overflow-hidden border border-sage-200 h-64 w-full relative z-0">
                  <MapContainer
                    center={[equipment.latitude, equipment.longitude]}
                    zoom={13}
                    scrollWheelZoom={false}
                    style={{ height: '100%', width: '100%' }}
                  >
                    <TileLayer
                      attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
                      url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
                    />
                    <Marker
                      position={[equipment.latitude, equipment.longitude]}
                      icon={equipmentPinIcon}
                    >
                      <Popup>
                        <div className="text-xs space-y-1">
                          <p className="font-bold text-forest-900">{equipment.name}</p>
                          <p className="text-charcoal-700 text-[11px]">{equipment.pickupAddress || formatLocation(equipment)}</p>
                          <p className="text-emerald-700 font-bold">₹{dailyRate.toLocaleString()} / day</p>
                        </div>
                      </Popup>
                    </Marker>
                  </MapContainer>
                </div>
              </div>
            )}

            {/* Customer Reviews & Feedback Section */}
            <div className="bg-white rounded-3xl p-8 border border-sage-200 shadow-subtle space-y-6">
              <div className="flex items-center justify-between">
                <div>
                  <h3 className="font-display text-xl font-bold text-forest-900">
                    Farmer Peer Reviews
                  </h3>
                  <p className="text-xs text-charcoal-700/70">
                    Direct feedback from agricultural operators who rented this equipment.
                  </p>
                </div>
                <div className="flex items-center gap-1 px-3 py-1 bg-sage-50 rounded-xl border border-sage-200 text-xs font-bold text-forest-900">
                  <Star className="w-4 h-4 text-amber-500 fill-amber-500" />
                  <span>{reviews.length > 0 ? (reviews.reduce((acc, r) => acc + r.rating, 0) / reviews.length).toFixed(1) : '5.0'}</span>
                  <span className="text-charcoal-700/60 font-normal">({reviews.length})</span>
                </div>
              </div>

              {/* Review List */}
              {reviews.length === 0 ? (
                <div className="py-6 text-center text-xs text-charcoal-700/60 bg-sage-50 rounded-2xl">
                  No written reviews submitted yet for this machine.
                </div>
              ) : (
                <div className="space-y-4">
                  {reviews.map((rev) => (
                    <div key={rev.id} className="p-4 rounded-2xl bg-sage-50/70 border border-sage-200/80">
                      <div className="flex items-center justify-between mb-2">
                        <div className="flex items-center gap-2">
                          <div className="w-6 h-6 rounded-full bg-emerald-700 text-ivory text-[10px] font-bold flex items-center justify-center">
                            F
                          </div>
                          <span className="text-xs font-bold text-forest-900">Renter #{rev.reviewerId}</span>
                        </div>
                        <div className="flex items-center gap-0.5">
                          {[1, 2, 3, 4, 5].map((star) => (
                            <Star
                              key={star}
                              className={`w-3 h-3 ${
                                star <= rev.rating ? 'text-amber-500 fill-amber-500' : 'text-sage-300'
                              }`}
                            />
                          ))}
                        </div>
                      </div>
                      <p className="text-xs text-charcoal-700 leading-relaxed">{rev.comment}</p>
                    </div>
                  ))}
                </div>
              )}

              {/* Write Review Form */}
              {isAuthenticated && (
                <div className="pt-6 border-t border-sage-100 space-y-4">
                  <h4 className="text-xs font-bold uppercase tracking-wider text-forest-900">
                    Leave a Review
                  </h4>
                  {reviewSuccess && (
                    <div className="p-3 bg-emerald-50 text-emerald-800 text-xs rounded-xl font-medium">
                      Review submitted successfully!
                    </div>
                  )}
                  {eligibleBookings.length === 0 ? (
                    <div className="p-3 bg-sage-50 text-charcoal-700/75 text-xs rounded-xl border border-sage-200">
                      Complete a rental booking for this machine to leave a verified review.
                    </div>
                  ) : (
                    <form onSubmit={handleReviewSubmit} className="space-y-4">
                      {reviewError && (
                        <div className="p-3 bg-red-50 text-red-800 text-xs rounded-xl font-medium">
                          {reviewError}
                        </div>
                      )}
                      {eligibleBookings.length > 1 && (
                        <div>
                          <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                            Completed Booking
                          </label>
                          <select
                            value={selectedBookingId}
                            onChange={(e) => setSelectedBookingId(e.target.value)}
                            className="w-full bg-sage-50 rounded-xl p-2 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                          >
                            {eligibleBookings.map((b) => (
                              <option key={b.id} value={b.id}>
                                Booking #{b.id} ({b.startDate} to {b.endDate})
                              </option>
                            ))}
                          </select>
                        </div>
                      )}
                      <div className="flex items-center gap-3">
                        <label className="text-xs text-charcoal-700 font-semibold">Rating:</label>
                        <div className="flex gap-1">
                          {[1, 2, 3, 4, 5].map((num) => (
                            <button
                              type="button"
                              key={num}
                              onClick={() => setRating(num)}
                              className={`p-1 rounded ${rating >= num ? 'text-amber-500' : 'text-sage-300'}`}
                            >
                              <Star className="w-5 h-5 fill-current" />
                            </button>
                          ))}
                        </div>
                      </div>
                      <div>
                        <textarea
                          value={comment}
                          onChange={(e) => setComment(e.target.value)}
                          placeholder="Share your experience regarding performance, fuel efficiency, or condition..."
                          rows={3}
                          required
                          className="w-full bg-sage-50 rounded-xl p-3 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                        />
                      </div>
                      <button
                        type="submit"
                        disabled={reviewLoading}
                        className="px-4 py-2 bg-forest-900 text-ivory text-xs font-bold rounded-xl hover:bg-forest-800 transition disabled:opacity-50"
                      >
                        {reviewLoading ? 'Submitting...' : 'Post Review'}
                      </button>
                    </form>
                  )}
                </div>
              )}
            </div>
          </div>

          {/* Booking Request Panel (Right 5 cols) */}
          <div className="lg:col-span-5">
            <div className="sticky top-28 bg-white rounded-3xl p-8 border border-sage-200 shadow-premium space-y-6">
              <div className="flex items-baseline justify-between border-b border-sage-100 pb-5">
                <div>
                  <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block">
                    Daily Rental Rate
                  </span>
                  <div className="flex items-baseline gap-1">
                    <span className="font-display text-3xl font-black text-forest-900">
                      ₹{dailyRate.toLocaleString()}
                    </span>
                    <span className="text-xs text-charcoal-700/70">/ calendar day</span>
                  </div>
                </div>
                <div className="text-right">
                  <span className="inline-block px-2.5 py-1 rounded-full bg-lime-soft text-forest-900 font-bold text-[11px]">
                    Instant Quote
                  </span>
                </div>
              </div>

              {createdBooking ? (
                <div className="p-6 bg-white rounded-2xl border border-sage-200 shadow-sm text-center space-y-4">
                  {/* Status Indicator */}
                  {paymentState === 'PROCESSING_PAYMENT' && (
                    <div className="space-y-3">
                      <div className="animate-spin rounded-full h-10 w-10 border-4 border-emerald-700 border-t-transparent mx-auto"></div>
                      <span className="inline-block px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wider bg-blue-100 text-blue-800">
                        Processing payment
                      </span>
                      <h4 className="font-display text-base font-bold text-forest-900">
                        Verifying Payment Signature...
                      </h4>
                      <p className="text-xs text-charcoal-700/80 leading-relaxed">
                        Communicating with the server to verify your transaction. Please do not refresh or navigate away.
                      </p>
                    </div>
                  )}

                  {paymentState === 'PAYMENT_SUCCESS' && (
                    <div className="space-y-3">
                      <CheckCircle2 className="w-10 h-10 text-emerald-700 mx-auto" />
                      <div className="flex flex-wrap items-center justify-center gap-2">
                        <span className="px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wider bg-emerald-100 text-emerald-800">
                          Payment successful
                        </span>
                        <span className="px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wider bg-blue-100 text-blue-800">
                          Awaiting owner approval
                        </span>
                      </div>
                      <h4 className="font-display text-base font-bold text-forest-900">
                        Reservation Awaiting Owner Approval
                      </h4>
                      <p className="text-xs text-charcoal-700/80 leading-relaxed">
                        Payment for Booking #{createdBooking.id} (Ref: {paymentDetails?.paymentId}) has been verified. 
                        The equipment owner will review and confirm your booking. Check your email or Farmer Dashboard for updates.
                      </p>
                      <Link
                        to="/dashboard/farmer"
                        className="inline-block mt-3 px-5 py-2.5 rounded-xl bg-forest-900 text-ivory text-xs font-bold hover:bg-forest-800 transition"
                      >
                        Go to My Bookings
                      </Link>
                    </div>
                  )}

                  {paymentState === 'PAYMENT_FAILED' && (
                    <div className="space-y-3">
                      <AlertCircle className="w-10 h-10 text-red-600 mx-auto" />
                      <span className="inline-block px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wider bg-red-100 text-red-800">
                        Payment failed
                      </span>
                      <h4 className="font-display text-base font-bold text-forest-900">
                        Payment Could Not Be Verified
                      </h4>
                      <p className="text-xs text-red-700 leading-relaxed">
                        {paymentError || 'Payment was declined or verification timed out.'}
                      </p>
                      <div className="pt-2 space-y-2">
                        <button
                          onClick={() => triggerCheckout(createdBooking)}
                          className="w-full py-3 px-4 rounded-xl bg-lime-accent hover:bg-lime-hover text-forest-900 font-extrabold text-xs uppercase tracking-wider transition shadow-glow-lime flex items-center justify-center gap-2"
                        >
                          <CreditCard className="w-4 h-4 text-forest-900" />
                          <span>Retry Payment for Booking #{createdBooking.id}</span>
                        </button>
                        <button
                          onClick={handleCancelPendingBooking}
                          className="w-full py-2 px-3 rounded-xl bg-sage-100 hover:bg-red-50 text-charcoal-700 hover:text-red-700 text-xs font-bold transition"
                        >
                          Cancel Booking Request
                        </button>
                      </div>
                    </div>
                  )}

                  {(paymentState === 'AWAITING_PAYMENT' || paymentState === 'IDLE') && (
                    <div className="space-y-3">
                      <Clock className="w-10 h-10 text-amber-500 mx-auto" />
                      <span className="inline-block px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wider bg-amber-100 text-amber-800">
                        Awaiting payment
                      </span>
                      <h4 className="font-display text-base font-bold text-forest-900">
                        Booking #{createdBooking.id} Reserved
                      </h4>
                      <p className="text-xs text-charcoal-700/80 leading-relaxed">
                        Your rental dates ({createdBooking.startDate} to {createdBooking.endDate}) are held in pending state. 
                        Complete payment via Razorpay Test Mode to submit your request to the owner.
                      </p>
                      <div className="pt-2 space-y-2">
                        <button
                          onClick={() => triggerCheckout(createdBooking)}
                          className="w-full py-3 px-4 rounded-xl bg-lime-accent hover:bg-lime-hover text-forest-900 font-extrabold text-xs uppercase tracking-wider transition shadow-glow-lime flex items-center justify-center gap-2"
                        >
                          <CreditCard className="w-4 h-4 text-forest-900" />
                          <span>Pay ₹{createdBooking.totalAmount?.toLocaleString() || estimatedTotal.toLocaleString()} with Razorpay</span>
                        </button>
                        <button
                          onClick={handleCancelPendingBooking}
                          className="w-full py-2 px-3 rounded-xl bg-sage-100 hover:bg-red-50 text-charcoal-700 hover:text-red-700 text-xs font-bold transition"
                        >
                          Cancel Reservation
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              ) : (
                <form onSubmit={handleBookingSubmit} className="space-y-4">
                  {bookingError && (
                    <div className="p-3 bg-red-50 text-red-700 text-xs rounded-xl font-medium border border-red-200">
                      {bookingError}
                    </div>
                  )}

                  <div className="grid grid-cols-2 gap-3">
                    <div>
                      <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                        Start Date
                      </label>
                      <input
                        type="date"
                        value={startDate}
                        onChange={(e) => setStartDate(e.target.value)}
                        min={new Date().toISOString().split('T')[0]}
                        required
                        className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                      />
                    </div>
                    <div>
                      <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                        End Date
                      </label>
                      <input
                        type="date"
                        value={endDate}
                        onChange={(e) => setEndDate(e.target.value)}
                        min={startDate || new Date().toISOString().split('T')[0]}
                        required
                        className="w-full bg-sage-50 rounded-xl p-2.5 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                      />
                    </div>
                  </div>

                  {/* Pricing Breakdown */}
                  {days > 0 && (
                    <div className="p-4 bg-sage-50 rounded-2xl border border-sage-200 space-y-2 text-xs">
                      <div className="flex justify-between text-charcoal-700">
                        <span>Duration</span>
                        <span className="font-bold">{days} days</span>
                      </div>
                      <div className="flex justify-between text-charcoal-700">
                        <span>Rate / Day</span>
                        <span>₹{dailyRate.toLocaleString()}</span>
                      </div>
                      <div className="pt-2 border-t border-sage-200 flex justify-between font-bold text-forest-900 text-sm">
                        <span>Estimated Total</span>
                        <span className="text-emerald-700 font-black">₹{estimatedTotal.toLocaleString()}</span>
                      </div>
                    </div>
                  )}

                  <button
                    type="submit"
                    disabled={bookingLoading || !isAvailable}
                    className="w-full py-3.5 px-4 rounded-xl bg-lime-accent hover:bg-lime-hover text-forest-900 font-bold text-xs uppercase tracking-wider transition shadow-glow-lime flex items-center justify-center gap-2 disabled:opacity-50 disabled:cursor-not-allowed"
                  >
                    {bookingLoading ? (
                      'Creating Pending Booking...'
                    ) : !isAvailable ? (
                      'Machinery Unavailable'
                    ) : isAuthenticated ? (
                      'Confirm Rental Booking'
                    ) : (
                      'Sign In to Request Booking'
                    )}
                  </button>

                  <div className="pt-2 text-[11px] text-charcoal-700/60 text-center space-y-1">
                    <p>Secured by Spring Boot Contract Governance.</p>
                    <p>Equipment owner review follows verified Razorpay advance payment.</p>
                  </div>
                </form>
              )}
            </div>
          </div>

        </div>
      </div>
    </div>
  );
};

export default EquipmentDetailPage;
