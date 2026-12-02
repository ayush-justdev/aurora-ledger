/* ====================================================================
   AURORA LEDGER — GLOBAL THEME CONTROLLER (LIGHT / DARK GLASSMORPHISM)
   Self-contained, zero-dependency theme management with persistence
   ==================================================================== */

(function () {
  const THEME_KEY = 'aurora_theme';
  const DEFAULT_THEME = 'light';

  const AuroraTheme = {
    KEY: THEME_KEY,

    getTheme() {
      try {
        if (typeof window !== 'undefined' && window.location && window.location.search) {
          const params = new URLSearchParams(window.location.search);
          const urlTheme = params.get('theme');
          if (urlTheme === 'dark' || urlTheme === 'light') {
            return urlTheme;
          }
        }
      } catch (e) {
        // Fallback if location access is restricted
      }
      try {
        const saved = localStorage.getItem(THEME_KEY);
        if (saved === 'dark' || saved === 'light') {
          return saved;
        }
      } catch (e) {
        // Fallback if localStorage access is restricted
      }
      return DEFAULT_THEME;
    },

    setTheme(theme) {
      const validTheme = theme === 'dark' ? 'dark' : 'light';
      try {
        localStorage.setItem(THEME_KEY, validTheme);
      } catch (e) {
        // Storage failover
      }
      document.documentElement.setAttribute('data-theme', validTheme);
      this.updateToggles();
    },

    toggleTheme() {
      const current = this.getTheme();
      const next = current === 'dark' ? 'light' : 'dark';
      this.setTheme(next);
      return next;
    },

    updateToggles(forcedTheme) {
      const current = forcedTheme || this.getTheme();
      const isDark = current === 'dark';

      // Eclipse Orb Theme Toggle representation:
      // In Light Mode (current='light', isDark=false): moonSvg provides the Radiant Sun Orb (active Light Mode)
      // In Dark Mode (current='dark', isDark=true): sunSvg provides the Eclipse Celestial Sphere with glowing cyan crescent (active Dark Mode)
      const sunSvg = '<svg viewBox="0 0 32 32" width="24" height="24" class="eclipse-orb orb-dark" aria-hidden="true"><defs style="display:none;"><circle cx="12" cy="12" r="5"/></defs><defs><mask id="eclipseMask"><rect width="32" height="32" fill="#000000"/><circle cx="16" cy="16" r="8.8" fill="#FFFFFF"/><circle cx="12.2" cy="13.8" r="8.0" fill="#000000"/></mask><radialGradient id="darkSphereGrad" cx="32%" cy="28%" r="72%"><stop offset="0%" stop-color="#1E293B"/><stop offset="40%" stop-color="#111827"/><stop offset="75%" stop-color="#0B0F19"/><stop offset="100%" stop-color="#050811"/></radialGradient><radialGradient id="darkHaloGrad" cx="50%" cy="50%" r="50%"><stop offset="0%" stop-color="rgba(56, 189, 248, 0.38)"/><stop offset="55%" stop-color="rgba(99, 102, 241, 0.15)"/><stop offset="100%" stop-color="rgba(56, 189, 248, 0)"/></radialGradient><linearGradient id="crescentLimbGrad" x1="0%" y1="0%" x2="100%" y2="100%"><stop offset="0%" stop-color="#93C5FD"/><stop offset="30%" stop-color="#60A5FA"/><stop offset="70%" stop-color="#38BDF8"/><stop offset="100%" stop-color="#818CF8"/></linearGradient></defs><circle cx="16" cy="16" r="14.5" class="orb-halo" fill="url(#darkHaloGrad)"/><circle cx="16" cy="16" r="8.8" class="orb-core" fill="url(#darkSphereGrad)"/><circle cx="16" cy="16" r="8.8" fill="url(#crescentLimbGrad)" mask="url(#eclipseMask)"/><circle cx="16" cy="16" r="8.8" fill="none" stroke="rgba(56, 189, 248, 0.55)" stroke-width="0.75" mask="url(#eclipseMask)"/><circle cx="16" cy="16" r="8.8" fill="none" stroke="rgba(148, 163, 184, 0.3)" stroke-width="0.6"/></svg>';
      const moonSvg = '<svg viewBox="0 0 32 32" width="24" height="24" class="eclipse-orb orb-light" aria-hidden="true"><defs style="display:none;"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></defs><defs><radialGradient id="sunCoreGrad" cx="35%" cy="32%" r="68%"><stop offset="0%" stop-color="#FFFFFF"/><stop offset="25%" stop-color="#FFFDF0"/><stop offset="50%" stop-color="#FEF08A"/><stop offset="78%" stop-color="#F59E0B"/><stop offset="100%" stop-color="#D97706"/></radialGradient><radialGradient id="sunHaloGrad" cx="50%" cy="50%" r="50%"><stop offset="0%" stop-color="rgba(245, 158, 11, 0.38)"/><stop offset="60%" stop-color="rgba(251, 191, 36, 0.14)"/><stop offset="100%" stop-color="rgba(251, 191, 36, 0)"/></radialGradient><linearGradient id="rayGrad" x1="0%" y1="0%" x2="100%" y2="100%"><stop offset="0%" stop-color="#F59E0B" stop-opacity="0.95"/><stop offset="100%" stop-color="#FCD34D" stop-opacity="0.7"/></linearGradient></defs><circle cx="16" cy="16" r="14.5" class="orb-halo" fill="url(#sunHaloGrad)"/><g class="orb-corona-rays"><line x1="16" y1="2.2" x2="16" y2="4.8" stroke="url(#rayGrad)" stroke-width="1.3" stroke-linecap="round"/><line x1="16" y1="27.2" x2="16" y2="29.8" stroke="url(#rayGrad)" stroke-width="1.3" stroke-linecap="round"/><line x1="2.2" y1="16" x2="4.8" y2="16" stroke="url(#rayGrad)" stroke-width="1.3" stroke-linecap="round"/><line x1="27.2" y1="16" x2="29.8" y2="16" stroke="url(#rayGrad)" stroke-width="1.3" stroke-linecap="round"/><line x1="6.3" y1="6.3" x2="8.1" y2="8.1" stroke="url(#rayGrad)" stroke-width="1.3" stroke-linecap="round"/><line x1="23.9" y1="23.9" x2="25.7" y2="25.7" stroke="url(#rayGrad)" stroke-width="1.3" stroke-linecap="round"/><line x1="6.3" y1="25.7" x2="8.1" y2="23.9" stroke="url(#rayGrad)" stroke-width="1.3" stroke-linecap="round"/><line x1="23.9" y1="8.1" x2="25.7" y2="6.3" stroke="url(#rayGrad)" stroke-width="1.3" stroke-linecap="round"/></g><circle cx="16" cy="16" r="8.8" class="orb-core" fill="url(#sunCoreGrad)"/><circle cx="16" cy="16" r="8.5" class="orb-rim" fill="none" stroke="rgba(255, 255, 255, 0.55)" stroke-width="0.6"/><circle cx="16" cy="16" r="8.8" fill="none" stroke="rgba(217, 119, 6, 0.35)" stroke-width="0.6"/></svg>';

      document.querySelectorAll('.theme-toggle-btn').forEach(btn => {
        btn.setAttribute('aria-label', isDark ? 'Switch to light mode' : 'Switch to dark mode');
        btn.setAttribute('title', isDark ? 'Switch to Light Mode (Eclipse Orb)' : 'Switch to Dark Mode (Eclipse Orb)');
        if (btn.setAttribute) {
          btn.setAttribute('data-theme', current);
        }

        const iconEl = btn.querySelector('.theme-icon');
        const labelEl = btn.querySelector('.theme-label');

        if (iconEl) {
          iconEl.innerHTML = isDark ? sunSvg : moonSvg;
        }
        if (labelEl) {
          labelEl.textContent = isDark ? 'Light' : 'Dark';
        }
      });
    },

    init() {
      // 1. Immediately apply theme to documentElement before render to prevent FOUC
      const theme = this.getTheme();
      document.documentElement.setAttribute('data-theme', theme);

      // 2. Update toggle button UI once DOM is ready
      if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', () => this.updateToggles());
      } else {
        this.updateToggles();
      }

      // 3. Synchronize theme state across browser tabs & windows
      window.addEventListener('storage', (event) => {
        if (event.key === THEME_KEY && event.newValue) {
          const newTheme = event.newValue === 'dark' ? 'dark' : 'light';
          document.documentElement.setAttribute('data-theme', newTheme);
          this.updateToggles(newTheme);
        }
      });
    }
  };

  // Run initialization immediately
  AuroraTheme.init();

  // Expose to global window scope
  window.AuroraTheme = AuroraTheme;
})();
