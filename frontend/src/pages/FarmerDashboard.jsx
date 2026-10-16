import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/axios';
import { useAuth } from '../context/AuthContext';
import { initiateRazorpayCheckout } from '../services/razorpayService';
import { 
  Calendar, 
  Clock, 
  CheckCircle, 
  XCircle, 
  Tractor, 
  AlertCircle, 
  ArrowRight,
  TrendingUp,
  RefreshCw,
  CreditCard,
  ShieldCheck
} from 'lucide-react';

const FarmerDashboard = () => {
  const { user } = useAuth();
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [actionLoadingId, setActionLoadingId] = useState(null);
  const [paymentSuccessMsg, setPaymentSuccessMsg] = useState(null);
  const [paymentErrorMsg, setPaymentErrorMsg] = useState(null);

  useEffect(() => {
    fetchMyBookings();
  }, []);

  const fetchMyBookings = async () => {
    setLoading(true);
    setError(null);
    try {
      // Backend: GET /api/bookings/my-bookings
      const res = await api.get('/bookings/my-bookings');
      setBookings(res.data);
    } catch (err) {
      console.error('Failed to load my bookings:', err);
      setError('Could not retrieve your rental history.');
    } finally {
      setLoading(false);
    }
  };

  // Cancel booking: PUT /api/bookings/{id}/cancel
  const handleCancelBooking = async (bookingId) => {
    if (!window.confirm('Are you sure you want to cancel this booking request?')) return;
    setActionLoadingId(bookingId);
    try {
      await api.put(`/bookings/${bookingId}/cancel`);
      await fetchMyBookings();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to cancel booking.');
    } finally {
      setActionLoadingId(null);
    }
  };

  // Pay with Razorpay Standard Checkout
  const [processingPaymentId, setProcessingPaymentId] = useState(null);

  const handlePayNow = (booking) => {
    setPaymentSuccessMsg(null);
    setPaymentErrorMsg(null);
    setActionLoadingId(booking.id);

    initiateRazorpayCheckout({
      bookingId: booking.id,
      equipmentName: `Equipment #${booking.equipmentId}`,
      user: {
        fullName: user?.fullName,
        email: user?.email,
        phone: user?.phone,
      },
      onProcessing: () => {
        setProcessingPaymentId(booking.id);
      },
      onSuccess: ({ paymentId }) => {
        setActionLoadingId(null);
        setProcessingPaymentId(null);
        setPaymentSuccessMsg(`Payment successful! Reference: ${paymentId}. Your booking is now awaiting owner approval.`);
        fetchMyBookings();
      },
      onError: (errMsg) => {
        setActionLoadingId(null);
        setProcessingPaymentId(null);
        setPaymentErrorMsg(errMsg);
      },
      onDismiss: () => {
        setActionLoadingId(null);
        setProcessingPaymentId(null);
      },
    });
  };

  const awaitingPaymentCount = bookings.filter((b) => b.status === 'PENDING_PAYMENT').length;
  const pendingApprovalCount = bookings.filter((b) => b.status === 'PENDING').length;
  const confirmedCount = bookings.filter((b) => b.status === 'APPROVED' || b.status === 'ACTIVE').length;
  const completedCount = bookings.filter((b) => b.status === 'COMPLETED').length;

  return (
    <div className="min-h-screen bg-ivory text-charcoal-800 py-10">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 space-y-8">
        
        {/* Header Strip */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-6 border-b border-sage-200">
          <div>
            <div className="text-xs font-bold uppercase tracking-wider text-emerald-700">
              Grower Portal
            </div>
            <h1 className="font-display text-3xl font-extrabold text-forest-900">
              Welcome back, {user?.fullName || 'Farmer'}
            </h1>
            <p className="text-xs sm:text-sm text-charcoal-700/80">
              Track your agricultural machinery reservations, field schedules, and rental statuses.
            </p>
          </div>

          <div className="flex items-center gap-3">
            <button
              onClick={fetchMyBookings}
              className="px-3.5 py-2 bg-white rounded-xl border border-sage-200 text-xs font-bold text-forest-900 hover:bg-sage-50 transition flex items-center gap-1.5"
            >
              <RefreshCw className="w-3.5 h-3.5" />
              Refresh
            </button>
            <Link
              to="/equipment"
              className="px-4 py-2 bg-forest-900 text-ivory rounded-xl text-xs font-bold hover:bg-forest-800 transition flex items-center gap-1.5 shadow-sm"
            >
              <Tractor className="w-3.5 h-3.5 text-lime-accent" />
              Book New Equipment
            </Link>
          </div>
        </div>

        {/* Payment Notifications */}
        {paymentSuccessMsg && (
          <div className="p-4 bg-emerald-50 border border-emerald-200 rounded-2xl flex items-center justify-between text-xs text-emerald-800 font-semibold shadow-sm">
            <div className="flex items-center gap-2">
              <CheckCircle className="w-4 h-4 text-emerald-700 shrink-0" />
              <span>{paymentSuccessMsg}</span>
            </div>
            <button onClick={() => setPaymentSuccessMsg(null)} className="text-emerald-700 hover:underline">
              Dismiss
            </button>
          </div>
        )}

        {paymentErrorMsg && (
          <div className="p-4 bg-red-50 border border-red-200 rounded-2xl flex items-center justify-between text-xs text-red-700 font-semibold shadow-sm">
            <div className="flex items-center gap-2">
              <AlertCircle className="w-4 h-4 text-red-600 shrink-0" />
              <span>{paymentErrorMsg}</span>
            </div>
            <button onClick={() => setPaymentErrorMsg(null)} className="text-red-700 hover:underline">
              Dismiss
            </button>
          </div>
        )}

        {/* Quick Metrics */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
          <div className="p-6 bg-white rounded-2xl border border-sage-200 shadow-subtle">
            <div className="text-xs uppercase font-bold text-amber-700">Awaiting Payment</div>
            <div className="font-display text-3xl font-black text-amber-600 mt-2">{awaitingPaymentCount}</div>
            <div className="text-[11px] text-charcoal-700/70 mt-1">Held reservations pending checkout</div>
          </div>

          <div className="p-6 bg-white rounded-2xl border border-sage-200 shadow-subtle">
            <div className="text-xs uppercase font-bold text-blue-700">Pending Approvals</div>
            <div className="font-display text-3xl font-black text-blue-600 mt-2">{pendingApprovalCount}</div>
            <div className="text-[11px] text-charcoal-700/70 mt-1">Paid, awaiting owner review</div>
          </div>

          <div className="p-6 bg-white rounded-2xl border border-sage-200 shadow-subtle">
            <div className="text-xs uppercase font-bold text-emerald-700">Confirmed & Active</div>
            <div className="font-display text-3xl font-black text-emerald-700 mt-2">{confirmedCount}</div>
            <div className="text-[11px] text-charcoal-700/70 mt-1">Approved equipment ready for duty</div>
          </div>

          <div className="p-6 bg-white rounded-2xl border border-sage-200 shadow-subtle">
            <div className="text-xs uppercase font-bold text-charcoal-700/60">Completed Jobs</div>
            <div className="font-display text-3xl font-black text-forest-900 mt-2">{completedCount}</div>
            <div className="text-[11px] text-charcoal-700/70 mt-1">Historical leases completed</div>
          </div>
        </div>

        {/* Bookings History Table */}
        <div className="bg-white rounded-3xl border border-sage-200 shadow-subtle overflow-hidden">
          <div className="p-6 border-b border-sage-100 flex items-center justify-between">
            <h2 className="font-display text-lg font-bold text-forest-900">
              Rental Bookings & Schedules
            </h2>
            <span className="text-xs font-semibold text-charcoal-700/60">
              {bookings.length} Total Bookings
            </span>
          </div>

          {loading ? (
            <div className="p-12 text-center">
              <div className="animate-spin rounded-full h-8 w-8 border-4 border-emerald-700 border-t-transparent mx-auto"></div>
              <p className="text-xs text-charcoal-700/70 mt-3">Loading booking records...</p>
            </div>
          ) : error ? (
            <div className="p-8 text-center text-xs text-red-600 font-semibold">
              {error}
            </div>
          ) : bookings.length === 0 ? (
            <div className="p-16 text-center">
              <Tractor className="w-12 h-12 text-sage-300 mx-auto mb-3" />
              <h3 className="font-display text-base font-bold text-forest-900">
                You haven't booked any equipment yet
              </h3>
              <p className="text-xs text-charcoal-700/70 max-w-sm mx-auto mt-1 mb-5">
                Browse our marketplace to find tractors, harvesters, and tillers available in your area.
              </p>
              <Link
                to="/equipment"
                className="px-4 py-2 bg-forest-900 text-ivory rounded-xl text-xs font-bold hover:bg-forest-800"
              >
                Browse Marketplace
              </Link>
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="bg-sage-50/70 text-charcoal-700/80 font-bold uppercase tracking-wider text-[10px] border-b border-sage-100">
                    <th className="py-3.5 px-6">Booking ID</th>
                    <th className="py-3.5 px-6">Equipment</th>
                    <th className="py-3.5 px-6">Rental Dates</th>
                    <th className="py-3.5 px-6">Total Price</th>
                    <th className="py-3.5 px-6">Status</th>
                    <th className="py-3.5 px-6 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-sage-100">
                  {bookings.map((booking) => {
                    const isPendingPayment = booking.status === 'PENDING_PAYMENT';
                    const isPending = booking.status === 'PENDING';
                    const isApproved = booking.status === 'APPROVED';
                    const isActive = booking.status === 'ACTIVE';
                    const isCancelled = booking.status === 'CANCELLED';
                    const isRejected = booking.status === 'REJECTED';
                    const isCompleted = booking.status === 'COMPLETED';

                    return (
                      <tr key={booking.id} className="hover:bg-sage-50/40 transition">
                        <td className="py-4 px-6 font-bold text-forest-900">
                          #{booking.id}
                        </td>
                        <td className="py-4 px-6">
                          <Link
                            to={`/equipment/${booking.equipmentId}`}
                            className="font-bold text-forest-900 hover:text-emerald-700 transition flex items-center gap-1"
                          >
                            <span>Machine #{booking.equipmentId}</span>
                            <ArrowRight className="w-3 h-3 text-emerald-700" />
                          </Link>
                        </td>
                        <td className="py-4 px-6 text-charcoal-700">
                          <div className="flex items-center gap-1.5 font-medium">
                            <Calendar className="w-3.5 h-3.5 text-emerald-700" />
                            <span>{booking.startDate} to {booking.endDate}</span>
                          </div>
                        </td>
                        <td className="py-4 px-6 font-bold text-forest-900">
                          ₹{booking.totalAmount?.toLocaleString() || '0'}
                        </td>
                        <td className="py-4 px-6">
                          <span
                            className={`px-2.5 py-1 rounded-full text-[10px] font-extrabold uppercase tracking-wider ${
                              isPendingPayment
                                ? 'bg-amber-100 text-amber-800 border border-amber-300'
                                : isPending
                                ? 'bg-blue-100 text-blue-800 border border-blue-300'
                                : isApproved
                                ? 'bg-emerald-100 text-emerald-800 border border-emerald-300'
                                : isActive
                                ? 'bg-lime-100 text-forest-900 border border-lime-300'
                                : isCompleted
                                ? 'bg-sage-100 text-forest-900 border border-sage-300'
                                : isRejected
                                ? 'bg-red-100 text-red-800 border border-red-300'
                                : 'bg-gray-100 text-gray-700 border border-gray-300'
                            }`}
                          >
                            {isPendingPayment
                              ? 'Awaiting payment'
                              : isPending
                              ? 'Awaiting owner approval'
                              : isApproved
                              ? 'Booking confirmed'
                              : isActive
                              ? 'Active rental'
                              : isCompleted
                              ? 'Completed'
                              : isRejected
                              ? 'Rejected'
                              : 'Cancelled'}
                          </span>
                        </td>
                        <td className="py-4 px-6 text-right space-x-2">
                          {/* Razorpay Checkout Pay Button for Unpaid bookings */}
                          {isPendingPayment && (
                            <>
                              <button
                                onClick={() => handlePayNow(booking)}
                                disabled={actionLoadingId === booking.id}
                                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-lime-accent hover:bg-lime-hover text-forest-900 font-extrabold text-[11px] transition shadow-glow-lime disabled:opacity-50"
                              >
                                <CreditCard className="w-3.5 h-3.5 text-forest-900" />
                                <span>
                                  {processingPaymentId === booking.id
                                    ? 'Processing payment...'
                                    : actionLoadingId === booking.id
                                    ? 'Opening...'
                                    : 'Pay with Razorpay'}
                                </span>
                              </button>
                              <button
                                onClick={() => handleCancelBooking(booking.id)}
                                disabled={actionLoadingId === booking.id}
                                className="px-3 py-1.5 rounded-xl bg-sage-100 hover:bg-red-50 text-charcoal-700 hover:text-red-700 font-bold text-[11px] transition disabled:opacity-50"
                              >
                                Cancel
                              </button>
                            </>
                          )}

                          {isPending && (
                            <button
                              onClick={() => handleCancelBooking(booking.id)}
                              disabled={actionLoadingId === booking.id}
                              className="px-3 py-1.5 rounded-xl bg-red-50 hover:bg-red-100 text-red-700 font-bold text-[11px] transition disabled:opacity-50"
                            >
                              {actionLoadingId === booking.id ? 'Cancelling...' : 'Cancel'}
                            </button>
                          )}

                          {booking.status === 'COMPLETED' && (
                            <Link
                              to={`/equipment/${booking.equipmentId}`}
                              className="px-3 py-1.5 rounded-xl bg-emerald-50 hover:bg-emerald-100 text-emerald-800 font-bold text-[11px] transition"
                            >
                              Leave Review
                            </Link>
                          )}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </div>

      </div>
    </div>
  );
};

export default FarmerDashboard;
