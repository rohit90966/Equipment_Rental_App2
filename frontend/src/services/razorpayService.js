import api from '../api/axios';

/**
 * Loads the Razorpay checkout.js script if not already present.
 */
export const loadRazorpayScript = () => {
  return new Promise((resolve) => {
    if (window.Razorpay) {
      resolve(true);
      return;
    }
    const script = document.createElement('script');
    script.src = 'https://checkout.razorpay.com/v1/checkout.js';
    script.onload = () => resolve(true);
    script.onerror = () => resolve(false);
    document.body.appendChild(script);
  });
};

let isCheckoutActive = false;

/**
 * Initiates Razorpay Standard Web Checkout.
 * 
 * @param {Object} options
 * @param {number} options.bookingId - Associated booking ID
 * @param {string} [options.equipmentName] - Name of equipment being rented
 * @param {Object} [options.user] - Current user info { fullName, email, phone }
 * @param {Object} [options.precreatedOrder] - Optional order details { orderId, amount, currency, keyId }
 * @param {Function} [options.onProcessing] - Callback when verification starts
 * @param {Function} options.onSuccess - Callback on verified payment { paymentId, orderId, bookingId }
 * @param {Function} options.onError - Callback on failure or rejection
 * @param {Function} [options.onDismiss] - Callback when user closes the modal
 */
export const initiateRazorpayCheckout = async ({
  bookingId,
  equipmentName = 'Agricultural Equipment Rental',
  user = {},
  precreatedOrder = null,
  onProcessing,
  onSuccess,
  onError,
  onDismiss,
}) => {
  if (isCheckoutActive) {
    console.warn('Checkout is already open or in progress.');
    return;
  }

  try {
    isCheckoutActive = true;

    const isLoaded = await loadRazorpayScript();
    if (!isLoaded) {
      throw new Error('Razorpay SDK failed to load. Please check your internet connection.');
    }

    let orderData = precreatedOrder;

    // If precreated order info is not provided, create or retrieve from backend
    if (!orderData || !orderData.order_id) {
      const orderPayload = {
        bookingId,
        receipt: `bkg_${bookingId}`,
      };

      const orderRes = await api.post('/create-order', orderPayload);
      orderData = orderRes.data;
    }

    if (!orderData || !orderData.order_id) {
      throw new Error('Backend failed to return a valid Razorpay order ID.');
    }
    if (!orderData.keyId) {
      throw new Error('Backend did not return the Razorpay public key.');
    }

    // Configure & Open Razorpay Modal
    const razorpayOptions = {
      key: orderData.keyId,
      amount: orderData.amount,
      currency: orderData.currency || 'INR',
      name: 'Terra Precision Ag',
      description: `Lease Payment: ${equipmentName}`,
      image: '/favicon.svg',
      order_id: orderData.order_id,
      handler: async function (response) {
        try {
          if (onProcessing) {
            onProcessing();
          }

          // Verify Payment Signature via Backend (POST /api/verify-payment)
          const verifyPayload = {
            razorpay_order_id: response.razorpay_order_id,
            razorpay_payment_id: response.razorpay_payment_id,
            razorpay_signature: response.razorpay_signature,
            bookingId: bookingId,
          };

          const verifyRes = await api.post('/verify-payment', verifyPayload);
          isCheckoutActive = false;

          if (verifyRes.data && verifyRes.data.success) {
            if (onSuccess) {
              onSuccess({
                paymentId: response.razorpay_payment_id,
                orderId: response.razorpay_order_id,
                bookingId: bookingId,
              });
            }
          } else {
            throw new Error(verifyRes.data?.message || 'Signature verification rejected by server.');
          }
        } catch (verifyErr) {
          isCheckoutActive = false;
          console.error('Signature verification error:', verifyErr);
          const msg = verifyErr.response?.data?.message || verifyErr.message || 'Payment verification failed.';
          if (onError) onError(msg);
        }
      },
      prefill: {
        name: user?.fullName || '',
        email: user?.email || '',
        contact: user?.phone || '',
      },
      notes: {
        booking_id: bookingId ? String(bookingId) : '',
        equipment: equipmentName,
      },
      theme: {
        color: '#12372A', // Terra deep forest green brand color
      },
      modal: {
        ondismiss: function () {
          isCheckoutActive = false;
          console.log('Razorpay checkout modal closed by user');
          if (onDismiss) onDismiss();
        },
      },
    };

    const rzp = new window.Razorpay(razorpayOptions);

    rzp.on('payment.failed', function (response) {
      isCheckoutActive = false;
      console.error('Razorpay payment failed:', response.error);
      const errMsg = response.error?.description || 'Payment was declined or failed.';
      if (onError) onError(errMsg);
    });

    rzp.open();

  } catch (err) {
    isCheckoutActive = false;
    console.error('Razorpay checkout launch error:', err);
    const msg = err.response?.data?.message || err.message || 'Unable to open payment modal.';
    if (onError) onError(msg);
  }
};
