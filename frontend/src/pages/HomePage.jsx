import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Search, Truck, ShieldCheck, MapPin, Bell, Clock, ArrowRight, CheckCircle2 } from 'lucide-react';

const HomePage = () => {
  const [trackingNumber, setTrackingNumber] = useState('');
  const navigate = useNavigate();

  const handleTrack = (e) => {
    e.preventDefault();
    if (trackingNumber.trim()) {
      navigate(`/track/${trackingNumber.trim().toUpperCase()}`);
    }
  };

  return (
    <div>
      {/* Hero Section */}
      <section style={{
        background: 'linear-gradient(135deg, #0f172a 0%, #1e293b 100%)',
        color: 'white',
        padding: '80px 0 100px',
        position: 'relative'
      }}>
        <div className="container" style={{ textAlign: 'center', maxWidth: '840px' }}>
          <div style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: '8px',
            backgroundColor: 'rgba(37, 99, 235, 0.2)',
            border: '1px solid rgba(56, 189, 248, 0.3)',
            borderRadius: '9999px',
            padding: '6px 16px',
            fontSize: '0.85rem',
            color: 'var(--accent-light)',
            marginBottom: '20px'
          }}>
            <Truck size={16} /> Enterprise Microservices Logistics Platform
          </div>

          <h1 style={{ fontSize: '2.8rem', fontWeight: 800, lineHeight: 1.2, marginBottom: '20px' }}>
            Precision Logistics & Real-Time <span style={{ color: 'var(--accent-light)' }}>Package Tracking</span>
          </h1>

          <p style={{ fontSize: '1.1rem', color: '#94a3b8', lineHeight: 1.6, marginBottom: '40px' }}>
            Seamlessly book, manage, and trace your shipments across our intelligent distribution network with millisecond GPS telemetry and automated checkpoint alerts.
          </p>

          {/* Track Package Input Box */}
          <div style={{
            background: 'white',
            padding: '8px',
            borderRadius: '12px',
            boxShadow: '0 20px 25px -5px rgba(0, 0, 0, 0.3)',
            maxWidth: '620px',
            margin: '0 auto 20px'
          }}>
            <form onSubmit={handleTrack} style={{ display: 'flex', gap: '8px' }}>
              <div style={{ position: 'relative', flex: 1, display: 'flex', alignItems: 'center' }}>
                <Search size={20} style={{ position: 'absolute', left: '16px', color: '#94a3b8' }} />
                <input
                  type="text"
                  placeholder="Enter Tracking Number (e.g. SD7K29X4A1)..."
                  value={trackingNumber}
                  onChange={(e) => setTrackingNumber(e.target.value)}
                  style={{
                    border: 'none',
                    paddingLeft: '48px',
                    fontSize: '1rem',
                    color: 'var(--text-dark)',
                    boxShadow: 'none'
                  }}
                />
              </div>
              <button type="submit" className="btn-primary" style={{ display: 'flex', alignItems: 'center', gap: '8px', padding: '12px 24px', fontSize: '0.95rem' }}>
                Track Now <ArrowRight size={18} />
              </button>
            </form>
          </div>

          <div style={{ fontSize: '0.85rem', color: '#64748b' }}>
            Try sample tracking numbers from customer dashboard or test live GPS simulation route.
          </div>
        </div>
      </section>

      {/* Corridor Highlight Banner */}
      <div style={{ backgroundColor: 'var(--accent-blue)', color: 'white', padding: '12px 0', fontSize: '0.88rem' }}>
        <div className="container" style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', gap: '16px', flexWrap: 'wrap' }}>
          <span style={{ fontWeight: 600 }}>Active Demonstration Corridor:</span>
          <span>Vijayawada (Hub) → Guntur → Ongole → Markapur → Destination</span>
          <span style={{ background: 'rgba(255,255,255,0.2)', padding: '2px 8px', borderRadius: '4px', fontSize: '0.75rem' }}>LIVE GPS STREAMING</span>
        </div>
      </div>

      {/* Features Grid */}
      <section style={{ padding: '80px 0', backgroundColor: 'var(--bg-light)' }}>
        <div className="container">
          <div style={{ textAlign: 'center', maxWidth: '600px', margin: '0 auto 50px' }}>
            <h2 style={{ fontSize: '2rem', fontWeight: 700, marginBottom: '12px', color: 'var(--primary-navy)' }}>
              Built for Modern Freight Operations
            </h2>
            <p style={{ color: 'var(--text-muted)', lineHeight: 1.5 }}>
              Engineered on a decoupled Spring Cloud microservices architecture with Eureka discovery, Direct REST orchestration, and JWT security.
            </p>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: '24px' }}>
            <div className="card" style={{ borderTop: '4px solid var(--accent-blue)' }}>
              <div style={{ background: '#dbeafe', color: 'var(--accent-blue)', width: '48px', height: '48px', borderRadius: '10px', display: 'flex', alignItems: 'center', justifyContent: 'center', marginBottom: '16px' }}>
                <MapPin size={24} />
              </div>
              <h3 style={{ fontSize: '1.2rem', marginBottom: '10px' }}>Interactive Live Map</h3>
              <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', lineHeight: 1.6 }}>
                View current vehicle position on high-resolution OpenStreetMap with Leaflet, historical route checkpoints, and estimated time of arrival.
              </p>
            </div>

            <div className="card" style={{ borderTop: '4px solid #10b981' }}>
              <div style={{ background: '#dcfce7', color: '#10b981', width: '48px', height: '48px', borderRadius: '10px', display: 'flex', alignItems: 'center', justifyContent: 'center', marginBottom: '16px' }}>
                <Bell size={24} />
              </div>
              <h3 style={{ fontSize: '1.2rem', marginBottom: '10px' }}>Real-Time Dispatch Alerts</h3>
              <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', lineHeight: 1.6 }}>
                Automated notification triggers as packages pass checkpoints: Booked, Picked Up, In Transit, Arrived at Hub, and Out for Delivery.
              </p>
            </div>

            <div className="card" style={{ borderTop: '4px solid #f59e0b' }}>
              <div style={{ background: '#fef3c7', color: '#f59e0b', width: '48px', height: '48px', borderRadius: '10px', display: 'flex', alignItems: 'center', justifyContent: 'center', marginBottom: '16px' }}>
                <ShieldCheck size={24} />
              </div>
              <h3 style={{ fontSize: '1.2rem', marginBottom: '10px' }}>Role-Based Access</h3>
              <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', lineHeight: 1.6 }}>
                Customer data isolation prevents unauthorized access. Secure JWT authentication with BCrypt encryption and role-gated controls.
              </p>
            </div>

            <div className="card" style={{ borderTop: '4px solid #8b5cf6' }}>
              <div style={{ background: '#ede9fe', color: '#8b5cf6', width: '48px', height: '48px', borderRadius: '10px', display: 'flex', alignItems: 'center', justifyContent: 'center', marginBottom: '16px' }}>
                <Clock size={24} />
              </div>
              <h3 style={{ fontSize: '1.2rem', marginBottom: '10px' }}>High Availability</h3>
              <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', lineHeight: 1.6 }}>
                Eureka Service Discovery and Spring Cloud LoadBalancer dynamically distribute traffic across multiple tracking service instances.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* How it works */}
      <section style={{ padding: '60px 0 80px', backgroundColor: 'white' }}>
        <div className="container">
          <div style={{ textAlign: 'center', maxWidth: '600px', margin: '0 auto 40px' }}>
            <h2 style={{ fontSize: '1.8rem', fontWeight: 700, color: 'var(--primary-navy)' }}>
              How SwiftDispatch Works
            </h2>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '20px', textAlign: 'center' }}>
            <div>
              <div style={{ width: '40px', height: '40px', borderRadius: '50%', background: 'var(--accent-blue)', color: 'white', display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 12px', fontWeight: 700 }}>1</div>
              <h4 style={{ marginBottom: '6px' }}>Book Online</h4>
              <p style={{ color: 'var(--text-muted)', fontSize: '0.85rem' }}>Submit pickup, destination, and package specs.</p>
            </div>
            <div>
              <div style={{ width: '40px', height: '40px', borderRadius: '50%', background: 'var(--accent-blue)', color: 'white', display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 12px', fontWeight: 700 }}>2</div>
              <h4 style={{ marginBottom: '6px' }}>Auto-Provisioning</h4>
              <p style={{ color: 'var(--text-muted)', fontSize: '0.85rem' }}>Tracking and dispatch notification initialized via REST.</p>
            </div>
            <div>
              <div style={{ width: '40px', height: '40px', borderRadius: '50%', background: 'var(--accent-blue)', color: 'white', display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 12px', fontWeight: 700 }}>3</div>
              <h4 style={{ marginBottom: '6px' }}>GPS Telemetry</h4>
              <p style={{ color: 'var(--text-muted)', fontSize: '0.85rem' }}>Continuous checkpoint updates recorded.</p>
            </div>
            <div>
              <div style={{ width: '40px', height: '40px', borderRadius: '50%', background: 'var(--accent-blue)', color: 'white', display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 12px', fontWeight: 700 }}>4</div>
              <h4 style={{ marginBottom: '6px' }}>Safe Delivery</h4>
              <p style={{ color: 'var(--text-muted)', fontSize: '0.85rem' }}>Delivered with automated customer confirmation.</p>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
};

export default HomePage;
