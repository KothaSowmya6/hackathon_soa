import axios from 'axios';

// Default configuration:
// Frontend talks to API Gateway on port 8080 by default.
// If API Gateway is offline, it can automatically attempt direct communication with Auth Service on port 8081.
const DEFAULT_GATEWAY_URL = 'http://localhost:8080';
const DIRECT_AUTH_URL = 'http://localhost:8081';

const API_BASE_URL = import.meta.env.VITE_API_URL !== undefined && import.meta.env.VITE_API_URL !== ''
  ? import.meta.env.VITE_API_URL
  : (import.meta.env.DEV ? '' : DEFAULT_GATEWAY_URL);

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 10000,
});

api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    // Do not attach Authorization header to unauthenticated endpoints (login / register)
    const isUnauthenticatedEndpoint = config.url?.includes('/auth/login') || config.url?.includes('/auth/register');
    if (token && !isUnauthenticatedEndpoint) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const config = error.config;

    // Smart Fallback for Auth endpoints:
    // If a request to /auth/* fails with Network Error (e.g. API Gateway 8080 is not running),
    // automatically try connecting directly to Auth Service on port 8081.
    if (
      config &&
      !config._fallbackTried &&
      config.url?.includes('/auth') &&
      (!error.response || error.code === 'ERR_NETWORK' || error.message === 'Network Error')
    ) {
      config._fallbackTried = true;
      try {
        console.warn(`API Gateway unreachable at ${config.baseURL || API_BASE_URL || 'localhost:8080'}. Retrying auth request directly via ${DIRECT_AUTH_URL}...`);
        const fallbackConfig = {
          ...config,
          baseURL: DIRECT_AUTH_URL,
        };
        return await axios(fallbackConfig);
      } catch (fallbackError) {
        return Promise.reject(fallbackError);
      }
    }

    // Do NOT automatically wipe localStorage and force redirect on background 401 errors.
    // This prevents accidental redirect loops when secondary microservices or background syncs fail.
    return Promise.reject(error);
  }
);

export default api;
