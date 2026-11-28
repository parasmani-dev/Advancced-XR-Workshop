import { memo, useEffect, useState } from 'react';
import './Header.css';

/**
 * Header Component
 * Fixed top bar with application title and minimal branding.
 */
export const Header = memo(() => {
  const bridge = (window as Window & {
    SolarAndroid?: { availability(): string; openAr(): void };
  }).SolarAndroid;
  const [arStatus, setArStatus] = useState(bridge ? 'checking' : 'browser');
  useEffect(() => {
    if (!bridge) return;
    const check = () => setArStatus(bridge.availability());
    check();
    const timer = window.setInterval(check, 1000);
    return () => window.clearInterval(timer);
  }, [bridge]);
  return (
  <header className="app-header" role="banner">
    <div className="app-header__inner">
      <div className="app-header__brand">
        <span className="app-header__icon" aria-hidden="true">☀️</span>
        <div className="app-header__identity">
          <span className="app-header__title">Solar System</span>
          <span className="app-header__designer">Designed by Parasmani Kushwaha</span>
        </div>
      </div>
      {bridge ? <button className="app-header__ar" disabled={arStatus === 'checking' || arStatus === 'unavailable'}
        onClick={() => bridge.openAr()}>
        {arStatus === 'supported' ? 'Place in AR' : arStatus === 'unknown' ? 'Try camera AR' : arStatus === 'checking' ? 'Checking AR…' : 'AR unavailable'}
      </button> : <span className="app-header__tagline">Interactive 3D Simulation</span>}
    </div>
  </header>
  );
});
