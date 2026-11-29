import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import api from '../api/axios';
import { Bell, Check, CheckCheck, Package, RefreshCw, AlertCircle, Search, Send } from 'lucide-react';
import { getErrorMessage } from '../utils/errorHandler';

const NotificationsPage = () => {
  const { user } = useAuth();
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [trackingFilter, setTrackingFilter] = useState('');

  // Manual alert dispatch form (Admin / Delivery Agent)
  const [showSendForm, setShowSendForm] = useState(false);
  const [alertForm, setAlertForm] = useState({
    customerId: '1',
    trackingNumber: '',
    notificationType: 'IN_TRANSIT',
    currentLocation: 'Guntur Transit Hub',
    message: ''
  });
  const [sending, setSending] = useState(false);

  const normalizeRead = (n) => Boolean(n.isRead ?? n.read);

  const fetchNotifications = async () => {
    setLoading(true);
    try {
      let res;
      if (trackingFilter.trim()) {
        res = await api.get(`/notifications/tracking/${trackingFilter.trim().toUpperCase()}`);
      } else if (user?.role === 'ADMIN') {
        res = await api.get('/notifications');
      } else if (user?.id) {
        res = await api.get(`/notifications/customer/${user.id}`);
      } else {
        res = await api.get('/notifications');
      }
      setNotifications(Array.isArray(res.data) ? res.data : []);
      setError('');
    } catch (err) {
      setError(getErrorMessage(err, 'Unable to load notification alerts. Verify Notification Service.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchNotifications();
  }, [user?.id, user?.role]);

  const handleSearchByTracking = (e) => {
    e.preventDefault();
    fetchNotifications();
  };

  const handleMarkAsRead = async (id) => {
    try {
      await api.put(`/notifications/${id}/read`);
      setNotifications((prev) =>
        prev.map((n) => (n.id === id ? { ...n, isRead: true, read: true } : n))
      );
      window.dispatchEvent(new Event('notifications-updated'));
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to mark notification as read.'));
    }
  };

  const handleMarkAllRead = async () => {
    if (!user?.id) return;
    try {
      await api.put(`/notifications/customer/${user.id}/read-all`);
      setNotifications((prev) => prev.map((n) => ({ ...n, isRead: true, read: true })));
      window.dispatchEvent(new Event('notifications-updated'));
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to mark all notifications as read.'));
    }
  };

  const handleSendAlert = async (e) => {
    e.preventDefault();
    setSending(true);
    setError('');
    try {
      await api.post('/notifications', {
        customerId: parseInt(alertForm.customerId, 10),
        trackingNumber: alertForm.trackingNumber.trim().toUpperCase(),
        notificationType: alertForm.notificationType,
        currentLocation: alertForm.currentLocation,
        message: alertForm.message.trim() || undefined
      });
      setShowSendForm(false);
      setAlertForm({ ...alertForm, trackingNumber: '', message: '' });
      await fetchNotifications();
      window.dispatchEvent(new Event('notifications-updated'));
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to dispatch manual notification.'));
    } finally {
      setSending(false);
    }
  };

  const canSendAlert = user?.role === 'ADMIN' || user?.role === 'DELIVERY_AGENT';
  const hasUnread = notifications.some((n) => !normalizeRead(n));

  return (
    <div className="container" style={{ padding: '36px 20px', maxWidth: '880px', flex: 1 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '22px', flexWrap: 'wrap', gap: '16px' }}>
        <div>
          <h1 style={{ fontSize: '1.8rem', fontWeight: 700, color: 'var(--primary-navy)' }}>
            Dispatch Notifications
          </h1>
          <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginTop: '4px' }}>
            Real-time in-app shipment & delivery checkpoint alerts powered by Notification Service
          </p>
        </div>

        <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
          {hasUnread && user?.id && !trackingFilter.trim() && (
            <button onClick={handleMarkAllRead} className="btn-secondary" style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
              <CheckCheck size={16} /> Mark All Read
            </button>
          )}
          {canSendAlert && (
            <button onClick={() => setShowSendForm(!showSendForm)} className="btn-primary" style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
              <Send size={15} /> {showSendForm ? 'Close Alert Form' : 'Send Dispatch Alert'}
            </button>
          )}
          <button onClick={fetchNotifications} className="btn-secondary" style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
            <RefreshCw size={16} /> Refresh
          </button>
        </div>
      </div>

      {/* Filter by Tracking Number */}
      <form onSubmit={handleSearchByTracking} className="card" style={{ padding: '14px 18px', marginBottom: '20px', display: 'flex', gap: '10px', alignItems: 'center', flexWrap: 'wrap' }}>
        <div style={{ position: 'relative', flex: 1, minWidth: '220px', display: 'flex', alignItems: 'center' }}>
          <Search size={16} style={{ position: 'absolute', left: '12px', color: '#94a3b8' }} />
          <input
            type="text"
            placeholder="Filter by Tracking # (leave empty for your inbox)..."
            value={trackingFilter}
            onChange={(e) => setTrackingFilter(e.target.value)}
            style={{ paddingLeft: '36px' }}
          />
        </div>
        <button type="submit" className="btn-primary" style={{ padding: '9px 18px' }}>
          Filter
        </button>
        {trackingFilter && (
          <button
            type="button"
            onClick={() => { setTrackingFilter(''); setTimeout(fetchNotifications, 0); }}
            className="btn-secondary"
            style={{ padding: '9px 14px' }}
          >
            Clear
          </button>
        )}
      </form>

      {/* Send Alert Form (Admin / Delivery Agent) */}
      {showSendForm && canSendAlert && (
        <form onSubmit={handleSendAlert} className="card" style={{ marginBottom: '22px', borderLeft: '4px solid var(--accent-blue)' }}>
          <h3 style={{ fontSize: '1.05rem', fontWeight: 700, marginBottom: '14px', color: 'var(--primary-navy)' }}>
            Dispatch Custom Notification Alert
          </h3>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: '12px', marginBottom: '12px' }}>
            <div>
              <label style={{ display: 'block', fontSize: '0.8rem', fontWeight: 600, marginBottom: '4px' }}>Customer ID</label>
              <input type="number" min="1" required value={alertForm.customerId} onChange={(e) => setAlertForm({ ...alertForm, customerId: e.target.value })} />
            </div>
            <div>
              <label style={{ display: 'block', fontSize: '0.8rem', fontWeight: 600, marginBottom: '4px' }}>Tracking Number</label>
              <input type="text" required placeholder="SD..." value={alertForm.trackingNumber} onChange={(e) => setAlertForm({ ...alertForm, trackingNumber: e.target.value })} />
            </div>
            <div>
              <label style={{ display: 'block', fontSize: '0.8rem', fontWeight: 600, marginBottom: '4px' }}>Notification Type</label>
              <select value={alertForm.notificationType} onChange={(e) => setAlertForm({ ...alertForm, notificationType: e.target.value })}>
                <option value="SHIPMENT_CREATED">SHIPMENT_CREATED</option>
                <option value="SHIPMENT_PICKED_UP">SHIPMENT_PICKED_UP</option>
                <option value="IN_TRANSIT">IN_TRANSIT</option>
                <option value="ARRIVED_AT_HUB">ARRIVED_AT_HUB</option>
                <option value="OUT_FOR_DELIVERY">OUT_FOR_DELIVERY</option>
                <option value="DELIVERED">DELIVERED</option>
                <option value="SHIPMENT_CANCELLED">SHIPMENT_CANCELLED</option>
              </select>
            </div>
            <div>
              <label style={{ display: 'block', fontSize: '0.8rem', fontWeight: 600, marginBottom: '4px' }}>Location</label>
              <input type="text" value={alertForm.currentLocation} onChange={(e) => setAlertForm({ ...alertForm, currentLocation: e.target.value })} />
            </div>
          </div>
          <div style={{ marginBottom: '12px' }}>
            <label style={{ display: 'block', fontSize: '0.8rem', fontWeight: 600, marginBottom: '4px' }}>Custom Message (optional - auto-generated if blank)</label>
            <input type="text" placeholder="Optional custom alert message..." value={alertForm.message} onChange={(e) => setAlertForm({ ...alertForm, message: e.target.value })} />
          </div>
          <button type="submit" disabled={sending} className="btn-primary" style={{ padding: '10px 20px' }}>
            {sending ? 'Sending...' : 'Send Notification'}
          </button>
        </form>
      )}

      {error && (
        <div style={{ background: '#fee2e2', color: '#b91c1c', padding: '14px', borderRadius: '8px', marginBottom: '20px', display: 'flex', alignItems: 'center', gap: '8px' }}>
          <AlertCircle size={20} />
          <span>{error}</span>
        </div>
      )}

      {loading ? (
        <div style={{ textAlign: 'center', padding: '50px', color: 'var(--text-muted)' }}>
          Retrieving delivery notifications...
        </div>
      ) : notifications.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: '60px 20px', color: 'var(--text-muted)' }}>
          <Bell size={48} style={{ margin: '0 auto 12px', color: '#cbd5e1' }} />
          <h4>No alerts at this time</h4>
          <p style={{ fontSize: '0.88rem', marginTop: '4px' }}>
            Notifications appear automatically when shipments are booked, updated, or cancelled.
          </p>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
          {notifications.map((n) => {
            const isRead = normalizeRead(n);
            return (
              <div
                key={n.id}
                className="card"
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  padding: '18px 24px',
                  borderLeft: isRead ? '4px solid #cbd5e1' : '4px solid var(--accent-blue)',
                  backgroundColor: isRead ? '#f8fafc' : 'white',
                  flexWrap: 'wrap',
                  gap: '12px'
                }}
              >
                <div style={{ display: 'flex', alignItems: 'flex-start', gap: '16px', flex: 1, minWidth: '260px' }}>
                  <div style={{
                    background: isRead ? '#e2e8f0' : '#dbeafe',
                    color: isRead ? '#64748b' : 'var(--accent-blue)',
                    padding: '10px',
                    borderRadius: '10px'
                  }}>
                    <Package size={22} />
                  </div>
                  <div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '4px', flexWrap: 'wrap' }}>
                      <span style={{ fontWeight: 700, fontSize: '0.95rem', color: 'var(--primary-navy)' }}>
                        {n.trackingNumber}
                      </span>
                      <span className={`badge badge-${n.notificationType?.toLowerCase() || 'booked'}`}>
                        {n.notificationType?.replace(/_/g, ' ')}
                      </span>
                      {!isRead && (
                        <span style={{ background: '#ef4444', color: 'white', borderRadius: '4px', fontSize: '0.65rem', padding: '1px 5px', fontWeight: 700 }}>
                          NEW
                        </span>
                      )}
                    </div>
                    <div style={{ fontSize: '0.9rem', color: '#334155', lineHeight: 1.4 }}>
                      {n.message}
                    </div>
                    <div style={{ fontSize: '0.78rem', color: '#94a3b8', marginTop: '6px' }}>
                      {new Date(n.createdAt).toLocaleString()} • Customer #{n.customerId} • Email: <strong>{n.deliveryStatus}</strong>
                    </div>
                  </div>
                </div>

                {!isRead ? (
                  <button
                    onClick={() => handleMarkAsRead(n.id)}
                    className="btn-secondary"
                    style={{ display: 'flex', alignItems: 'center', gap: '4px', padding: '6px 12px', fontSize: '0.8rem' }}
                  >
                    <Check size={14} /> Mark Read
                  </button>
                ) : (
                  <span style={{ fontSize: '0.78rem', color: '#64748b', fontWeight: 600 }}>Read</span>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};

export default NotificationsPage;
