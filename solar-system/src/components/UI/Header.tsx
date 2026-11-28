import { memo } from 'react';
import './Header.css';

/**
 * Header Component
 * Fixed top bar with application title and minimal branding.
 */
export const Header = memo(() => (
  <header className="app-header" role="banner">
    <div className="app-header__inner">
      <div className="app-header__brand">
        <span className="app-header__icon" aria-hidden="true">☀️</span>
        <div className="app-header__identity">
          <span className="app-header__title">Solar System</span>
          <span className="app-header__designer">Designed by Parasmani Kushwaha</span>
        </div>
      </div>
      <span className="app-header__tagline">Interactive 3D Simulation</span>
    </div>
  </header>
));
