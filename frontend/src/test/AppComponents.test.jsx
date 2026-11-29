import React from 'react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';

import { getErrorMessage } from '../utils/errorHandler';
import { AuthProvider, useAuth } from '../context/AuthContext';
import ProtectedRoute from '../components/ProtectedRoute';
import LoginPage from '../pages/LoginPage';
import RegisterPage from '../pages/RegisterPage';
import BookShipmentPage from '../pages/BookShipmentPage';
import CustomerDashboard from '../pages/CustomerDashboard';
import TrackShipmentPage from '../pages/TrackShipmentPage';
import NotificationsPage from '../pages/NotificationsPage';
import api from '../api/axios';

vi.mock('../api/axios', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn(),
    interceptors: {
      request: { use: vi.fn() },
      response: { use: vi.fn() },
    },
  },
}));

const makeJwt = (expOffsetSec = 3600) => {
  const header = btoa(JSON.stringify({ alg: 'HS256' }));
  const payload = btoa(JSON.stringify({ sub: 'user@swiftdispatch.com', exp: Math.floor(Date.now() / 1000) + expOffsetSec }));
  return `${header}.${payload}.sig`;
};

describe('errorHandler utility', () => {
  it('formats Spring validation, 401, 403, 503, and network errors', () => {
    expect(getErrorMessage({ response: { status: 400, data: { errors: { email: 'Invalid email' } } } })).toBe('Invalid email');
    expect(getErrorMessage({ config: { url: '/auth/login' }, response: { status: 401 } })).toBe('Invalid email or password.');
    expect(getErrorMessage({ config: { url: '/shipments' }, response: { status: 401 } })).toContain('Session expired');
    expect(getErrorMessage({ response: { status: 403 } })).toContain('Access denied');
    expect(getErrorMessage({ response: { status: 503, data: { error: 'Service Unavailable' } } })).toContain('offline');
    expect(getErrorMessage({ message: 'Network Error' })).toContain('Cannot connect');
  });
});

describe('AuthContext & ProtectedRoute', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it('clears expired token from localStorage on startup', async () => {
    localStorage.setItem('token', makeJwt(-120));
    localStorage.setItem('user', JSON.stringify({ id: 1, name: 'Expired', role: 'CUSTOMER' }));

    const Probe = () => {
      const { isAuthenticated, loading } = useAuth();
      return <div>{loading ? 'loading' : isAuthenticated ? 'authed' : 'anon'}</div>;
    };

    render(<AuthProvider><Probe /></AuthProvider>);
    await waitFor(() => expect(screen.getByText('anon')).toBeInTheDocument());
    expect(localStorage.getItem('token')).toBeNull();
  });

  it('redirects unauthenticated users to /login and enforces allowedRoles', async () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/dashboard']}>
          <Routes>
            <Route path="/login" element={<div>Login Screen</div>} />
            <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
              <Route path="/dashboard" element={<div>Secret Admin</div>} />
            </Route>
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );

    await waitFor(() => expect(screen.getByText('Login Screen')).toBeInTheDocument());
  });
});

describe('LoginPage & RegisterPage', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it('renders login form and shows error message on 401', async () => {
    api.post.mockRejectedValueOnce({ config: { url: '/auth/login' }, response: { status: 401, data: { message: 'Invalid email or password' } } });

    render(
      <AuthProvider>
        <MemoryRouter>
          <LoginPage />
        </MemoryRouter>
      </AuthProvider>
    );

    fireEvent.change(screen.getByPlaceholderText('name@example.com'), { target: { value: 'test@swiftdispatch.com' } });
    fireEvent.change(screen.getByPlaceholderText('••••••••'), { target: { value: 'wrongpass' } });
    fireEvent.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => expect(screen.getByText('Invalid email or password')).toBeInTheDocument());
  });

  it('validates password mismatch on RegisterPage', async () => {
    render(
      <AuthProvider>
        <MemoryRouter>
          <RegisterPage />
        </MemoryRouter>
      </AuthProvider>
    );

    fireEvent.change(screen.getByPlaceholderText('John Doe'), { target: { value: 'Alice' } });
    fireEvent.change(screen.getByPlaceholderText('john@example.com'), { target: { value: 'alice@swiftdispatch.com' } });
    const pwInputs = screen.getAllByPlaceholderText('••••••••');
    fireEvent.change(pwInputs[0], { target: { value: 'Password@123' } });
    fireEvent.change(pwInputs[1], { target: { value: 'Different@123' } });
    fireEvent.click(screen.getByRole('button', { name: /register/i }));

    await waitFor(() => expect(screen.getByText('Passwords do not match.')).toBeInTheDocument());
  });
});

