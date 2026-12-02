/**
 * AURORA LEDGER — MOTION & COMPONENT ENHANCEMENT ENGINE
 * Inspired by React Bits (https://reactbits.dev) & MotionSites (https://motionsites.ai)
 * 
 * Implements high-performance, zero-dependency native JavaScript & CSS adaptations of:
 * 1. BlurText — Staggered blur-in word reveal with spring cubic-bezier.
 * 2. DecryptedText — Cipher/matrix glyph scrambling with sequential resolve.
 * 3. SpotlightCard — Dynamic cursor-tracking radial sheen across borders and surfaces.
 * 4. CountUp — Smooth requestAnimationFrame ease-out numeric interpolation.
 * 5. ShinyText — Restrained metallic shimmer sweep.
 * 6. Ambient Aurora Drift — Sub-perceptual GPU-accelerated atmospheric background.
 * 
 * Fully accessible with automatic @media (prefers-reduced-motion: reduce) compliance.
 */

(function () {
  'use strict';

  const GLYPHS = '01ABCDEFGHJKLMNPQRSTUVWXYZ!@#$%^&*§±≈≠≤≥';
  const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  /**
   * 1. BlurText — Staggered word/char blur reveal
   * Based on React Bits BlurText component
   */
  function initBlurText(elementOrSelector, options = {}) {
    if (prefersReducedMotion) return;

    const elements = typeof elementOrSelector === 'string'
      ? document.querySelectorAll(elementOrSelector)
      : (elementOrSelector ? [elementOrSelector] : []);

    elements.forEach((el) => {
      if (el.dataset.rbBlurInitialized) return;
      el.dataset.rbBlurInitialized = 'true';

      const text = el.textContent.trim();
      if (!text) return;

      const words = text.split(/\s+/);
      const delayStep = options.delayStep || 55; // ms per word
      const baseDelay = options.baseDelay || 100; // initial delay

      el.innerHTML = '';
      el.classList.add('rb-blur-container');

      words.forEach((word, idx) => {
        const span = document.createElement('span');
        span.className = 'rb-blur-word';
        span.textContent = word;
        span.style.animationDelay = `${baseDelay + (idx * delayStep)}ms`;
        el.appendChild(span);

        if (idx < words.length - 1) {
          el.appendChild(document.createTextNode(' '));
        }
      });
    });
  }

  /**
   * 2. DecryptedText — Security/statutory cipher decryption
   * Based on React Bits DecryptedText component
   */
  function initDecryptedText(elementOrSelector, options = {}) {
    const elements = typeof elementOrSelector === 'string'
      ? document.querySelectorAll(elementOrSelector)
      : (elementOrSelector ? [elementOrSelector] : []);

    elements.forEach((el) => {
      if (el.dataset.rbDecryptInitialized) return;
      el.dataset.rbDecryptInitialized = 'true';

      const originalText = el.getAttribute('data-original-text') || el.textContent.trim();
      el.setAttribute('data-original-text', originalText);

      const speed = options.speed || 35; // ms per frame
      const maxIterations = options.maxIterations || 14;

      function scramble(playOnce = false) {
        if (prefersReducedMotion) {
          el.textContent = originalText;
          return;
        }

        if (el._isScrambling) return;
        el._isScrambling = true;

        let frame = 0;
        const totalChars = originalText.length;
        const interval = setInterval(() => {
          frame++;
          const progress = frame / maxIterations;
          const lockedCharsCount = Math.floor(progress * totalChars);

          let output = '';
          for (let i = 0; i < totalChars; i++) {
            const char = originalText[i];
            if (char === ' ' || char === '•' || char === '—' || char === '-' || char === '#' || char === '.') {
              output += char;
            } else if (i < lockedCharsCount) {
              output += char;
            } else {
              output += GLYPHS[Math.floor(Math.random() * GLYPHS.length)];
            }
          }

          el.textContent = output;

          if (frame >= maxIterations) {
            clearInterval(interval);
            el.textContent = originalText;
            el._isScrambling = false;
          }
        }, speed);
      }

      // Initial run on mount if requested or by default
      if (options.runOnMount !== false) {
        // Slight staggered start so multiple badges don't look completely synchronized
        const stagger = Math.floor(Math.random() * 200) + 100;
        setTimeout(() => scramble(true), stagger);
      }

      // Re-scramble on mouse hover
      el.addEventListener('mouseenter', () => scramble(false));
    });
  }

  /**
   * 3. SpotlightCard — Dynamic cursor-tracking radial sheen
   * Based on React Bits SpotlightCard component
   */
  function initSpotlightCards(elementOrSelector) {
    const cards = typeof elementOrSelector === 'string'
      ? document.querySelectorAll(elementOrSelector)
      : (elementOrSelector ? [elementOrSelector] : []);

    cards.forEach((card) => {
      if (card.dataset.rbSpotlightInitialized) return;
      card.dataset.rbSpotlightInitialized = 'true';
      card.classList.add('rb-spotlight-card');

      card.addEventListener('mousemove', (e) => {
        const rect = card.getBoundingClientRect();
        const x = e.clientX - rect.left;
        const y = e.clientY - rect.top;
        card.style.setProperty('--spotlight-x', `${x}px`);
        card.style.setProperty('--spotlight-y', `${y}px`);
        card.style.setProperty('--spotlight-opacity', '1');
      });

      card.addEventListener('mouseleave', () => {
        card.style.setProperty('--spotlight-opacity', '0');
      });
    });
  }

  /**
   * 4. CountUp — Smooth numeric interpolation
   * Based on React Bits CountUp component
   */
  function initCountUp(elementOrSelector, options = {}) {
    const elements = typeof elementOrSelector === 'string'
      ? document.querySelectorAll(elementOrSelector)
      : (elementOrSelector ? [elementOrSelector] : []);

    elements.forEach((el) => {
      const rawText = el.textContent.trim();
      const numMatch = rawText.match(/\d+/);
      if (!numMatch) return;

      const targetValue = parseInt(numMatch[0], 10);
      if (isNaN(targetValue)) return;

      const prefix = rawText.slice(0, numMatch.index);
      const suffix = rawText.slice(numMatch.index + numMatch[0].length);
      const duration = options.duration || 1200; // ms

      if (prefersReducedMotion) {
        el.textContent = `${prefix}${targetValue}${suffix}`;
        return;
      }

      let startTime = null;

      function step(timestamp) {
        if (!startTime) startTime = timestamp;
        const elapsed = timestamp - startTime;
        const progress = Math.min(elapsed / duration, 1);
        // Ease-out cubic curve: 1 - (1 - t)^3
        const easeProgress = 1 - Math.pow(1 - progress, 3);
        const currentVal = Math.floor(easeProgress * targetValue);

        el.textContent = `${prefix}${currentVal}${suffix}`;

        if (progress < 1) {
          requestAnimationFrame(step);
        } else {
          el.textContent = `${prefix}${targetValue}${suffix}`;
        }
      }

      requestAnimationFrame(step);
    });
  }

  /**
   * Auto-initialize components on DOMContentLoaded
   */
  function autoInit() {
    // 1. BlurText on Hero Title
    initBlurText('.hub-editorial-title, [data-rb-blur]');

    // 2. DecryptedText on Eyebrows, Badges, and Regulatory Tags
    initDecryptedText('.hub-editorial-eyebrow span:last-child, .telemetry-tag, .launchbay-role-pill, [data-rb-decrypt]');

    // 3. Spotlight Cards on Launchbays, Telemetry, and Stat Cards
    initSpotlightCards('.launchbay-panel, .telemetry-card, .stat-card, .content-card, .user-identity-card, .rb-spotlight');

    // 4. Numeric CountUp on Telemetry & Stat numbers
    initCountUp('.stat-num, [data-rb-countup]');
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', autoInit);
  } else {
    autoInit();
  }

  // Expose on window for programmatic calls after async fetches/renders
  window.AuroraMotion = {
    initBlurText,
    initDecryptedText,
    initSpotlightCards,
    initCountUp,
    autoInit
  };
})();
