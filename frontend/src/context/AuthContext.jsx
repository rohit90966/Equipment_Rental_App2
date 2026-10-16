import React, { createContext, useContext, useState } from 'react';
import api, { clearAuthCredentials, setAuthCredentials } from '../api/axios';

const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(false);
  const [authError, setAuthError] = useState(null);

  // Authenticate user against Spring Security HTTP Basic using /api/users/email/{email}
  const login = async (email, password) => {
    setLoading(true);
    setAuthError(null);
    try {
      // Temporarily set in-memory credentials for the validation request
      setAuthCredentials(email, password);

      const response = await api.get(`/users/email/${encodeURIComponent(email)}`);
      const userData = response.data;

      // Successfully authenticated
      setUser({
        id: userData.id,
        email: userData.email,
        fullName: userData.fullName,
        phone: userData.phone,
        role: userData.role, // 'FARMER' | 'EQUIPMENT_OWNER' | 'ADMIN'
        address: userData.address,
      });
      return { success: true, user: userData };
    } catch (err) {
      clearAuthCredentials();
      setUser(null);
      let errorMsg = 'Invalid email or password.';
      if (err.response?.status === 401) {
        errorMsg = 'Authentication failed. Please verify your email and password.';
      } else if (err.response?.status === 404) {
        errorMsg = 'No account found with this email.';
      } else if (err.response?.data?.message) {
        errorMsg = err.response.data.message;
      }
      setAuthError(errorMsg);
      return { success: false, error: errorMsg };
    } finally {
      setLoading(false);
    }
  };

  // Register user via /api/users/register (public)
  const register = async ({ fullName, email, password, phone, role, address }) => {
    setLoading(true);
    setAuthError(null);
    try {
      const response = await api.post('/users/register', {
        fullName,
        email,
        password,
        phone,
        role,
        address,
      });

      // Auto-login upon registration
      if (response.data) {
        return await login(email, password);
      }
      return { success: true };
    } catch (err) {
      const errorMsg =
        err.response?.data?.message ||
        (err.response?.data?.errors ? Object.values(err.response.data.errors).join(', ') : null) ||
        'Registration failed. Please check your details.';
      setAuthError(errorMsg);
      return { success: false, error: errorMsg };
    } finally {
      setLoading(false);
    }
  };

  const logout = () => {
    clearAuthCredentials();
    setUser(null);
    setAuthError(null);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: !!user,
        loading,
        authError,
        setAuthError,
        login,
        register,
        logout,
        isFarmer: user?.role === 'FARMER',
        isOwner: user?.role === 'EQUIPMENT_OWNER',
        isAdmin: user?.role === 'ADMIN',
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