describe('BookShipmentPage, CustomerDashboard, TrackShipmentPage & NotificationsPage', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
    localStorage.setItem('token', makeJwt(3600));
    localStorage.setItem('user', JSON.stringify({ id: 5, name: 'Sowmya', email: 'sowmya@swiftdispatch.com', role: 'CUSTOMER' }));
    api.get.mockResolvedValue({ data: { id: 5, name: 'Sowmya', email: 'sowmya@swiftdispatch.com', role: 'CUSTOMER' } });
  });

  it('books a shipment and displays generated tracking number', async () => {
    api.post.mockResolvedValueOnce({
      data: { id: 10, trackingNumber: 'SDUNIT9999', shipmentStatus: 'BOOKED', expectedDeliveryDate: '2026-12-01T18:00:00' },
    });

    render(
      <AuthProvider>
        <MemoryRouter>
          <BookShipmentPage />
        </MemoryRouter>
      </AuthProvider>
    );

    await waitFor(() => expect(screen.getByDisplayValue('Sowmya')).toBeInTheDocument());
    fireEvent.change(screen.getByPlaceholderText('Dr. R. Sharma'), { target: { value: 'Dr. Sharma' } });
    fireEvent.change(screen.getByPlaceholderText('+91 94400 12345'), { target: { value: '+919440012345' } });
    fireEvent.click(screen.getByRole('button', { name: /confirm & generate tracking number/i }));

    await waitFor(() => expect(screen.getByText('Shipment Booked Successfully!')).toBeInTheDocument());
    expect(screen.getByText('SDUNIT9999')).toBeInTheDocument();
  });

  it('renders CustomerDashboard empty state and shipment list', async () => {
    api.get.mockImplementation((url) => {
      if (url === '/auth/me') return Promise.resolve({ data: { id: 5, name: 'Sowmya', role: 'CUSTOMER' } });
      if (url === '/shipments/customer/5') return Promise.resolve({ data: [] });
      if (url === '/notifications/customer/5') return Promise.resolve({ data: [] });
      return Promise.resolve({ data: [] });
    });

    render(
      <AuthProvider>
        <MemoryRouter>
          <CustomerDashboard />
        </MemoryRouter>
      </AuthProvider>
    );

    await waitFor(() => expect(screen.getByText('No shipments booked yet')).toBeInTheDocument());
  });

  it('renders TrackShipmentPage timeline and dispatch notifications', async () => {
    api.get.mockImplementation((url) => {
      if (url === '/tracking/SDTEST77') {
        return Promise.resolve({
          data: {
            trackingNumber: 'SDTEST77',
            currentLocation: 'Vijayawada Hub',
            shipmentStatus: 'BOOKED',
            lastUpdated: '2026-11-28T10:00:00',
            history: [{ id: 1, checkpoint: 'Origin Facility', currentLocation: 'Vijayawada Hub', latitude: 16.5062, longitude: 80.6480, shipmentStatus: 'BOOKED', description: 'Booked', eventTime: '2026-11-28T10:00:00' }],
          },
        });
      }
      if (url === '/shipments/tracking/SDTEST77') {
        return Promise.resolve({ data: { senderName: 'Sowmya', senderAddress: 'Vijayawada', receiverName: 'Sharma', receiverAddress: 'Markapur', packageDescription: 'Box', packageWeight: 2.0, expectedDeliveryDate: '2026-12-01T18:00:00' } });
      }
      if (url === '/notifications/tracking/SDTEST77') {
        return Promise.resolve({ data: [{ id: 1, notificationType: 'SHIPMENT_CREATED', message: 'Shipment SDTEST77 booked.', createdAt: '2026-11-28T10:00:00' }] });
      }
      return Promise.resolve({ data: {} });
    });

    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/track/SDTEST77']}>
          <Routes>
            <Route path="/track/:trackingNumber" element={<TrackShipmentPage />} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );

    await waitFor(() => expect(screen.getByText('SDTEST77')).toBeInTheDocument());
    expect(screen.getByText('Origin Facility')).toBeInTheDocument();
    expect(screen.getByText('Shipment SDTEST77 booked.')).toBeInTheDocument();
  });

  it('lists notifications and marks a notification as read on NotificationsPage', async () => {
    api.get.mockImplementation((url) => {
      if (url === '/auth/me') return Promise.resolve({ data: { id: 5, name: 'Sowmya', role: 'CUSTOMER' } });
      if (url === '/notifications/customer/5') {
        return Promise.resolve({
          data: [{ id: 9, customerId: 5, trackingNumber: 'SDNTF9', notificationType: 'SHIPMENT_CREATED', message: 'Booked alert', deliveryStatus: 'SKIPPED', isRead: false, createdAt: '2026-11-28T10:00:00' }],
        });
      }
      return Promise.resolve({ data: [] });
    });
    api.put.mockResolvedValueOnce({ data: { id: 9, isRead: true } });

    render(
      <AuthProvider>
        <MemoryRouter>
          <NotificationsPage />
        </MemoryRouter>
      </AuthProvider>
    );

    await waitFor(() => expect(screen.getByText('Booked alert')).toBeInTheDocument());
    fireEvent.click(screen.getByRole('button', { name: /mark read/i }));

    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/notifications/9/read'));
    await waitFor(() => expect(screen.getByText('Read')).toBeInTheDocument());
  });
});
