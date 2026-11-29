import React, { useState, useEffect } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import api from '../api/axios';
import { Package, User, MapPin, ArrowRight, CheckCircle2, AlertCircle } from 'lucide-react';
import { getErrorMessage } from '../utils/errorHandler';

const BookShipmentPage = () => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const [formData, setFormData] = useState({
    senderName: user?.name || '',
    senderAddress: 'Vijayawada Central Logistics Hub, Andhra Pradesh',
    senderPhone: user?.phone || '+91 98765 43210',
    receiverName: '',
    receiverAddress: 'Markapur Town, Prakasam District, Andhra Pradesh',
    receiverPhone: '',
    packageDescription: 'Electronics & Component Spares',
    packageWeight: '2.5',
    expectedDeliveryDate: new Date(Date.now() + 3 * 24 * 60 * 60 * 1000).toISOString().split('T')[0]
  });

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [isAuthError, setIsAuthError] = useState(false);
  const [bookingResult, setBookingResult] = useState(null);

  useEffect(() => {
    if (user) {
      setFormData((prev) => ({
        ...prev,
        senderName: prev.senderName || user.name || '',
        senderPhone: prev.senderPhone === '+91 98765 43210' && user.phone ? user.phone : prev.senderPhone
      }));
    }
  }, [user]);

  const handleChange = (e) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setIsAuthError(false);
    setLoading(true);

    try {
      const payload = {
        ...formData,
        packageWeight: parseFloat(formData.packageWeight),
        customerId: user?.id || 1,
        expectedDeliveryDate: formData.expectedDeliveryDate ? `${formData.expectedDeliveryDate}T18:00:00` : null
      };

      const res = await api.post('/shipments', payload);
      setBookingResult(res.data);
      window.dispatchEvent(new Event('notifications-updated'));
    } catch (err) {
      setIsAuthError(err.response?.status === 401);
      setError(getErrorMessage(err, 'Failed to book shipment. Check microservices connection.'));
    } finally {
      setLoading(false);
    }
  };

  if (bookingResult) {
    return (
      <div className="container" style={{ padding: '60px 20px', maxWidth: '640px', flex: 1 }}>
        <div className="card" style={{ textAlign: 'center', padding: '40px' }}>
          <div style={{
            background: '#dcfce7',
            color: '#16a34a',
            width: '64px',
            height: '64px',
            borderRadius: '50%',
            display: 'inline-flex',
            alignItems: 'center',
            justifyContent: 'center',
            marginBottom: '20px'
          }}>
            <CheckCircle2 size={36} />
          </div>

          <h2 style={{ fontSize: '1.8rem', fontWeight: 700, color: 'var(--primary-navy)', marginBottom: '8px' }}>
            Shipment Booked Successfully!
          </h2>
          <p style={{ color: 'var(--text-muted)', marginBottom: '24px' }}>
            Your package has been registered, tracking has been initialized, and a dispatch notification has been created.
          </p>

          <div style={{ background: '#f8fafc', border: '1px dashed var(--accent-blue)', borderRadius: '12px', padding: '20px', marginBottom: '28px' }}>
            <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '1px' }}>
              Your Unique Tracking Number
            </div>
            <div style={{ fontSize: '2rem', fontWeight: 800, color: 'var(--accent-blue)', margin: '8px 0' }}>
              {bookingResult.trackingNumber}
            </div>
            <div style={{ fontSize: '0.85rem', color: '#64748b' }}>
              Status: <span className="badge badge-booked">BOOKED</span> | Expected: {new Date(bookingResult.expectedDeliveryDate).toLocaleDateString()}
            </div>
          </div>

          <div style={{ display: 'flex', gap: '12px', justifyContent: 'center', flexWrap: 'wrap' }}>
            <Link to={`/track/${bookingResult.trackingNumber}`} className="btn-secondary" style={{ padding: '12px 24px' }}>
              View Timeline
            </Link>
            <Link to={`/live/${bookingResult.trackingNumber}`} className="btn-primary" style={{ padding: '12px 24px' }}>
              Open Live GPS Map
            </Link>
            <Link to="/dashboard" className="btn-dark" style={{ padding: '12px 24px' }}>
              Customer Dashboard
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="container" style={{ padding: '40px 20px', maxWidth: '840px', flex: 1 }}>
      <div style={{ marginBottom: '28px' }}>
        <h1 style={{ fontSize: '1.8rem', fontWeight: 700, color: 'var(--primary-navy)' }}>
          Book a New Shipment
        </h1>
        <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginTop: '4px' }}>
          Fill in sender and destination details to generate an automated tracking number and dispatch route.
        </p>
      </div>

      {error && (
        <div style={{ background: '#fee2e2', border: '1px solid #fca5a5', color: '#b91c1c', padding: '14px', borderRadius: '8px', marginBottom: '24px', display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '12px', flexWrap: 'wrap' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
            <AlertCircle size={20} />
            <span>{error}</span>
          </div>
          {isAuthError && (
            <button type="button" onClick={logout} className="btn-primary" style={{ padding: '6px 14px', fontSize: '0.82rem' }}>
              Sign In Again
            </button>
          )}
        </div>
      )}

      <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: '24px' }}>
        {/* Sender Section */}
        <div className="card">
          <h3 style={{ fontSize: '1.1rem', fontWeight: 600, color: 'var(--secondary-navy)', marginBottom: '16px', display: 'flex', alignItems: 'center', gap: '8px' }}>
            <User size={18} color="var(--accent-blue)" /> Sender Details (Origin)
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: '16px' }}>
            <div>
              <label style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Sender Name</label>
              <input type="text" name="senderName" required value={formData.senderName} onChange={handleChange} />
            </div>
            <div>
              <label style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Sender Phone</label>
              <input type="tel" name="senderPhone" required value={formData.senderPhone} onChange={handleChange} />
            </div>
            <div style={{ gridColumn: '1 / -1' }}>
              <label style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Pickup Address</label>
              <input type="text" name="senderAddress" required value={formData.senderAddress} onChange={handleChange} />
            </div>
          </div>
        </div>

        {/* Receiver Section */}
        <div className="card">
          <h3 style={{ fontSize: '1.1rem', fontWeight: 600, color: 'var(--secondary-navy)', marginBottom: '16px', display: 'flex', alignItems: 'center', gap: '8px' }}>
            <MapPin size={18} color="#16a34a" /> Receiver Details (Destination)
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: '16px' }}>
            <div>
              <label style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Receiver Name</label>
              <input type="text" name="receiverName" required placeholder="Dr. R. Sharma" value={formData.receiverName} onChange={handleChange} />
            </div>
            <div>
              <label style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Receiver Phone</label>
              <input type="tel" name="receiverPhone" required placeholder="+91 94400 12345" value={formData.receiverPhone} onChange={handleChange} />
            </div>
            <div style={{ gridColumn: '1 / -1' }}>
              <label style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Delivery Address</label>
              <input type="text" name="receiverAddress" required value={formData.receiverAddress} onChange={handleChange} />
            </div>
          </div>
        </div>

        {/* Package Specifications */}
        <div className="card">
          <h3 style={{ fontSize: '1.1rem', fontWeight: 600, color: 'var(--secondary-navy)', marginBottom: '16px', display: 'flex', alignItems: 'center', gap: '8px' }}>
            <Package size={18} color="#d97706" /> Package Specifications
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '16px' }}>
            <div>
              <label style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Package Description</label>
              <input type="text" name="packageDescription" required value={formData.packageDescription} onChange={handleChange} />
            </div>
            <div>
              <label style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Weight (kg)</label>
              <input type="number" step="0.1" name="packageWeight" required value={formData.packageWeight} onChange={handleChange} />
            </div>
            <div>
              <label style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, marginBottom: '6px' }}>Expected Delivery Date</label>
              <input type="date" name="expectedDeliveryDate" value={formData.expectedDeliveryDate} onChange={handleChange} />
            </div>
          </div>
        </div>

        <button
          type="submit"
          disabled={loading}
          className="btn-primary"
          style={{ padding: '14px', fontSize: '1.05rem', fontWeight: 600, display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '10px' }}
        >
          {loading ? 'Processing Booking...' : 'Confirm & Generate Tracking Number'}
          <ArrowRight size={20} />
        </button>
      </form>
    </div>
  );
};

export default BookShipmentPage;
