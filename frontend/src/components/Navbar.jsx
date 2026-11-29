import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import api from '../api/axios';
import { Package, Truck, Bell, User, LogOut, LayoutDashboard, Shield, Navigation, Server, X } from 'lucide-react';

const Navbar = () => {
  const { user, isAuthenticated, logout } = useAuth();
  const [unreadCount, setUnreadCount] = useState(0);
  const [showProfile, setShowProfile] = useState(false);

  const fetchUnreadCount = async () => {
    if (!isAuthenticated || !user) {
      setUnreadCount(0);
      return;
    }
    try {
      const res = user.role === 'ADMIN'
        ? await api.get('/notifications')
        : user.id
          ? await api.get(`/notifications/customer/${user.id}`)
          : { data: [] };
      const list = Array.isArray(res.data) ? res.data : [];
      const count = list.filter((n) => !(n.isRead ?? n.read)).length;
      setUnreadCount(count);
    } catch {
      // Non-blocking badge fetch
    }
  };

  useEffect(() => {
    fetchUnreadCount();
    const interval = setInterval(fetchUnreadCount, 15000);
    const onUpdated = () => fetchUnreadCount();
    window.addEventListener('notifications-updated', onUpdated);
    return () => {
      clearInterval(interval);
      window.removeEventListener('notifications-updated', onUpdated);
    };
  }, [isAuthenticated, user?.id, user?.role]);

  return (
    <>
      <nav style={{ backgroundColor: 'var(--primary-navy)', color: 'white', padding: '14px 0', borderBottom: '1px solid #1e293b' }}>
        <div className="container" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '12px' }}>
          {/* Brand */}
          <Link to="/" style={{ display: 'flex', alignItems: 'center', gap: '10px', fontSize: '1.35rem', fontWeight: 700, color: 'white' }}>
            <div style={{ backgroundColor: 'var(--accent-blue)', padding: '6px 8px', borderRadius: '8px', display: 'flex' }}>
              <Truck size={22} color="white" />
            </div>
            <span>Swift<span style={{ color: 'var(--accent-light)' }}>Dispatch</span></span>
          </Link>

          {/* Navigation Links */}
          <div style={{ display: 'flex', alignItems: 'center', gap: '18px', fontSize: '0.92rem', flexWrap: 'wrap' }}>
            <Link to="/" style={{ color: '#cbd5e1' }}>Home</Link>
            <Link to="/track" style={{ display: 'flex', alignItems: 'center', gap: '6px', color: '#cbd5e1' }}>
              <Navigation size={16} /> Track
            </Link>
            <Link to="/services" style={{ display: 'flex', alignItems: 'center', gap: '6px', color: '#cbd5e1' }}>
              <Server size={16} /> Services
            </Link>

            {isAuthenticated ? (
              <>
                {user?.role === 'CUSTOMER' && (
                  <>
                    <Link to="/book" style={{ display: 'flex', alignItems: 'center', gap: '6px', color: '#cbd5e1' }}>
                      <Package size={16} /> Book
                    </Link>
                    <Link to="/dashboard" style={{ display: 'flex', alignItems: 'center', gap: '6px', color: '#cbd5e1' }}>
                      <LayoutDashboard size={16} /> Dashboard
                    </Link>
                  </>
                )}

                {user?.role === 'DELIVERY_AGENT' && (
                  <Link to="/agent" style={{ display: 'flex', alignItems: 'center', gap: '6px', color: 'var(--accent-light)', fontWeight: 600 }}>
                    <Truck size={16} /> Agent Console
                  </Link>
                )}

                {user?.role === 'ADMIN' && (
                  <Link to="/admin" style={{ display: 'flex', alignItems: 'center', gap: '6px', color: '#f59e0b', fontWeight: 600 }}>
                    <Shield size={16} /> Admin Portal
                  </Link>
                )}

                <Link
                  to="/notifications"
                  style={{ display: 'flex', alignItems: 'center', gap: '6px', color: '#cbd5e1', position: 'relative' }}
                >
                  <Bell size={17} />
                  <span>Notifications</span>
                  {unreadCount > 0 && (
                    <span style={{
                      backgroundColor: '#ef4444',
                      color: 'white',
                      borderRadius: '9999px',
                      fontSize: '0.7rem',
                      fontWeight: 700,
                      padding: '1px 6px',
                      lineHeight: 1.3
                    }}>
                      {unreadCount}
                    </span>
                  )}
                </Link>

                {/* User Profile & Logout */}
                <div style={{ display: 'flex', alignItems: 'center', gap: '12px', marginLeft: '6px', paddingLeft: '14px', borderLeft: '1px solid #334155' }}>
                  <button
                    type="button"
                    onClick={() => setShowProfile(true)}
                    title="View Profile"
                    style={{ background: 'transparent', color: 'white', padding: 0, textAlign: 'right', lineHeight: 1.2, cursor: 'pointer', border: 'none' }}
                  >
                    <div style={{ fontWeight: 600, fontSize: '0.88rem' }}>{user?.name}</div>
                    <span className={`badge badge-${user?.role?.toLowerCase() || 'customer'}`} style={{ fontSize: '0.65rem', padding: '2px 6px' }}>
                      {user?.role}
                    </span>
                  </button>
                  <button
                    onClick={logout}
                    title="Logout"
                    style={{ background: '#334155', color: '#cbd5e1', padding: '8px', borderRadius: '6px', display: 'flex', alignItems: 'center' }}
                  >
                    <LogOut size={16} />
                  </button>
                </div>
              </>
            ) : (
              <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                <Link to="/login" style={{ color: '#cbd5e1' }}>Login</Link>
                <Link to="/register" className="btn-primary" style={{ padding: '8px 16px', fontSize: '0.88rem' }}>
                  Get Started
                </Link>
              </div>
            )}
          </div>
        </div>
      </nav>

      {/* Profile Modal */}
      {showProfile && user && (
        <div style={{
          position: 'fixed', inset: 0, backgroundColor: 'rgba(15, 23, 42, 0.55)',
          display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 1000, padding: '20px'
        }}>
          <div className="card" style={{ maxWidth: '420px', width: '100%', padding: '28px', position: 'relative' }}>
            <button
              onClick={() => setShowProfile(false)}
              style={{ position: 'absolute', top: '14px', right: '14px', background: '#f1f5f9', border: 'none', borderRadius: '6px', padding: '6px', cursor: 'pointer' }}
            >
              <X size={16} />
            </button>
            <div style={{ display: 'flex', alignItems: 'center', gap: '12px', marginBottom: '18px' }}>
              <div style={{ background: '#dbeafe', color: 'var(--accent-blue)', padding: '12px', borderRadius: '10px' }}>
                <User size={24} />
              </div>
              <div>
                <h3 style={{ fontSize: '1.2rem', fontWeight: 700, color: 'var(--primary-navy)' }}>{user.name}</h3>
                <span className={`badge badge-${user.role?.toLowerCase()}`}>{user.role}</span>
              </div>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: '10px', fontSize: '0.9rem', color: '#334155' }}>
              <div><strong>User ID:</strong> #{user.id}</div>
              <div><strong>Email:</strong> {user.email}</div>
              <div><strong>Phone:</strong> {user.phone || 'Not provided'}</div>
              <div><strong>Account Status:</strong> {user.active !== false ? 'Active' : 'Inactive'}</div>
              {user.createdAt && <div><strong>Joined:</strong> {new Date(user.createdAt).toLocaleString()}</div>}
            </div>
          </div>
        </div>
      )}
    </>
  );
};

export default Navbar;
