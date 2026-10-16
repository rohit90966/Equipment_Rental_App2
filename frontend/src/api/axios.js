import axios from 'axios';

// Create configured Axios instance
// Defaults to relative /api which is proxied by Vite dev server, or VITE_API_BASE_URL if deployed
const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api';

const api = axios.create({
  baseURL: API_BASE,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Holds runtime HTTP Basic Authentication credentials in-memory only
// NEVER persisted in localStorage or sessionStorage for security
let inMemoryAuthHeader = null;

export const setAuthCredentials = (email, password) => {
  if (email && password) {
    const token = btoa(`${email}:${password}`);
    inMemoryAuthHeader = `Basic ${token}`;
  } else {
    inMemoryAuthHeader = null;
  }
};

export const clearAuthCredentials = () => {
  inMemoryAuthHeader = null;
};

export const getAuthCredentialsHeader = () => inMemoryAuthHeader;

// Request interceptor to attach Basic Auth header when user is authenticated
api.interceptors.request.use(
  (config) => {
    if (inMemoryAuthHeader) {
      config.headers.Authorization = inMemoryAuthHeader;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

export default api;
