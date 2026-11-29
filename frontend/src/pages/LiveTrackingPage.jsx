import React, { useState, useEffect, useRef } from 'react';
import { useParams, Link } from 'react-router-dom';
import { MapContainer, TileLayer, Marker, Popup, Polyline, useMap } from 'react-leaflet';
import L from 'leaflet';
import api from '../api/axios';
import { Truck, MapPin, RefreshCw, Play, Navigation, AlertCircle, ArrowLeft } from 'lucide-react';

// Custom Map Marker Icons using SVG Data URIs
const createCustomIcon = (color, label) => {
  return L.divIcon({
    className: 'custom-map-marker',
    html: `
      <div style="
        background-color: ${color};
        color: white;
        padding: 6px 10px;
        border-radius: 20px;
        font-weight: 700;
        font-size: 11px;
        border: 2px solid white;
        box-shadow: 0 4px 6px rgba(0,0,0,0.3);
        display: flex;
        align-items: center;
        gap: 4px;
        white-space: nowrap;
      ">
        <span>📍 ${label}</span>
      </div>
    `,
    iconSize: [100, 30],
    iconAnchor: [50, 15]
  });
};

const vehicleIcon = L.divIcon({
  className: 'custom-vehicle-marker',
  html: `
    <div style="
      background-color: #2563eb;
      color: white;
      padding: 8px 12px;
      border-radius: 9999px;
      font-weight: bold;
      font-size: 12px;
      border: 3px solid white;
      box-shadow: 0 4px 10px rgba(37,99,235,0.5);
      display: flex;
      align-items: center;
      gap: 6px;
      white-space: nowrap;
    ">
      🚚 LIVE VEHICLE
    </div>
  `,
  iconSize: [120, 34],
  iconAnchor: [60, 17]
});

// Component to dynamically re-center map on vehicle movement
const ChangeView = ({ center, zoom }) => {
  const map = useMap();
  useEffect(() => {
    if (center) {
      map.setView(center, zoom);
    }
  }, [center, zoom, map]);
  return null;
};

