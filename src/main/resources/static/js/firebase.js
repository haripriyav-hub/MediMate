// FCM setup for logged-in pages: asks for notification permission, fetches this
// browser's FCM token and saves it via POST /api/users/fcm-token.
// Requires auth.js to be loaded first.

const FIREBASE_CONFIG = {
  apiKey: 'AIzaSyB6lI-ZA9ndmGahPDzEjz0_N7p89HP18SQ',
  authDomain: 'medimate-748e7.firebaseapp.com',
  projectId: 'medimate-748e7',
  storageBucket: 'medimate-748e7.firebasestorage.app',
  messagingSenderId: '252194212153',
  appId: '1:252194212153:web:4e0f71724d989d01f140e8'
};
const FIREBASE_VAPID_KEY =
  'BDHY8OsaOq-hWOGQjgXD4nuAiEZhzt0SPaSALm1dqbx0FaY69N5L7Jwdb3xaJEneIOSmCHrf-PbMVe5c8Pkowcs';
const FIREBASE_SDK = 'https://www.gstatic.com/firebasejs/10.12.2/';

let _messagingPromise = null;

function pushSupported() {
  return 'Notification' in window && 'serviceWorker' in navigator && 'PushManager' in window
    && window.isSecureContext;
}

function loadScript(src) {
  return new Promise((resolve, reject) => {
    const s = document.createElement('script');
    s.src = src; s.onload = resolve; s.onerror = () => reject(new Error('Failed to load ' + src));
    document.head.appendChild(s);
  });
}

// Loads the SDK once, registers the service worker and returns { messaging, registration }.
function getMessaging() {
  if (!_messagingPromise) {
    _messagingPromise = (async () => {
      await loadScript(FIREBASE_SDK + 'firebase-app-compat.js');
      await loadScript(FIREBASE_SDK + 'firebase-messaging-compat.js');
      if (!firebase.apps.length) firebase.initializeApp(FIREBASE_CONFIG);
      const registration = await navigator.serviceWorker.register('/firebase-messaging-sw.js');
      const messaging = firebase.messaging();

      // While a MediMate tab is in the foreground FCM does not show anything itself.
      messaging.onMessage(payload => {
        const n = payload.notification || {};
        registration.showNotification(n.title || 'MediMate', {
          body: n.body || '', tag: 'medimate-' + Date.now()
        });
      });
      return { messaging, registration };
    })();
    _messagingPromise.catch(() => { _messagingPromise = null; });
  }
  return _messagingPromise;
}

// Gets the FCM token and saves it to the backend. Returns { ok, message }.
async function registerFcmToken() {
  const { messaging, registration } = await getMessaging();
  const token = await messaging.getToken({
    vapidKey: FIREBASE_VAPID_KEY, serviceWorkerRegistration: registration
  });
  if (!token) return { ok: false, message: 'Could not get a notification token.' };

  const saved = localStorage.getItem('medimate_fcm_saved');
  const key = token + '|' + getToken();
  if (saved !== key) {
    const res = await apiFetch('/api/users/fcm-token', {
      method: 'POST', body: JSON.stringify({ token })
    });
    if (!res.success) return { ok: false, message: res.message || 'Could not save token.' };
    localStorage.setItem('medimate_fcm_saved', key);
  }
  return { ok: true, message: 'Notifications enabled on this device' };
}

// Call from a button click: asks for permission (if needed) and registers. Returns { ok, message }.
async function enablePushNotifications() {
  if (!pushSupported())
    return { ok: false, message: 'This browser does not support push notifications (needs Chrome/Edge/Firefox over http://localhost or https).' };
  if (Notification.permission === 'denied')
    return { ok: false, message: 'Notifications are blocked. Click the lock icon in the address bar → allow Notifications, then reload.' };
  try {
    if (Notification.permission !== 'granted') {
      const perm = await Notification.requestPermission();
      if (perm !== 'granted') return { ok: false, message: 'Notification permission was not granted.' };
    }
    return await registerFcmToken();
  } catch (e) {
    console.error('FCM setup failed', e);
    return { ok: false, message: 'Push setup failed: ' + e.message };
  }
}

// On every logged-in page: if permission was already granted, keep the saved token fresh.
(function () {
  if (!getToken() || !pushSupported() || Notification.permission !== 'granted') return;
  registerFcmToken().catch(e => console.warn('FCM token refresh failed', e));
})();
