import React, { useState, useEffect } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import api from '../api/axios';
import { Search, MapPin, Navigation, AlertCircle, Play, Bell } from 'lucide-react';
import { getErrorMessage } from '../utils/errorHandler';

const TrackShipmentPage = () => {
  const { trackingNumber: paramTracking } = useParams();
  const [trackingNumber, setTrackingNumber] = useState(paramTracking || '');
  const [trackingData, setTrackingData] = useState(null);
  const [shipmentData, setShipmentData] = useState(null);
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [simulating, setSimulating] = useState(false);
  const navigate = useNavigate();

  const fetchTracking = async (numberToSearch) => {
    if (!numberToSearch) return;
    const normalized = numberToSearch.trim().toUpperCase();
    setLoading(true);
    setError('');

    try {
      const trackRes = await api.get(`/tracking/${normalized}`);
      setTrackingData(trackRes.data);

      const [shipRes, notifRes] = await Promise.allSettled([
        api.get(`/shipments/tracking/${normalized}`),
        api.get(`/notifications/tracking/${normalized}`)
      ]);

      setShipmentData(shipRes.status === 'fulfilled' ? shipRes.value.data : null);
      setNotifications(notifRes.status === 'fulfilled' && Array.isArray(notifRes.value.data) ? notifRes.value.data : []);
    } catch (err) {
      setError(getErrorMessage(err, 'No tracking information found for: ' + normalized));
      setTrackingData(null);
      setShipmentData(null);
      setNotifications([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (paramTracking) {
      setTrackingNumber(paramTracking);
      fetchTracking(paramTracking);
    }
  }, [paramTracking]);

  const handleSearch = (e) => {
    e.preventDefault();
    if (trackingNumber.trim()) {
      navigate(`/track/${trackingNumber.trim().toUpperCase()}`);
      fetchTracking(trackingNumber.trim().toUpperCase());
    }
  };

  const handleStartSimulation = async () => {
    if (!trackingData?.trackingNumber) return;
    setSimulating(true);
    try {
      await api.post(`/tracking/${trackingData.trackingNumber}/simulate`);
      alert('GPS Route Simulation started! Switch to Live Map to see real-time updates.');
      navigate(`/live/${trackingData.trackingNumber}`);
    } catch (err) {
      alert('Failed to trigger simulation: ' + getErrorMessage(err));
    } finally {
      setSimulating(false);
    }
  };

  return (
    <div className="container" style={{ padding: '40px 20px', maxWidth: '960px', flex: 1 }}>
      {/* Search Header */}
      <div style={{ textAlign: 'center', marginBottom: '32px' }}>
        <h1 style={{ fontSize: '2rem', fontWeight: 800, color: 'var(--primary-navy)' }}>
          Track Your Shipment
        </h1>
        <p style={{ color: 'var(--text-muted)', fontSize: '0.95rem', marginTop: '6px' }}>
          Enter your unique SwiftDispatch tracking number to view real-time checkpoints and alerts
        </p>

        <form onSubmit={handleSearch} style={{ maxWidth: '560px', margin: '24px auto 0', display: 'flex', gap: '8px' }}>
          <div style={{ position: 'relative', flex: 1, display: 'flex', alignItems: 'center' }}>
            <Search size={18} style={{ position: 'absolute', left: '14px', color: '#94a3b8' }} />
            <input
              type="text"
              placeholder="e.g. SDWEBPQMUY..."
              value={trackingNumber}
              onChange={(e) => setTrackingNumber(e.target.value)}
              style={{ paddingLeft: '42px' }}
            />
          </div>
          <button type="submit" className="btn-primary" style={{ padding: '10px 20px' }}>
            Search
          </button>
        </form>
      </div>

      {loading && (
        <div style={{ textAlign: 'center', padding: '60px', color: 'var(--text-muted)' }}>
          Fetching real-time tracking checkpoints...
        </div>
      )}

      {error && (
        <div style={{ background: '#fee2e2', border: '1px solid #fca5a5', color: '#b91c1c', padding: '16px', borderRadius: '10px', display: 'flex', alignItems: 'center', gap: '10px', maxWidth: '640px', margin: '0 auto 24px' }}>
          <AlertCircle size={22} />
          <div>{error}</div>
        </div>
      )}

      {trackingData && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '24px' }}>
          {/* Current Status Card */}
          <div className="card" style={{ borderLeft: '6px solid var(--accent-blue)' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '16px' }}>
              <div>
                <span className="badge badge-booked" style={{ marginBottom: '8px' }}>
                  TRACKING NUMBER
                </span>
                <h2 style={{ fontSize: '1.8rem', fontWeight: 800, color: 'var(--primary-navy)' }}>
                  {trackingData.trackingNumber}
                </h2>
                <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginTop: '6px', color: 'var(--text-muted)', fontSize: '0.9rem' }}>
                  <MapPin size={16} color="var(--accent-blue)" />
                  <span>Current Location: <strong>{trackingData.currentLocation}</strong></span>
                </div>
              </div>

              <div style={{ textAlign: 'right' }}>
                <span className={`badge badge-${trackingData.shipmentStatus.toLowerCase()}`} style={{ fontSize: '0.85rem', padding: '6px 14px' }}>
                  {trackingData.shipmentStatus.replace(/_/g, ' ')}
                </span>
                <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginTop: '8px' }}>
                  Last Telemetry: {new Date(trackingData.lastUpdated).toLocaleTimeString()}
                </div>
              </div>
            </div>

            <div style={{ display: 'flex', gap: '12px', marginTop: '24px', paddingTop: '18px', borderTop: '1px solid var(--border-color)', flexWrap: 'wrap' }}>
              <Link to={`/live/${trackingData.trackingNumber}`} className="btn-primary" style={{ display: 'flex', alignItems: 'center', gap: '6px', fontSize: '0.9rem' }}>
                <Navigation size={16} /> Open Interactive Map
              </Link>
              <button
                onClick={handleStartSimulation}
                disabled={simulating}
                className="btn-secondary"
                style={{ display: 'flex', alignItems: 'center', gap: '6px', fontSize: '0.9rem' }}
              >
                <Play size={16} color="var(--accent-blue)" /> Simulate GPS Route (AP Corridor)
              </button>
            </div>
          </div>

          {/* Shipment Overview */}
          {shipmentData && (
            <div className="card">
              <h3 style={{ fontSize: '1.05rem', fontWeight: 600, marginBottom: '14px', color: 'var(--secondary-navy)' }}>
                Shipment Information
              </h3>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '16px', fontSize: '0.9rem' }}>
                <div>
                  <div style={{ color: 'var(--text-muted)', fontSize: '0.8rem' }}>Sender (Origin)</div>
                  <div style={{ fontWeight: 600 }}>{shipmentData.senderName}</div>
                  <div style={{ color: '#64748b' }}>{shipmentData.senderAddress}</div>
                </div>
                <div>
                  <div style={{ color: 'var(--text-muted)', fontSize: '0.8rem' }}>Receiver (Destination)</div>
                  <div style={{ fontWeight: 600 }}>{shipmentData.receiverName}</div>
                  <div style={{ color: '#64748b' }}>{shipmentData.receiverAddress}</div>
                </div>
                <div>
                  <div style={{ color: 'var(--text-muted)', fontSize: '0.8rem' }}>Package Specs</div>
                  <div>{shipmentData.packageDescription || 'Standard Parcel'} ({shipmentData.packageWeight} kg)</div>
                  <div style={{ color: '#64748b' }}>Expected: {shipmentData.expectedDeliveryDate ? new Date(shipmentData.expectedDeliveryDate).toLocaleDateString() : 'N/A'}</div>
                </div>
              </div>
            </div>
          )}

          {/* Dispatch Alerts from Notification Service */}
          <div className="card">
            <h3 style={{ fontSize: '1.05rem', fontWeight: 600, marginBottom: '14px', color: 'var(--secondary-navy)', display: 'flex', alignItems: 'center', gap: '8px' }}>
              <Bell size={18} color="var(--accent-blue)" /> Dispatch Notifications ({notifications.length})
            </h3>
            {notifications.length === 0 ? (
              <p style={{ fontSize: '0.88rem', color: 'var(--text-muted)' }}>No notifications recorded for this tracking number yet.</p>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                {notifications.map((n) => (
                  <div key={n.id} style={{ padding: '10px 14px', borderRadius: '8px', background: '#f8fafc', borderLeft: '4px solid var(--accent-blue)' }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '8px' }}>
                      <span className={`badge badge-${n.notificationType?.toLowerCase() || 'booked'}`}>{n.notificationType}</span>
                      <span style={{ fontSize: '0.78rem', color: '#94a3b8' }}>{new Date(n.createdAt).toLocaleString()}</span>
                    </div>
                    <div style={{ fontSize: '0.88rem', color: '#334155', marginTop: '4px' }}>{n.message}</div>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Timeline History */}
          <div className="card">
            <h3 style={{ fontSize: '1.15rem', fontWeight: 600, marginBottom: '20px', color: 'var(--primary-navy)' }}>
              Checkpoints & Transit History
            </h3>

            {trackingData.history && trackingData.history.length > 0 ? (
              <div style={{ position: 'relative', paddingLeft: '32px' }}>
                <div style={{ position: 'absolute', left: '11px', top: '10px', bottom: '10px', width: '2px', backgroundColor: '#e2e8f0' }} />

                {trackingData.history.map((event, index) => (
                  <div key={event.id || index} style={{ position: 'relative', marginBottom: '24px' }}>
                    <div style={{
                      position: 'absolute',
                      left: '-32px',
                      top: '2px',
                      width: '24px',
                      height: '24px',
                      borderRadius: '50%',
                      backgroundColor: index === trackingData.history.length - 1 ? 'var(--accent-blue)' : '#94a3b8',
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      color: 'white'
                    }}>
                      <div style={{ width: '8px', height: '8px', borderRadius: '50%', backgroundColor: 'white' }} />
                    </div>

                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '8px' }}>
                      <div>
                        <div style={{ fontWeight: 600, fontSize: '0.95rem', color: 'var(--primary-navy)' }}>
                          {event.checkpoint || event.currentLocation}
                        </div>
                        <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginTop: '2px' }}>
                          {event.description}
                        </div>
                        <div style={{ fontSize: '0.8rem', color: '#94a3b8', marginTop: '2px' }}>
                          Coordinates: {event.latitude?.toFixed(4)}° N, {event.longitude?.toFixed(4)}° E
                        </div>
                      </div>

                      <div style={{ textAlign: 'right' }}>
                        <span className={`badge badge-${event.shipmentStatus.toLowerCase()}`} style={{ fontSize: '0.72rem' }}>
                          {event.shipmentStatus.replace(/_/g, ' ')}
                        </span>
                        <div style={{ fontSize: '0.8rem', color: '#94a3b8', marginTop: '4px' }}>
                          {new Date(event.eventTime).toLocaleString()}
                        </div>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <div style={{ textAlign: 'center', padding: '30px', color: 'var(--text-muted)' }}>
                No historical events logged yet.
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
};

export default TrackShipmentPage;
