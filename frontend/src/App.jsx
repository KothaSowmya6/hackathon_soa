import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import Navbar from './components/Navbar';
import Footer from './components/Footer';
import ProtectedRoute from './components/ProtectedRoute';

import HomePage from './pages/HomePage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import CustomerDashboard from './pages/CustomerDashboard';
import BookShipmentPage from './pages/BookShipmentPage';
import TrackShipmentPage from './pages/TrackShipmentPage';
import LiveTrackingPage from './pages/LiveTrackingPage';
import NotificationsPage from './pages/NotificationsPage';
import AdminDashboard from './pages/AdminDashboard';
import DeliveryAgentDashboard from './pages/DeliveryAgentDashboard';
import ServicesStatusPage from './pages/ServicesStatusPage';

function App() {
  return (
    <AuthProvider>
      <Router>
        <div style={{ display: 'flex', flexDirection: 'column', minHeight: '100vh' }}>
          <Navbar />
          <main style={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
            <Routes>
              {/* Public Routes */}
              <Route path="/" element={<HomePage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/track" element={<TrackShipmentPage />} />
              <Route path="/track/:trackingNumber" element={<TrackShipmentPage />} />
              <Route path="/live/:trackingNumber" element={<LiveTrackingPage />} />
              <Route path="/services" element={<ServicesStatusPage />} />

              {/* Protected Authenticated Routes */}
              <Route element={<ProtectedRoute />}>
                <Route path="/dashboard" element={<CustomerDashboard />} />
                <Route path="/book" element={<BookShipmentPage />} />
                <Route path="/notifications" element={<NotificationsPage />} />
              </Route>

              {/* Delivery Agent Console */}
              <Route element={<ProtectedRoute allowedRoles={['DELIVERY_AGENT', 'ADMIN']} />}>
                <Route path="/agent" element={<DeliveryAgentDashboard />} />
              </Route>

              {/* Administrator Portal */}
              <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
                <Route path="/admin" element={<AdminDashboard />} />
              </Route>

              {/* Catch-all redirect */}
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </main>
          <Footer />
        </div>
      </Router>
    </AuthProvider>
  );
}

export default App;
