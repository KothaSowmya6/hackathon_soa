import React, { useState, useEffect } from 'react';
import api from '../api/axios';
import { Shield, Package, Users, Activity, RefreshCw, AlertCircle, ExternalLink, Bell, Server, Check, XCircle } from 'lucide-react';
import { Link } from 'react-router-dom';
import { getErrorMessage } from '../utils/errorHandler';

const AdminDashboard = () => {
  const [shipments, setShipments] = useState([]);
  const [users, setUsers] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [servicesData, setServicesData] = useState({ upCount: 0, totalCount: 6, services: [] });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [activeTab, setActiveTab] = useState('shipments'); // 'shipments' | 'users' | 'notifications' | 'services'
  const [updatingId, setUpdatingId] = useState(null);
  const [statusSelect, setStatusSelect] = useState('IN_TRANSIT');

  const fetchData = async () => {
    setLoading(true);
    setError('');
    try {
      const [shipRes, userRes, notifRes, svcRes] = await Promise.allSettled([
        api.get('/shipments'),
        api.get('/auth/users'),
        api.get('/notifications'),
        api.get('/system/services')
      ]);

      if (shipRes.status === 'fulfilled') setShipments(shipRes.value.data);
      else setError(getErrorMessage(shipRes.reason, 'Failed to load shipments.'));

      if (userRes.status === 'fulfilled') setUsers(userRes.value.data);
      if (notifRes.status === 'fulfilled') setNotifications(notifRes.value.data);
      if (svcRes.status === 'fulfilled') setServicesData(svcRes.value.data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, []);

  const handleUpdateStatus = async (id) => {
    try {
      await api.put(`/shipments/${id}/status`, {
        status: statusSelect,
        description: 'Status manually updated by System Admin'
      });
      setUpdatingId(null);
      await fetchData();
      window.dispatchEvent(new Event('notifications-updated'));
    } catch (err) {
      alert('Failed to update status: ' + getErrorMessage(err));
    }
  };

  const handleCancelShipment = async (shipment) => {
    if (!window.confirm(`Cancel shipment ${shipment.trackingNumber}?`)) return;
    try {
      await api.put(`/shipments/${shipment.id}/cancel`);
      await fetchData();
      window.dispatchEvent(new Event('notifications-updated'));
    } catch (err) {
      alert('Failed to cancel shipment: ' + getErrorMessage(err));
    }
  };

  const handleMarkNotifRead = async (id) => {
    try {
      await api.put(`/notifications/${id}/read`);
      setNotifications((prev) => prev.map((n) => (n.id === id ? { ...n, isRead: true, read: true } : n)));
      window.dispatchEvent(new Event('notifications-updated'));
    } catch (err) {
      alert(getErrorMessage(err, 'Failed to mark notification read.'));
    }
  };

  return (
    <div className="container" style={{ padding: '36px 20px', flex: 1 }}>
      {/* Header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '28px', flexWrap: 'wrap', gap: '16px' }}>
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '8px', color: '#f59e0b', fontWeight: 600, fontSize: '0.9rem', marginBottom: '4px' }}>
            <Shield size={18} /> Central Administration Console
          </div>
          <h1 style={{ fontSize: '1.8rem', fontWeight: 800, color: 'var(--primary-navy)' }}>
            System Master Management
          </h1>
        </div>

        <button onClick={fetchData} className="btn-secondary" style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
          <RefreshCw size={16} /> Refresh All
        </button>
      </div>

      {error && (
        <div style={{ background: '#fee2e2', color: '#b91c1c', padding: '14px', borderRadius: '8px', marginBottom: '20px', display: 'flex', alignItems: 'center', gap: '8px' }}>
          <AlertCircle size={20} />
          <span>{error}</span>
        </div>
      )}

      {/* Metrics Row */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '20px', marginBottom: '28px' }}>
        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: '14px' }}>
          <div style={{ background: '#dbeafe', color: 'var(--accent-blue)', padding: '12px', borderRadius: '10px' }}>
            <Package size={26} />
          </div>
          <div>
            <div style={{ fontSize: '1.6rem', fontWeight: 700 }}>{shipments.length}</div>
            <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>Total Logistics Orders</div>
          </div>
        </div>

        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: '14px' }}>
          <div style={{ background: '#fef3c7', color: '#d97706', padding: '12px', borderRadius: '10px' }}>
            <Users size={26} />
          </div>
          <div>
            <div style={{ fontSize: '1.6rem', fontWeight: 700 }}>{users.length}</div>
            <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>Registered Users</div>
          </div>
        </div>

        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: '14px' }}>
          <div style={{ background: '#e0e7ff', color: '#4f46e5', padding: '12px', borderRadius: '10px' }}>
            <Bell size={26} />
          </div>
          <div>
            <div style={{ fontSize: '1.6rem', fontWeight: 700, color: '#4f46e5' }}>{notifications.length}</div>
            <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>System Notifications</div>
          </div>
        </div>

        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: '14px' }}>
          <div style={{ background: '#dcfce7', color: '#16a34a', padding: '12px', borderRadius: '10px' }}>
            <Activity size={26} />
          </div>
          <div>
            <div style={{ fontSize: '1.6rem', fontWeight: 700, color: servicesData.upCount === servicesData.totalCount ? '#16a34a' : '#d97706' }}>
              {servicesData.upCount} / {servicesData.totalCount}
            </div>
            <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>Live Eureka Services</div>
          </div>
        </div>
      </div>

      {/* Tabs */}
      <div style={{ display: 'flex', gap: '10px', marginBottom: '20px', flexWrap: 'wrap' }}>
        {[
          { key: 'shipments', label: `All Shipments (${shipments.length})` },
          { key: 'users', label: `User Accounts (${users.length})` },
          { key: 'notifications', label: `Notifications (${notifications.length})` },
          { key: 'services', label: `Eureka Services (${servicesData.upCount}/${servicesData.totalCount})` }
        ].map((tab) => (
          <button
            key={tab.key}
            onClick={() => setActiveTab(tab.key)}
            style={{
              padding: '10px 18px',
              background: activeTab === tab.key ? 'var(--primary-navy)' : 'white',
              color: activeTab === tab.key ? 'white' : 'var(--text-dark)',
              border: '1px solid var(--border-color)',
              fontWeight: 600
            }}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="card" style={{ textAlign: 'center', padding: '40px', color: 'var(--text-muted)' }}>
          Loading administration data...
        </div>
      ) : (
        <>
          {/* Tab 1: Shipments */}
          {activeTab === 'shipments' && (
            <div className="card">
              <div className="table-responsive">
                <table>
                  <thead>
                    <tr>
                      <th>ID</th>
                      <th>TRACKING #</th>
                      <th>CUSTOMER ID</th>
                      <th>SENDER</th>
                      <th>RECEIVER</th>
                      <th>STATUS</th>
                      <th>MANAGEMENT ACTION</th>
                    </tr>
                  </thead>
                  <tbody>
                    {shipments.map((s) => (
                      <tr key={s.id}>
                        <td>#{s.id}</td>
                        <td>
                          <Link to={`/live/${s.trackingNumber}`} style={{ fontWeight: 600, color: 'var(--accent-blue)', display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                            {s.trackingNumber} <ExternalLink size={12} />
                          </Link>
                        </td>
                        <td>Customer #{s.customerId}</td>
                        <td>{s.senderName} ({s.senderAddress})</td>
                        <td>{s.receiverName} ({s.receiverAddress})</td>
                        <td>
                          <span className={`badge badge-${s.shipmentStatus.toLowerCase()}`}>
                            {s.shipmentStatus.replace(/_/g, ' ')}
                          </span>
                        </td>
                        <td>
                          {updatingId === s.id ? (
                            <div style={{ display: 'flex', gap: '6px', alignItems: 'center', flexWrap: 'wrap' }}>
                              <select value={statusSelect} onChange={(e) => setStatusSelect(e.target.value)} style={{ padding: '6px', fontSize: '0.8rem' }}>
                                <option value="BOOKED">BOOKED</option>
                                <option value="PICKED_UP">PICKED_UP</option>
                                <option value="IN_TRANSIT">IN_TRANSIT</option>
                                <option value="ARRIVED_AT_HUB">ARRIVED_AT_HUB</option>
                                <option value="OUT_FOR_DELIVERY">OUT_FOR_DELIVERY</option>
                                <option value="DELIVERED">DELIVERED</option>
                                <option value="CANCELLED">CANCELLED</option>
                              </select>
                              <button onClick={() => handleUpdateStatus(s.id)} className="btn-primary" style={{ padding: '6px 10px', fontSize: '0.75rem' }}>Save</button>
                              <button onClick={() => setUpdatingId(null)} className="btn-secondary" style={{ padding: '6px 10px', fontSize: '0.75rem' }}>Close</button>
                            </div>
                          ) : (
                            <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
                              <button onClick={() => { setUpdatingId(s.id); setStatusSelect(s.shipmentStatus); }} className="btn-secondary" style={{ padding: '6px 10px', fontSize: '0.78rem' }}>
                                Change Status
                              </button>
                              {s.shipmentStatus !== 'DELIVERED' && s.shipmentStatus !== 'CANCELLED' && (
                                <button
                                  onClick={() => handleCancelShipment(s)}
                                  style={{ padding: '6px 10px', fontSize: '0.78rem', background: '#fee2e2', color: '#b91c1c', border: 'none', borderRadius: '6px', cursor: 'pointer', display: 'inline-flex', alignItems: 'center', gap: '4px' }}
                                >
                                  <XCircle size={12} /> Cancel
                                </button>
                              )}
                            </div>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* Tab 2: Users */}
          {activeTab === 'users' && (
            <div className="card">
              <div className="table-responsive">
                <table>
                  <thead>
                    <tr>
                      <th>USER ID</th>
                      <th>FULL NAME</th>
                      <th>EMAIL</th>
                      <th>PHONE</th>
                      <th>ROLE</th>
                      <th>STATUS</th>
                      <th>JOINED DATE</th>
                    </tr>
                  </thead>
                  <tbody>
                    {users.map((u) => (
                      <tr key={u.id}>
                        <td>#{u.id}</td>
                        <td style={{ fontWeight: 600 }}>{u.name}</td>
                        <td>{u.email}</td>
                        <td>{u.phone || 'N/A'}</td>
                        <td>
                          <span className={`badge badge-${u.role.toLowerCase()}`}>
                            {u.role}
                          </span>
                        </td>
                        <td>
                          <span style={{ color: u.active ? '#16a34a' : '#dc2626', fontWeight: 600 }}>
                            {u.active ? '● Active' : '○ Inactive'}
                          </span>
                        </td>
                        <td>{u.createdAt ? new Date(u.createdAt).toLocaleDateString() : 'N/A'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* Tab 3: Notifications */}
          {activeTab === 'notifications' && (
            <div className="card">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
                <h3 style={{ fontSize: '1.05rem', fontWeight: 700, color: 'var(--primary-navy)' }}>All Notification Records</h3>
                <Link to="/notifications" className="btn-primary" style={{ padding: '8px 14px', fontSize: '0.82rem' }}>
                  Open Notification Center
                </Link>
              </div>
              <div className="table-responsive">
                <table>
                  <thead>
                    <tr>
                      <th>ID</th>
                      <th>CUSTOMER</th>
                      <th>TRACKING #</th>
                      <th>TYPE</th>
                      <th>MESSAGE</th>
                      <th>STATE</th>
                      <th>ACTION</th>
                    </tr>
                  </thead>
                  <tbody>
                    {notifications.map((n) => {
                      const isRead = Boolean(n.isRead ?? n.read);
                      return (
                        <tr key={n.id}>
                          <td>#{n.id}</td>
                          <td>#{n.customerId}</td>
                          <td style={{ fontWeight: 600 }}>{n.trackingNumber}</td>
                          <td><span className={`badge badge-${n.notificationType?.toLowerCase() || 'booked'}`}>{n.notificationType}</span></td>
                          <td>{n.message}</td>
                          <td>{isRead ? 'Read' : 'Unread'}</td>
                          <td>
                            {!isRead && (
                              <button onClick={() => handleMarkNotifRead(n.id)} className="btn-secondary" style={{ padding: '4px 10px', fontSize: '0.75rem', display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
                                <Check size={12} /> Read
                              </button>
                            )}
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* Tab 4: Services */}
          {activeTab === 'services' && (
            <div className="card">
              <div className="table-responsive">
                <table>
                  <thead>
                    <tr>
                      <th>SERVICE ID</th>
                      <th>NAME</th>
                      <th>PORT</th>
                      <th>ROUTE</th>
                      <th>INSTANCES</th>
                      <th>STATUS</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(servicesData.services || []).map((svc) => (
                      <tr key={svc.serviceId}>
                        <td><code>{svc.serviceId}</code></td>
                        <td style={{ fontWeight: 600 }}><Server size={14} style={{ verticalAlign: 'middle', marginRight: '6px' }} />{svc.displayName}</td>
                        <td>{svc.port}</td>
                        <td><code>{svc.route}</code></td>
                        <td>{svc.instanceCount} {svc.instances?.length ? `(${svc.instances.join(', ')})` : ''}</td>
                        <td>
                          <span style={{ color: svc.status === 'UP' ? '#16a34a' : '#dc2626', fontWeight: 700 }}>
                            ● {svc.status}
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
};

export default AdminDashboard;
