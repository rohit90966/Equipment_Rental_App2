import React, { createContext, useContext, useEffect, useState } from 'react';
import api, { registerUnauthorizedHandler } from '../api/axios';

const AuthContext = createContext(null);

const mapUserData = (userData) => {
  if (!userData) return null;
  return {
    id: userData.id,
    email: userData.email,
    fullName: userData.fullName,
    phone: userData.phone,
    role: userData.role, // 'FARMER' | 'EQUIPMENT_OWNER' | 'ADMIN'
    address: userData.address,
  };
};

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null);
  const [sessionId, setSessionId] = useState(null);
  const [initializing, setInitializing] = useState(true);
  const [loading, setLoading] = useState(false);
  const [authError, setAuthError] = useState(null);

  // Restore session from HttpOnly JWT cookies on app load / refresh
  useEffect(() => {
    let active = true;

    const unregister = registerUnauthorizedHandler(() => {
      if (active) {
        setUser(null);
        setSessionId(null);
      }
    });

    const restoreSession = async () => {
      try {
        const response = await api.get('/auth/me');
        if (active && response.data?.authenticated && response.data?.user) {
          setUser(mapUserData(response.data.user));
          setSessionId(response.data.sessionId || null);
        }
      } catch {
        if (active) {
          setUser(null);
          setSessionId(null);
        }
      } finally {
        if (active) {
          setInitializing(false);
        }
      }
    };

    restoreSession();

    return () => {
      active = false;
      unregister();
    };
  }, []);

  // Authenticate user via JWT + HttpOnly session cookies
  const login = async (email, password) => {
    setLoading(true);
    setAuthError(null);
    try {
      const response = await api.post('/auth/login', { email, password });
      const userData = response.data?.user;

      setUser(mapUserData(userData));
      setSessionId(response.data?.sessionId || null);
      return { success: true, user: userData };
    } catch (err) {
      setUser(null);
      setSessionId(null);
      let errorMsg = 'Invalid email or password.';
      if (err.response?.status === 401) {
        errorMsg = err.response?.data?.message || 'Authentication failed. Please verify your email and password.';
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

  // Register user via /api/auth/register (sets JWT + session cookies immediately)
  const register = async ({ fullName, email, password, phone, role, address }) => {
    setLoading(true);
    setAuthError(null);
    try {
      const response = await api.post('/auth/register', {
        fullName,
        email,
        password,
        phone,
        role,
        address,
      });

      const userData = response.data?.user;
      if (userData) {
        setUser(mapUserData(userData));
        setSessionId(response.data?.sessionId || null);
        return { success: true, user: userData };
      }
      return { success: true };
    } catch (err) {
      const validationErrors = err.response?.data?.validationErrors;
      const errorMsg =
        (validationErrors ? Object.values(validationErrors).join(', ') : null) ||
        err.response?.data?.message ||
        'Registration failed. Please check your details.';
      setAuthError(errorMsg);
      return { success: false, error: errorMsg };
    } finally {
      setLoading(false);
    }
  };

  const logout = async () => {
    try {
      await api.post('/auth/logout');
    } catch {
      // Clear client state even if session was already expired/revoked
    } finally {
      setUser(null);
      setSessionId(null);
      setAuthError(null);
    }
  };

  const logoutAll = async () => {
    try {
      await api.post('/auth/logout-all');
    } catch {
      // Clear client state even if request fails
    } finally {
      setUser(null);
      setSessionId(null);
      setAuthError(null);
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        sessionId,
        isAuthenticated: !!user,
        initializing,
        loading,
        authError,
        setAuthError,
        login,
        register,
        logout,
        logoutAll,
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