const LiveTrackingPage = () => {
  const { trackingNumber } = useParams();
  const [trackingData, setTrackingData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [autoPoll, setAutoPoll] = useState(true);
  const [simulating, setSimulating] = useState(false);

  const fetchTracking = async () => {
    if (!trackingNumber) return;
    try {
      const res = await api.get(`/tracking/${trackingNumber}`);
      setTrackingData(res.data);
      setError('');
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to fetch live GPS telemetry.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchTracking();
  }, [trackingNumber]);

  // Polling every 3 seconds for real-time tracking
  useEffect(() => {
    let interval = null;
    if (autoPoll) {
      interval = setInterval(() => {
        fetchTracking();
      }, 3000);
    }
    return () => {
      if (interval) clearInterval(interval);
    };
  }, [autoPoll, trackingNumber]);

  const handleStartSimulation = async () => {
    setSimulating(true);
    try {
      await api.post(`/tracking/${trackingNumber}/simulate`);
      alert('GPS simulation initiated! The vehicle will progress along Vijayawada -> Guntur -> Ongole -> Markapur.');
    } catch (err) {
      alert('Failed to trigger simulation: ' + (err.response?.data?.message || err.message));
    } finally {
      setSimulating(false);
    }
  };

  // Build route polyline coordinates from history
  const routeCoordinates = trackingData?.history?.map(e => [e.latitude, e.longitude]) || [];
  const currentPos = trackingData ? [trackingData.latitude, trackingData.longitude] : [16.5062, 80.6480];

  return (
    <div className="container" style={{ padding: '32px 20px', flex: 1 }}>
      {/* Top Header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px', flexWrap: 'wrap', gap: '16px' }}>
        <div>
          <Link to={`/track/${trackingNumber}`} style={{ display: 'inline-flex', alignItems: 'center', gap: '6px', color: 'var(--accent-blue)', fontSize: '0.88rem', fontWeight: 600, marginBottom: '6px' }}>
            <ArrowLeft size={16} /> Back to Timeline View
          </Link>
          <h1 style={{ fontSize: '1.8rem', fontWeight: 800, color: 'var(--primary-navy)' }}>
            Live GPS Telemetry: {trackingNumber}
          </h1>
        </div>

        <div style={{ display: 'flex', gap: '10px', alignItems: 'center' }}>
          <button
            onClick={() => setAutoPoll(!autoPoll)}
            className="btn-secondary"
            style={{ display: 'flex', alignItems: 'center', gap: '6px', fontSize: '0.85rem' }}
          >
            <RefreshCw size={14} className={autoPoll ? 'spin' : ''} />
            {autoPoll ? 'Auto-Polling: ON (3s)' : 'Auto-Polling: OFF'}
          </button>
          <button
            onClick={handleStartSimulation}
            disabled={simulating}
            className="btn-primary"
            style={{ display: 'flex', alignItems: 'center', gap: '6px', fontSize: '0.85rem' }}
          >
            <Play size={14} /> Start Route Simulation
          </button>
        </div>
      </div>

      {error && (
        <div style={{ background: '#fee2e2', color: '#b91c1c', padding: '14px', borderRadius: '8px', marginBottom: '20px', display: 'flex', alignItems: 'center', gap: '8px' }}>
          <AlertCircle size={20} />
          <span>{error}</span>
        </div>
      )}

      {loading ? (
        <div style={{ textAlign: 'center', padding: '60px', color: 'var(--text-muted)' }}>
          Connecting to live GPS transponder...
        </div>
      ) : trackingData ? (
        <div style={{ display: 'grid', gridTemplateColumns: '1fr', gap: '20px' }}>
          {/* Map Container */}
          <div className="card" style={{ padding: '0', overflow: 'hidden', position: 'relative' }}>
            <MapContainer
              center={currentPos}
              zoom={10}
              scrollWheelZoom={true}
              style={{ height: '520px', width: '100%' }}
            >
              <ChangeView center={currentPos} zoom={10} />
              <TileLayer
                attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
                url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
              />

              {/* History Route Polyline */}
              {routeCoordinates.length > 1 && (
                <Polyline
                  positions={routeCoordinates}
                  color="#2563eb"
                  weight={5}
                  opacity={0.7}
                  dashArray="5, 10"
                />
              )}

              {/* History Checkpoint Markers */}
              {trackingData.history && trackingData.history.map((event, idx) => (
                <Marker
                  key={event.id || idx}
                  position={[event.latitude, event.longitude]}
                  icon={createCustomIcon('#475569', event.checkpoint || event.currentLocation)}
                >
                  <Popup>
                    <div style={{ lineHeight: 1.4 }}>
                      <strong>{event.checkpoint || event.currentLocation}</strong><br />
                      Status: <span className={`badge badge-${event.shipmentStatus.toLowerCase()}`}>{event.shipmentStatus}</span><br />
                      Time: {new Date(event.eventTime).toLocaleTimeString()}
                    </div>
                  </Popup>
                </Marker>
              ))}

              {/* Current Live Vehicle Marker */}
              <Marker position={currentPos} icon={vehicleIcon}>
                <Popup>
                  <div style={{ lineHeight: 1.5 }}>
                    <strong style={{ color: 'var(--accent-blue)', fontSize: '14px' }}>Active Courier Vehicle</strong><br />
                    Location: <strong>{trackingData.currentLocation}</strong><br />
                    Checkpoint: {trackingData.checkpoint}<br />
                    Status: <span className={`badge badge-${trackingData.shipmentStatus.toLowerCase()}`}>{trackingData.shipmentStatus}</span><br />
                    Telemetry: {currentPos[0].toFixed(4)}° N, {currentPos[1].toFixed(4)}° E<br />
                    Last Updated: {new Date(trackingData.lastUpdated).toLocaleTimeString()}
                  </div>
                </Popup>
              </Marker>
            </MapContainer>
          </div>

          {/* Telemetry Status Bar */}
          <div className="card" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '20px', alignItems: 'center' }}>
            <div>
              <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>CURRENT STATUS</div>
              <span className={`badge badge-${trackingData.shipmentStatus.toLowerCase()}`} style={{ fontSize: '0.9rem', marginTop: '4px' }}>
                {trackingData.shipmentStatus.replace(/_/g, ' ')}
              </span>
            </div>

            <div>
              <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>CURRENT POSITION</div>
              <div style={{ fontWeight: 600, marginTop: '4px' }}>{trackingData.currentLocation}</div>
              <div style={{ fontSize: '0.78rem', color: '#64748b' }}>
                {trackingData.latitude.toFixed(4)}° N, {trackingData.longitude.toFixed(4)}° E
              </div>
            </div>

            <div>
              <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>LAST ACTIVE CHECKPOINT</div>
              <div style={{ fontWeight: 600, marginTop: '4px' }}>{trackingData.checkpoint || 'Corridor En-Route'}</div>
              <div style={{ fontSize: '0.78rem', color: '#64748b' }}>{trackingData.description}</div>
            </div>

            <div>
              <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>TELEMETRY TIME</div>
              <div style={{ fontWeight: 600, marginTop: '4px' }}>{new Date(trackingData.lastUpdated).toLocaleTimeString()}</div>
              <div style={{ fontSize: '0.78rem', color: '#16a34a' }}>● Live Stream Active</div>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
};

export default LiveTrackingPage;
