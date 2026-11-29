import React from 'react';
import { Truck, ShieldCheck, Clock, Globe } from 'lucide-react';

const Footer = () => {
  return (
    <footer style={{ backgroundColor: 'var(--primary-navy)', color: '#94a3b8', padding: '48px 0 24px', marginTop: 'auto', borderTop: '1px solid #1e293b' }}>
      <div className="container">
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '32px', marginBottom: '36px' }}>
          {/* Brand */}
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: '10px', fontSize: '1.25rem', fontWeight: 700, color: 'white', marginBottom: '14px' }}>
              <div style={{ backgroundColor: 'var(--accent-blue)', padding: '5px 7px', borderRadius: '6px' }}>
                <Truck size={20} color="white" />
              </div>
              <span>Swift<span style={{ color: 'var(--accent-light)' }}>Dispatch</span></span>
            </div>
            <p style={{ fontSize: '0.88rem', lineHeight: 1.6, color: '#64748b' }}>
              Next-generation microservices-powered logistics ecosystem offering real-time GPS tracking, automated delivery alerts, and seamless package management.
            </p>
          </div>

          {/* Quick Links */}
          <div>
            <h4 style={{ color: 'white', marginBottom: '14px', fontSize: '0.95rem' }}>Platform Solutions</h4>
            <ul style={{ listStyle: 'none', lineHeight: 2, fontSize: '0.88rem' }}>
              <li><a href="/track">Live Package Tracking</a></li>
              <li><a href="/book">Express Shipment Booking</a></li>
              <li><a href="/notifications">Dispatch Alert Center</a></li>
              <li><a href="/services">Microservices Health</a></li>
              <li><a href="/dashboard">Customer Analytics</a></li>
            </ul>
          </div>

          {/* Features */}
          <div>
            <h4 style={{ color: 'white', marginBottom: '14px', fontSize: '0.95rem' }}>Core Capabilities</h4>
            <ul style={{ listStyle: 'none', lineHeight: 2, fontSize: '0.88rem' }}>
              <li>Real-Time GPS Checkpoints</li>
              <li>Direct REST Service Sync</li>
              <li>Spring Cloud Eureka Discovery</li>
              <li>Role-Based Access Security</li>
            </ul>
          </div>

          {/* Contact */}
          <div>
            <h4 style={{ color: 'white', marginBottom: '14px', fontSize: '0.95rem' }}>Regional Network</h4>
            <p style={{ fontSize: '0.88rem', lineHeight: 1.6, color: '#64748b' }}>
              South Central Hub: Vijayawada → Guntur → Ongole → Markapur Corridor.
            </p>
            <p style={{ fontSize: '0.85rem', marginTop: '8px', color: 'var(--accent-light)' }}>
              24/7 Operations Hotline: +91 800-DISPATCH
            </p>
          </div>
        </div>

        <div style={{ borderTop: '1px solid #1e293b', paddingTop: '20px', display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: '0.82rem', flexWrap: 'wrap', gap: '10px' }}>
          <div>© {new Date().getFullYear()} SwiftDispatch Logistics Inc. All rights reserved.</div>
          <div style={{ display: 'flex', gap: '16px' }}>
            <span>Privacy Policy</span>
            <span>Terms of Service</span>
            <span>API Gateway v1.0</span>
          </div>
        </div>
      </div>
    </footer>
  );
};

export default Footer;
