import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/axios';
import { Server, RefreshCw, CheckCircle2, AlertCircle, ArrowRight, Activity } from 'lucide-react';
import { getErrorMessage } from '../utils/errorHandler';

const SERVICE_LINKS = {
  'AUTH-SERVICE': { label: 'Login / Account', path: '/login' },
  'SHIPMENT-SERVICE': { label: 'Book Shipment', path: '/book' },
  'TRACKING-SERVICE': { label: 'Track Package', path: '/track' },
  'NOTIFICATION-SERVICE': { label: 'View Notifications', path: '/notifications' },
  'API-GATEWAY': { label: 'Explore Platform', path: '/' },
  'EUREKA-SERVER': { label: 'Admin Portal', path: '/admin' }
};

const ServicesStatusPage = () => {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchServices = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await api.get('/system/services');
      setData(res.data);
    } catch (err) {
      setError(getErrorMessage(err, 'Unable to reach API Gateway (/system/services).'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchServices();
  }, []);

  const services = data?.services || [];

  return (
    <div className="container" style={{ padding: '36px 20px', maxWidth: '1080px', flex: 1 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '28px', flexWrap: 'wrap', gap: '16px' }}>
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px', color: 'var(--accent-blue)', fontWeight: 600, fontSize: '0.9rem', marginBottom: '4px' }}>
            <Activity size={18} /> Live Eureka Service Registry
          </div>
          <h1 style={{ fontSize: '1.8rem', fontWeight: 800, color: 'var(--primary-navy)' }}>
            SwiftDispatch Microservices Status
          </h1>
          <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginTop: '4px' }}>
            Real-time health and Eureka discovery status of all backend microservices routed via API Gateway
          </p>
        </div>

        <button onClick={fetchServices} className="btn-secondary" style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
          <RefreshCw size={16} /> Refresh Registry
        </button>
      </div>

      {data && (
        <div className="card" style={{ marginBottom: '24px', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '12px', borderLeft: '5px solid var(--accent-blue)' }}>
          <div>
            <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)', textTransform: 'uppercase' }}>Cluster Availability</div>
            <div style={{ fontSize: '1.6rem', fontWeight: 800, color: data.upCount === data.totalCount ? '#16a34a' : '#d97706' }}>
              {data.upCount} / {data.totalCount} Services Operational
            </div>
          </div>
          <div style={{ fontSize: '0.88rem', color: '#475569' }}>
            Communication Mode: <strong>Direct REST + Eureka LoadBalancer</strong> (No RabbitMQ/SMTP required)
          </div>
        </div>
      )}

      {error && (
        <div style={{ background: '#fee2e2', border: '1px solid #fca5a5', color: '#b91c1c', padding: '14px', borderRadius: '8px', marginBottom: '20px', display: 'flex', alignItems: 'center', gap: '8px' }}>
          <AlertCircle size={20} />
          <span>{error}</span>
        </div>
      )}

      {loading ? (
        <div style={{ textAlign: 'center', padding: '50px', color: 'var(--text-muted)' }}>
          Querying Eureka Service Registry via API Gateway...
        </div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))', gap: '20px' }}>
          {services.map((svc) => {
            const isUp = svc.status === 'UP';
            const linkInfo = SERVICE_LINKS[svc.serviceId];
            return (
              <div
                key={svc.serviceId}
                className="card"
                style={{
                  display: 'flex',
                  flexDirection: 'column',
                  justifyContent: 'space-between',
                  gap: '14px',
                  borderTop: `4px solid ${isUp ? '#16a34a' : '#ef4444'}`
                }}
              >
                <div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '10px' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                      <Server size={18} color="var(--primary-navy)" />
                      <strong style={{ fontSize: '1.05rem', color: 'var(--primary-navy)' }}>{svc.displayName}</strong>
                    </div>
                    <span
                      style={{
                        display: 'inline-flex',
                        alignItems: 'center',
                        gap: '4px',
                        padding: '3px 10px',
                        borderRadius: '9999px',
                        fontSize: '0.75rem',
                        fontWeight: 700,
                        backgroundColor: isUp ? '#dcfce7' : '#fee2e2',
                        color: isUp ? '#15803d' : '#b91c1c'
                      }}
                    >
                      <CheckCircle2 size={12} /> {svc.status}
                    </span>
                  </div>

                  <div style={{ fontSize: '0.82rem', color: '#64748b', marginBottom: '8px' }}>
                    Service ID: <code>{svc.serviceId}</code> • Port: <code>{svc.port}</code> • Route: <code>{svc.route}</code>
                  </div>

                  <p style={{ fontSize: '0.88rem', color: '#334155', lineHeight: 1.5 }}>
                    {svc.description}
                  </p>
                </div>

                <div style={{ borderTop: '1px solid var(--border-color)', paddingTop: '12px', display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: '0.8rem' }}>
                  <span style={{ color: '#64748b' }}>
                    Instances: <strong>{svc.instanceCount}</strong>
                    {svc.instances?.length > 0 ? ` (${svc.instances.join(', ')})` : ''}
                  </span>
                  {linkInfo && (
                    <Link to={linkInfo.path} style={{ color: 'var(--accent-blue)', fontWeight: 600, display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                      {linkInfo.label} <ArrowRight size={13} />
                    </Link>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};

export default ServicesStatusPage;
