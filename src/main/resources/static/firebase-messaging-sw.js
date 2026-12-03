// Firebase Cloud Messaging service worker. Must be served from the site root
// (/firebase-messaging-sw.js) so it can show reminders while no MediMate tab is open.

// Registered before the Firebase SDK so a click always opens/focuses the dashboard.
self.addEventListener('notificationclick', event => {
  event.stopImmediatePropagation();
  event.notification.close();
  event.waitUntil((async () => {
    const all = await clients.matchAll({ type: 'window', includeUncontrolled: true });
    const open = all.find(c => new URL(c.url).origin === self.location.origin);
    if (open) { await open.focus(); return open.navigate('/dashboard.html'); }
    return clients.openWindow('/dashboard.html');
  })());
});

importScripts('https://www.gstatic.com/firebasejs/10.12.2/firebase-app-compat.js');
importScripts('https://www.gstatic.com/firebasejs/10.12.2/firebase-messaging-compat.js');

firebase.initializeApp({
  apiKey: 'AIzaSyB6lI-ZA9ndmGahPDzEjz0_N7p89HP18SQ',
  authDomain: 'medimate-748e7.firebaseapp.com',
  projectId: 'medimate-748e7',
  storageBucket: 'medimate-748e7.firebasestorage.app',
  messagingSenderId: '252194212153',
  appId: '1:252194212153:web:4e0f71724d989d01f140e8'
});

// Messages sent with a `notification` payload (as ReminderService does) are
// displayed automatically by the SDK while the app is in the background.
firebase.messaging();
