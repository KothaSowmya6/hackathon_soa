/**
 * Extracts a clear, user-friendly error message from Axios / backend response errors.
 * Handles Spring Boot validation errors, conflict errors, gateway 503s, and network/CORS issues.
 */
export const getErrorMessage = (err, defaultMessage = 'An unexpected error occurred.') => {
  if (!err) return defaultMessage;

  // 1. Check if user configured or targeted Eureka Server (port 8761)
  const requestUrl = err.config?.url || err.config?.baseURL || '';
  if (requestUrl.includes(':8761') || window.location.port === '8761') {
    return 'Port 8761 is the Eureka Discovery Server (registry only). To register and authenticate, please start Auth Service (port 8081) or API Gateway (port 8080).';
  }

  // 2. Spring Validation Errors: { errors: { email: "...", password: "..." } } or { errors: ["..."] }
  if (err.response?.data?.errors) {
    const { errors } = err.response.data;
    if (typeof errors === 'object' && !Array.isArray(errors)) {
      const messages = Object.entries(errors)
        .map(([field, msg]) => (msg ? `${msg}` : field))
        .filter(Boolean);
      if (messages.length > 0) {
        return messages.join('. ');
      }
    } else if (Array.isArray(errors)) {
      return errors.join('. ');
    } else if (typeof errors === 'string') {
      return errors;
    }
  }

  // 3. Explicit backend error message (e.g., IllegalStateException "Email already registered: ...")
  if (err.response?.data?.message) {
    return err.response.data.message;
  }

  // 4. Spring Boot / Gateway error field: { error: "Service Unavailable", status: 503 }
  if (err.response?.data?.error) {
    const status = err.response.status;
    const errorTitle = err.response.data.error;
    if (status === 503) {
      return 'Target microservice is currently offline or registering with Eureka. Please try again shortly.';
    }
    if (status === 409) {
      return 'Record conflict or account already exists.';
    }
    return `${errorTitle} (${status})`;
  }

  // 5. Raw text response from server
  if (typeof err.response?.data === 'string' && err.response.data.trim()) {
    if (err.response.data.length < 200 && !err.response.data.includes('<html')) {
      return err.response.data.trim();
    }
  }

  // 6. HTTP status code fallback
  if (err.response?.status) {
    const status = err.response.status;
    if (status === 400) return 'Invalid input data. Please check all fields.';
    if (status === 401) {
      if (requestUrl.includes('/auth/login')) {
        return 'Invalid email or password.';
      }
      return 'Session expired or unauthorized (401). Please sign out and sign in again.';
    }
    if (status === 403) return 'Access denied. You do not have permission for this action.';
    if (status === 404) return 'Requested resource or endpoint was not found (404).';
    if (status === 409) return 'Email or record already exists (409 Conflict).';
    if (status === 500) return 'Internal server error (500). Please check backend logs.';
    if (status === 502) return 'Bad Gateway (502). Backend service may be starting or offline.';
    if (status === 503) return 'Service Unavailable (503). Ensure Eureka Discovery & target microservice are running.';
    if (err.response.statusText) return `${err.response.statusText} (${status})`;
  }

  // 7. Network errors / Connection Refused / CORS blocked
  if (err.message) {
    if (err.message === 'Network Error' || err.code === 'ERR_NETWORK') {
      return 'Cannot connect to backend server. Eureka Server on port 8761 is only a service registry; please start Auth Service (port 8081) or API Gateway (port 8080).';
    }
    if (err.code === 'ECONNABORTED') {
      return 'Connection timed out. Server took too long to respond.';
    }
    return err.message;
  }

  return defaultMessage;
};
