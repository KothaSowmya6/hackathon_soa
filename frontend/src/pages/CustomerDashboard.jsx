import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import api from '../api/axios';
import { Package, Truck, CheckCircle2, Clock, Plus, ExternalLink, RefreshCw, Bell, XCircle, Edit3, X } from 'lucide-react';
import { getErrorMessage } from '../utils/errorHandler';

const CustomerDashboard = () => {
  const { user } = useAuth();
  const [shipments, setShipments] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [editingShipment, setEditingShipment] = useState(null);
  const [savingEdit, setSavingEdit] = useState(false);

  const fetchData = async () => {
    if (!user?.id) return;
    setLoading(true);
    try {
      const [shipRes, notifRes] = await Promise.allSettled([
        api.get(`/shipments/customer/${user.id}`),
        api.get(`/notifications/customer/${user.id}`)
      ]);

      if (shipRes.status === 'fulfilled') {
        setShipments(Array.isArray(shipRes.value.data) ? shipRes.value.data : []);
        setError('');
      } else {
        setError(getErrorMessage(shipRes.reason, 'Failed to fetch shipments. Ensure microservices are running.'));
      }

      if (notifRes.status === 'fulfilled') {
        setNotifications(Array.isArray(notifRes.value.data) ? notifRes.value.data : []);
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, [user?.id]);

  const handleCancelShipment = async (shipment) => {
    if (!window.confirm(`Cancel shipment ${shipment.trackingNumber}?`)) return;
    try {
      await api.put(`/shipments/${shipment.id}/cancel`);
      await fetchData();
      window.dispatchEvent(new Event('notifications-updated'));
    } catch (err) {
      alert(getErrorMessage(err, 'Failed to cancel shipment.'));
    }
  };

  const handleSaveEdit = async (e) => {
    e.preventDefault();
    if (!editingShipment) return;
    setSavingEdit(true);
    try {
      await api.put(`/shipments/${editingShipment.id}`, {
        senderName: editingShipment.senderName,
        senderAddress: editingShipment.senderAddress,
        senderPhone: editingShipment.senderPhone,
        receiverName: editingShipment.receiverName,
        receiverAddress: editingShipment.receiverAddress,
        receiverPhone: editingShipment.receiverPhone,
        packageDescription: editingShipment.packageDescription,
        packageWeight: parseFloat(editingShipment.packageWeight)
      });
      setEditingShipment(null);
      await fetchData();
    } catch (err) {
      alert(getErrorMessage(err, 'Failed to update shipment.'));
    } finally {
      setSavingEdit(false);
    }
  };

  const handleMarkNotifRead = async (id) => {
    try {
      await api.put(`/notifications/${id}/read`);
      setNotifications((prev) => prev.map((n) => (n.id === id ? { ...n, isRead: true, read: true } : n)));
      window.dispatchEvent(new Event('notifications-updated'));
    } catch (err) {
      console.error('Failed to mark notification read', err);
    }
  };

  const total = shipments.length;
  const inTransit = shipments.filter((s) => ['PICKED_UP', 'IN_TRANSIT', 'ARRIVED_AT_HUB', 'OUT_FOR_DELIVERY'].includes(s.shipmentStatus)).length;
  const delivered = shipments.filter((s) => s.shipmentStatus === 'DELIVERED').length;
  const booked = shipments.filter((s) => s.shipmentStatus === 'BOOKED').length;
  const unreadNotifs = notifications.filter((n) => !(n.isRead ?? n.read));

  return (
    <div className="container" style={{ padding: '36px 20px', flex: 1 }}>
      {/* Header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '28px', flexWrap: 'wrap', gap: '16px' }}>
        <div>
          <h1 style={{ fontSize: '1.8rem', fontWeight: 700, color: 'var(--primary-navy)' }}>
            Welcome, {user?.name || 'Customer'}
          </h1>
          <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginTop: '4px' }}>
            Track and manage your outgoing dispatches and live notifications
          </p>
        </div>

        <div style={{ display: 'flex', gap: '12px', flexWrap: 'wrap' }}>
          <button onClick={fetchData} className="btn-secondary" style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
            <RefreshCw size={16} /> Refresh
          </button>
          <Link to="/notifications" className="btn-secondary" style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
            <Bell size={16} /> Alerts ({unreadNotifs.length})
          </Link>
          <Link to="/book" className="btn-primary" style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
            <Plus size={18} /> Book Shipment
          </Link>
        </div>
      </div>

      {/* Metrics Row */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '20px', marginBottom: '32px' }}>
        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: '16px' }}>
          <div style={{ background: '#dbeafe', color: 'var(--accent-blue)', padding: '12px', borderRadius: '10px' }}>
            <Package size={28} />
          </div>
          <div>
            <div style={{ fontSize: '1.8rem', fontWeight: 700, color: 'var(--primary-navy)' }}>{total}</div>
            <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>Total Shipments</div>
          </div>
        </div>

        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: '16px' }}>
          <div style={{ background: '#e0e7ff', color: '#4f46e5', padding: '12px', borderRadius: '10px' }}>
            <Truck size={28} />
          </div>
          <div>
            <div style={{ fontSize: '1.8rem', fontWeight: 700, color: '#4f46e5' }}>{inTransit}</div>
            <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>In Transit</div>
          </div>
        </div>

        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: '16px' }}>
          <div style={{ background: '#dcfce7', color: '#16a34a', padding: '12px', borderRadius: '10px' }}>
            <CheckCircle2 size={28} />
          </div>
          <div>
            <div style={{ fontSize: '1.8rem', fontWeight: 700, color: '#16a34a' }}>{delivered}</div>
            <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>Delivered</div>
          </div>
        </div>

        <div className="card" style={{ display: 'flex', alignItems: 'center', gap: '16px' }}>
          <div style={{ background: '#fef3c7', color: '#d97706', padding: '12px', borderRadius: '10px' }}>
            <Clock size={28} />
          </div>
          <div>
            <div style={{ fontSize: '1.8rem', fontWeight: 700, color: '#d97706' }}>{booked}</div>
            <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>Booked / Pending</div>
          </div>
        </div>
      </div>

      {/* Shipments List Card */}
      <div className="card" style={{ marginBottom: '28px' }}>
        <h3 style={{ fontSize: '1.15rem', fontWeight: 600, marginBottom: '18px', color: 'var(--primary-navy)' }}>
          Your Shipments History
        </h3>

        {error && (
          <div style={{ background: '#fee2e2', color: '#b91c1c', padding: '12px', borderRadius: '8px', marginBottom: '16px', fontSize: '0.9rem' }}>
            {error}
          </div>
        )}

        {loading ? (
          <div style={{ textAlign: 'center', padding: '40px', color: 'var(--text-muted)' }}>
            Loading your shipments...
          </div>
        ) : shipments.length === 0 ? (
          <div style={{ textAlign: 'center', padding: '50px 20px', color: 'var(--text-muted)' }}>
            <Package size={48} style={{ margin: '0 auto 12px', color: '#cbd5e1' }} />
            <h4>No shipments booked yet</h4>
            <p style={{ fontSize: '0.9rem', marginTop: '4px' }}>Click "Book Shipment" above to initiate your first dispatch.</p>
          </div>
        ) : (
          <div className="table-responsive">
            <table>
              <thead>
                <tr>
                  <th>TRACKING NUMBER</th>
                  <th>RECEIVER</th>
                  <th>DESTINATION</th>
                  <th>STATUS</th>
                  <th>BOOKED DATE</th>
                  <th>ESTIMATED DELIVERY</th>
                  <th>ACTIONS</th>
                </tr>
              </thead>
              <tbody>
                {shipments.map((s) => (
                  <tr key={s.id}>
                    <td>
                      <span style={{ fontWeight: 600, color: 'var(--accent-blue)' }}>{s.trackingNumber}</span>
                    </td>
                    <td>
                      <div style={{ fontWeight: 500 }}>{s.receiverName}</div>
                      <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>{s.receiverPhone}</div>
                    </td>
                    <td style={{ maxWidth: '200px', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                      {s.receiverAddress}
                    </td>
                    <td>
                      <span className={`badge badge-${s.shipmentStatus.toLowerCase()}`}>
                        {s.shipmentStatus.replace(/_/g, ' ')}
                      </span>
                    </td>
                    <td>{new Date(s.shipmentDate || s.createdAt).toLocaleDateString()}</td>
                    <td>{s.expectedDeliveryDate ? new Date(s.expectedDeliveryDate).toLocaleDateString() : 'N/A'}</td>
                    <td>
                      <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
                        <Link
                          to={`/track/${s.trackingNumber}`}
                          className="btn-secondary"
                          style={{ padding: '6px 10px', fontSize: '0.78rem', display: 'inline-flex', alignItems: 'center', gap: '4px' }}
                        >
                          Timeline
                        </Link>
                        <Link
                          to={`/live/${s.trackingNumber}`}
                          className="btn-primary"
                          style={{ padding: '6px 10px', fontSize: '0.78rem', display: 'inline-flex', alignItems: 'center', gap: '4px' }}
                        >
                          Map <ExternalLink size={12} />
                        </Link>
                        {s.shipmentStatus === 'BOOKED' && (
                          <>
                            <button
                              onClick={() => setEditingShipment({ ...s })}
                              className="btn-secondary"
                              title="Edit Shipment"
                              style={{ padding: '6px 8px', fontSize: '0.78rem', display: 'inline-flex', alignItems: 'center', gap: '3px' }}
                            >
                              <Edit3 size={12} /> Edit
                            </button>
                            <button
                              onClick={() => handleCancelShipment(s)}
                              style={{ padding: '6px 8px', fontSize: '0.78rem', background: '#fee2e2', color: '#b91c1c', border: 'none', borderRadius: '6px', display: 'inline-flex', alignItems: 'center', gap: '3px', cursor: 'pointer' }}
                            >
                              <XCircle size={12} /> Cancel
                            </button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Recent Notifications Panel */}
      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '14px' }}>
          <h3 style={{ fontSize: '1.15rem', fontWeight: 600, color: 'var(--primary-navy)', display: 'flex', alignItems: 'center', gap: '8px' }}>
            <Bell size={18} color="var(--accent-blue)" /> Recent Dispatch Alerts
          </h3>
          <Link to="/notifications" style={{ fontSize: '0.85rem', color: 'var(--accent-blue)', fontWeight: 600 }}>
            Open Alert Center →
          </Link>
        </div>

        {notifications.length === 0 ? (
          <p style={{ fontSize: '0.9rem', color: 'var(--text-muted)' }}>No dispatch notifications yet.</p>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            {notifications.slice(0, 5).map((n) => {
              const isRead = Boolean(n.isRead ?? n.read);
              return (
                <div
                  key={n.id}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    gap: '12px',
                    padding: '12px 14px',
                    borderRadius: '8px',
                    border: '1px solid var(--border-color)',
                    backgroundColor: isRead ? '#f8fafc' : '#eff6ff'
                  }}
                >
                  <div>
                    <div style={{ fontSize: '0.86rem', fontWeight: 700, color: 'var(--primary-navy)' }}>
                      {n.trackingNumber} • <span style={{ color: 'var(--accent-blue)' }}>{n.notificationType}</span>
                    </div>
                    <div style={{ fontSize: '0.86rem', color: '#334155', marginTop: '2px' }}>{n.message}</div>
                  </div>
                  {!isRead && (
                    <button onClick={() => handleMarkNotifRead(n.id)} className="btn-secondary" style={{ fontSize: '0.75rem', padding: '5px 10px' }}>
                      Mark Read
                    </button>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* Edit Shipment Modal */}
      {editingShipment && (
        <div style={{
          position: 'fixed', inset: 0, backgroundColor: 'rgba(15, 23, 42, 0.55)',
          display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 1000, padding: '20px'
        }}>
          <form onSubmit={handleSaveEdit} className="card" style={{ maxWidth: '520px', width: '100%', padding: '26px', position: 'relative' }}>
            <button
              type="button"
              onClick={() => setEditingShipment(null)}
              style={{ position: 'absolute', top: '14px', right: '14px', background: '#f1f5f9', border: 'none', borderRadius: '6px', padding: '6px', cursor: 'pointer' }}
            >
              <X size={16} />
            </button>
            <h3 style={{ fontSize: '1.2rem', fontWeight: 700, marginBottom: '14px', color: 'var(--primary-navy)' }}>
              Edit Shipment {editingShipment.trackingNumber}
            </h3>
            <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
              <input type="text" required placeholder="Receiver Name" value={editingShipment.receiverName || ''} onChange={(e) => setEditingShipment({ ...editingShipment, receiverName: e.target.value })} />
              <input type="text" required placeholder="Receiver Phone" value={editingShipment.receiverPhone || ''} onChange={(e) => setEditingShipment({ ...editingShipment, receiverPhone: e.target.value })} />
              <input type="text" required placeholder="Delivery Address" value={editingShipment.receiverAddress || ''} onChange={(e) => setEditingShipment({ ...editingShipment, receiverAddress: e.target.value })} />
              <input type="text" placeholder="Package Description" value={editingShipment.packageDescription || ''} onChange={(e) => setEditingShipment({ ...editingShipment, packageDescription: e.target.value })} />
              <input type="number" step="0.1" min="0.1" required placeholder="Weight (kg)" value={editingShipment.packageWeight || 1} onChange={(e) => setEditingShipment({ ...editingShipment, packageWeight: e.target.value })} />
            </div>
            <div style={{ display: 'flex', gap: '10px', marginTop: '16px', justifyContent: 'flex-end' }}>
              <button type="button" onClick={() => setEditingShipment(null)} className="btn-secondary">Cancel</button>
              <button type="submit" disabled={savingEdit} className="btn-primary">
                {savingEdit ? 'Saving...' : 'Save Changes'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};

export default CustomerDashboard;
