import React, { useState, useEffect } from 'react';
import api from '../api/axios';
import { Truck, MapPin, Navigation, RefreshCw, AlertCircle, CheckCircle2 } from 'lucide-react';
import { Link } from 'react-router-dom';
import { getErrorMessage } from '../utils/errorHandler';

const DeliveryAgentDashboard = () => {
  const [shipments, setShipments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');
  const [selectedTracking, setSelectedTracking] = useState('');

  // Form states for location/status update
  const [locationName, setLocationName] = useState('Guntur Transit Facility');
  const [latitude, setLatitude] = useState('16.3067');
  const [longitude, setLongitude] = useState('80.4365');
  const [checkpoint, setCheckpoint] = useState('NH16 Highway Checkpoint');
  const [status, setStatus] = useState('IN_TRANSIT');
  const [description, setDescription] = useState('Vehicle en-route on schedule');
  const [updating, setUpdating] = useState(false);

  const fetchShipments = async () => {
    setLoading(true);
    try {
      const res = await api.get('/shipments');
      setShipments(res.data);
      if (res.data.length > 0 && !selectedTracking) {
        setSelectedTracking(res.data[0].trackingNumber);
      }
      setError('');
    } catch (err) {
      setError(getErrorMessage(err, 'Unable to load shipments list. Check microservice connection.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchShipments();
  }, []);

  const handleApplyPreset = (presetName, lat, lon, chk, stat) => {
    setLocationName(presetName);
    setLatitude(lat.toString());
    setLongitude(lon.toString());
    setCheckpoint(chk);
    setStatus(stat);
    setDescription(`Vehicle reached ${presetName}`);
  };

  const handleUpdateTelemetry = async (e) => {
    e.preventDefault();
    if (!selectedTracking) {
      setError('Please select a shipment to update.');
      return;
    }

    setUpdating(true);
    setError('');
    setFeedback('');
    try {
      await api.post(`/tracking/${selectedTracking}/location`, {
        location: locationName,
        latitude: parseFloat(latitude),
        longitude: parseFloat(longitude),
        checkpoint: checkpoint,
        status: status,
        description: description
      });

      setFeedback(`Telemetry updated for ${selectedTracking}. Tracking & customer notification saved.`);
      await fetchShipments();
      window.dispatchEvent(new Event('notifications-updated'));
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to update telemetry.'));
    } finally {
      setUpdating(false);
    }
  };

  const handleQuickStatusUpdate = async () => {
    if (!selectedTracking) return;
    setUpdating(true);
    setError('');
    setFeedback('');
    try {
      await api.put(`/tracking/${selectedTracking}/status`, {
        status: status,
        description: description
      });
      setFeedback(`Status updated to ${status} for ${selectedTracking}. Customer notification dispatched.`);
      await fetchShipments();
      window.dispatchEvent(new Event('notifications-updated'));
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to update shipment status.'));
    } finally {
      setUpdating(false);
    }
  };

  return (
    <div className="container" style={{ padding: '36px 20px', maxWidth: '1040px', flex: 1 }}>
      {/* Header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '28px', flexWrap: 'wrap', gap: '16px' }}>
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px', color: 'var(--accent-blue)', fontWeight: 600, fontSize: '0.9rem', marginBottom: '4px' }}>
            <Truck size={18} /> Field Operations
          </div>
          <h1 style={{ fontSize: '1.8rem', fontWeight: 800, color: 'var(--primary-navy)' }}>
            Delivery Agent Console
          </h1>
        </div>

        <button onClick={fetchShipments} className="btn-secondary" style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
          <RefreshCw size={16} /> Refresh Active Orders
        </button>
      </div>

      {error && (
        <div style={{ background: '#fee2e2', color: '#b91c1c', padding: '14px', borderRadius: '8px', marginBottom: '20px', display: 'flex', alignItems: 'center', gap: '8px' }}>
          <AlertCircle size={20} />
          <span>{error}</span>
        </div>
      )}

      {feedback && (
        <div style={{ background: '#dcfce7', color: '#15803d', padding: '14px', borderRadius: '8px', marginBottom: '20px', display: 'flex', alignItems: 'center', gap: '8px' }}>
          <CheckCircle2 size={20} />
          <span>{feedback}</span>
        </div>
      )}

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))', gap: '24px' }}>
        {/* Left Column: Update Telemetry Form */}
        <div className="card">
          <h3 style={{ fontSize: '1.15rem', fontWeight: 600, marginBottom: '16px', color: 'var(--primary-navy)', display: 'flex', alignItems: 'center', gap: '8px' }}>
            <Navigation size={18} color="var(--accent-blue)" /> Transmit Location & Status
          </h3>

          <div style={{ marginBottom: '16px' }}>
            <div style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--text-muted)', marginBottom: '8px' }}>
              QUICK WAYPOINTS (ANDHRA PRADESH CORRIDOR):
            </div>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px' }}>
              <button type="button" onClick={() => handleApplyPreset('Vijayawada Hub', 16.5062, 80.6480, 'Vijayawada Hub', 'PICKED_UP')} className="btn-secondary" style={{ fontSize: '0.75rem', padding: '4px 8px' }}>
                Vijayawada
              </button>
              <button type="button" onClick={() => handleApplyPreset('Guntur Transit', 16.3067, 80.4365, 'Guntur Toll', 'IN_TRANSIT')} className="btn-secondary" style={{ fontSize: '0.75rem', padding: '4px 8px' }}>
                Guntur
              </button>
              <button type="button" onClick={() => handleApplyPreset('Ongole Center', 15.5057, 80.0499, 'Ongole Sorting', 'ARRIVED_AT_HUB')} className="btn-secondary" style={{ fontSize: '0.75rem', padding: '4px 8px' }}>
                Ongole
              </button>
              <button type="button" onClick={() => handleApplyPreset('Markapur Facility', 15.7350, 79.2710, 'Markapur Hub', 'OUT_FOR_DELIVERY')} className="btn-secondary" style={{ fontSize: '0.75rem', padding: '4px 8px' }}>
                Markapur
              </button>
              <button type="button" onClick={() => handleApplyPreset('Customer Destination', 15.7400, 79.2800, 'Customer Residence', 'DELIVERED')} className="btn-secondary" style={{ fontSize: '0.75rem', padding: '4px 8px', background: '#dcfce7', color: '#16a34a' }}>
                Delivered
              </button>
            </div>
          </div>

          <form onSubmit={handleUpdateTelemetry} style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
            <div>
              <label style={{ display: 'block', fontSize: '0.82rem', fontWeight: 600, marginBottom: '4px' }}>Target Tracking #</label>
              <select value={selectedTracking} onChange={(e) => setSelectedTracking(e.target.value)}>
                {shipments.map((s) => (
                  <option key={s.id} value={s.trackingNumber}>
                    {s.trackingNumber} - {s.receiverName} ({s.shipmentStatus})
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label style={{ display: 'block', fontSize: '0.82rem', fontWeight: 600, marginBottom: '4px' }}>Location Name</label>
              <input type="text" required value={locationName} onChange={(e) => setLocationName(e.target.value)} />
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
              <div>
                <label style={{ display: 'block', fontSize: '0.82rem', fontWeight: 600, marginBottom: '4px' }}>Latitude</label>
                <input type="number" step="0.0001" required value={latitude} onChange={(e) => setLatitude(e.target.value)} />
              </div>
              <div>
                <label style={{ display: 'block', fontSize: '0.82rem', fontWeight: 600, marginBottom: '4px' }}>Longitude</label>
                <input type="number" step="0.0001" required value={longitude} onChange={(e) => setLongitude(e.target.value)} />
              </div>
            </div>

            <div>
              <label style={{ display: 'block', fontSize: '0.82rem', fontWeight: 600, marginBottom: '4px' }}>Checkpoint Identifier</label>
              <input type="text" value={checkpoint} onChange={(e) => setCheckpoint(e.target.value)} />
            </div>

            <div>
              <label style={{ display: 'block', fontSize: '0.82rem', fontWeight: 600, marginBottom: '4px' }}>Status Transition</label>
              <select value={status} onChange={(e) => setStatus(e.target.value)}>
                <option value="PICKED_UP">PICKED_UP</option>
                <option value="IN_TRANSIT">IN_TRANSIT</option>
                <option value="ARRIVED_AT_HUB">ARRIVED_AT_HUB</option>
                <option value="OUT_FOR_DELIVERY">OUT_FOR_DELIVERY</option>
                <option value="DELIVERED">DELIVERED</option>
                <option value="FAILED_DELIVERY">FAILED_DELIVERY</option>
              </select>
            </div>

            <div>
              <label style={{ display: 'block', fontSize: '0.82rem', fontWeight: 600, marginBottom: '4px' }}>Event Log / Description</label>
              <input type="text" value={description} onChange={(e) => setDescription(e.target.value)} />
            </div>

            <div style={{ display: 'flex', gap: '10px', marginTop: '6px' }}>
              <button
                type="submit"
                disabled={updating}
                className="btn-primary"
                style={{ flex: 1, padding: '12px', fontWeight: 600 }}
              >
                {updating ? 'Updating...' : 'Broadcast GPS Checkpoint'}
              </button>
              <button
                type="button"
                onClick={handleQuickStatusUpdate}
                disabled={updating || !selectedTracking}
                className="btn-secondary"
                style={{ padding: '12px', fontWeight: 600 }}
              >
                Status Only
              </button>
            </div>
          </form>
        </div>

        {/* Right Column: Assigned Shipments List */}
        <div className="card">
          <h3 style={{ fontSize: '1.15rem', fontWeight: 600, marginBottom: '16px', color: 'var(--primary-navy)', display: 'flex', alignItems: 'center', gap: '8px' }}>
            <MapPin size={18} color="#16a34a" /> Active Shipments ({shipments.length})
          </h3>

          {loading ? (
            <div style={{ textAlign: 'center', padding: '40px', color: 'var(--text-muted)' }}>Loading orders...</div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '12px', maxHeight: '580px', overflowY: 'auto' }}>
              {shipments.map((s) => (
                <div
                  key={s.id}
                  onClick={() => setSelectedTracking(s.trackingNumber)}
                  style={{
                    border: selectedTracking === s.trackingNumber ? '2px solid var(--accent-blue)' : '1px solid var(--border-color)',
                    borderRadius: '10px',
                    padding: '14px',
                    cursor: 'pointer',
                    backgroundColor: selectedTracking === s.trackingNumber ? '#f0f9ff' : 'white'
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '6px' }}>
                    <span style={{ fontWeight: 700, color: 'var(--primary-navy)' }}>{s.trackingNumber}</span>
                    <span className={`badge badge-${s.shipmentStatus.toLowerCase()}`}>{s.shipmentStatus}</span>
                  </div>
                  <div style={{ fontSize: '0.82rem', color: '#475569' }}>
                    <strong>Destination:</strong> {s.receiverAddress}
                  </div>
                  <div style={{ fontSize: '0.8rem', color: '#94a3b8', marginTop: '4px', display: 'flex', justifyContent: 'space-between' }}>
                    <span>Weight: {s.packageWeight} kg</span>
                    <div style={{ display: 'flex', gap: '10px' }}>
                      <Link to={`/track/${s.trackingNumber}`} style={{ color: '#475569', fontWeight: 600 }}>
                        Timeline
                      </Link>
                      <Link to={`/live/${s.trackingNumber}`} style={{ color: 'var(--accent-blue)', fontWeight: 600 }}>
                        Live Map ↗
                      </Link>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default DeliveryAgentDashboard;
