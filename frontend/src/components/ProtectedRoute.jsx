import React from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

const ProtectedRoute = ({ children, requiredRole }) => {
  const { user, isAuthenticated, initializing } = useAuth();

  if (initializing) {
    return (
      <div className="min-h-[60vh] flex items-center justify-center bg-ivory">
        <div className="flex flex-col items-center gap-3 text-forest-900">
          <div className="w-8 h-8 border-4 border-emerald-700 border-t-transparent rounded-full animate-spin" />
          <span className="text-xs font-semibold tracking-wide text-charcoal-700">
            Verifying session...
          </span>
        </div>
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  if (requiredRole && user?.role !== requiredRole && user?.role !== 'ADMIN') {
    return <Navigate to="/" replace />;
  }

  return children;
};

export default ProtectedRoute;
