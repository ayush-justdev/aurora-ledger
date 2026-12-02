/**
 * AURORA LEDGER — Admin Panel Firebase Web App Configuration Template
 *
 * Setup instructions:
 * 1. Create or open your project in Firebase Console (https://console.firebase.google.com/).
 * 2. Enable Authentication -> Sign-in method -> Email/Password and/or Google.
 * 3. Under Authentication -> Settings -> Authorized domains, ensure "localhost" and "127.0.0.1" are listed.
 * 4. Add a Web App in Project Settings and configure AURORA_FIREBASE_* variables in `backend/.env`
 *    (recommended) OR copy this file to `firebase-config.js` (gitignored) with your Web App values.
 *
 * NEVER commit real Firebase project credentials or service account keys to Git.
 */
window.AURORA_FIREBASE_CONFIG = {
  apiKey: "YOUR_FIREBASE_WEB_API_KEY",
  authDomain: "YOUR_FIREBASE_PROJECT_ID.firebaseapp.com",
  projectId: "YOUR_FIREBASE_PROJECT_ID",
  appId: "YOUR_FIREBASE_WEB_APP_ID"
};
