/* ====================================================================
   AURORA LEDGER — ADMIN PANEL FIREBASE AUTHENTICATION BRIDGE
   Scoped strictly to the Compliance Admin Panel.
   User Portal authentication remains unchanged.
   ==================================================================== */

(function (global) {
  const FIREBASE_SDK_VERSION = "10.14.1";
  let firebaseModulesPromise = null;
  let cachedConfig = null;
  let firebaseAuthInstance = null;

  function isPlaceholder(val) {
    if (!val || typeof val !== "string") return true;
    const trimmed = val.trim();
    return !trimmed || trimmed.startsWith("YOUR_");
  }

  function validateClientConfig(cfg) {
    if (!cfg || typeof cfg !== "object") return false;
    return !isPlaceholder(cfg.apiKey) &&
           !isPlaceholder(cfg.authDomain) &&
           !isPlaceholder(cfg.projectId);
  }

  async function resolveFirebaseConfig() {
    if (validateClientConfig(global.AURORA_FIREBASE_CONFIG)) {
      cachedConfig = {
        configured: true,
        backendVerifierConfigured: true,
        apiKey: global.AURORA_FIREBASE_CONFIG.apiKey.trim(),
        authDomain: global.AURORA_FIREBASE_CONFIG.authDomain.trim(),
        projectId: global.AURORA_FIREBASE_CONFIG.projectId.trim(),
        appId: global.AURORA_FIREBASE_CONFIG.appId ? String(global.AURORA_FIREBASE_CONFIG.appId).trim() : ""
      };
      return cachedConfig;
    }

    const remoteCfg = await global.AuroraAPI.getFirebaseConfig();
    if (remoteCfg && remoteCfg.configured && validateClientConfig(remoteCfg)) {
      cachedConfig = remoteCfg;
      return cachedConfig;
    }

    cachedConfig = {
      configured: false,
      backendVerifierConfigured: Boolean(remoteCfg && remoteCfg.backendVerifierConfigured),
      error: (remoteCfg && remoteCfg.error) || null
    };
    return cachedConfig;
  }

  async function loadFirebaseModules() {
    if (!firebaseModulesPromise) {
      firebaseModulesPromise = Promise.all([
        import(`https://www.gstatic.com/firebasejs/${FIREBASE_SDK_VERSION}/firebase-app.js`),
        import(`https://www.gstatic.com/firebasejs/${FIREBASE_SDK_VERSION}/firebase-auth.js`)
      ]).then(([appMod, authMod]) => ({ appMod, authMod }));
    }
    return firebaseModulesPromise;
  }

  async function ensureFirebaseAuth() {
    const cfg = await resolveFirebaseConfig();
    if (!cfg.configured) {
      throw new Error(
        "Firebase Authentication is not configured yet. Set AURORA_FIREBASE_PROJECT_ID, AURORA_FIREBASE_API_KEY, and AURORA_FIREBASE_AUTH_DOMAIN in backend/.env after completing Firebase Console setup."
      );
    }

    const { appMod, authMod } = await loadFirebaseModules();
    const existingApps = appMod.getApps();
    const app = existingApps.length > 0
      ? existingApps[0]
      : appMod.initializeApp({
          apiKey: cfg.apiKey,
          authDomain: cfg.authDomain,
          projectId: cfg.projectId,
          appId: cfg.appId || undefined
        });

    firebaseAuthInstance = authMod.getAuth(app);
    return { auth: firebaseAuthInstance, authMod };
  }

  async function exchangeTokenWithBackend(user) {
    const idToken = await user.getIdToken(true);
    return await global.AuroraAPI.loginAdminWithFirebase(idToken);
  }

  async function signInWithEmail(email, password) {
    const { auth, authMod } = await ensureFirebaseAuth();
    const credential = await authMod.signInWithEmailAndPassword(auth, email, password);
    return await exchangeTokenWithBackend(credential.user);
  }

  async function signInWithGoogle() {
    const { auth, authMod } = await ensureFirebaseAuth();
    const provider = new authMod.GoogleAuthProvider();
    provider.setCustomParameters({ prompt: "select_account" });
    const credential = await authMod.signInWithPopup(auth, provider);
    return await exchangeTokenWithBackend(credential.user);
  }

  async function signOutFirebase() {
    if (!firebaseAuthInstance) return;
    try {
      const { authMod } = await loadFirebaseModules();
      await authMod.signOut(firebaseAuthInstance);
    } catch (e) {
      // Ignore Firebase SDK sign-out errors during local session cleanup
    }
  }

  function formatFirebaseError(err) {
    if (!err) return "Authentication failed.";
    if (err.data && (err.data.message || err.data.error)) {
      return err.data.message || err.data.error;
    }
    const code = err.code || "";
    switch (code) {
      case "auth/invalid-credential":
      case "auth/wrong-password":
      case "auth/user-not-found":
        return "Invalid administrator email or password in Firebase Authentication.";
      case "auth/unauthorized-domain":
        return "This domain is not authorized in Firebase Console (Authentication -> Settings -> Authorized domains). Add 'localhost' or '127.0.0.1'.";
      case "auth/popup-closed-by-user":
        return "Google Sign-In popup was closed before completing authentication.";
      case "auth/operation-not-allowed":
        return "This sign-in provider is disabled in Firebase Console. Enable Email/Password or Google under Authentication -> Sign-in method.";
      case "auth/network-request-failed":
        return "Network error reaching Firebase Authentication services.";
      default:
        return err.message || "Firebase administrator authentication failed.";
    }
  }

  global.AuroraFirebaseAdminAuth = {
    resolveFirebaseConfig,
    signInWithEmail,
    signInWithGoogle,
    signOutFirebase,
    formatFirebaseError
  };
})(window);
