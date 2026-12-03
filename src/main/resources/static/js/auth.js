// Same origin when served by Spring Boot; falls back to localhost:8080 if a page
// is opened directly from disk (file://).
const API = location.protocol === 'file:' ? 'http://localhost:8080' : '';

function getToken() { return localStorage.getItem('medimate_token'); }
function setToken(t) { localStorage.setItem('medimate_token', t); }
function clearToken() { localStorage.removeItem('medimate_token'); }

function getUser() {
  try { return JSON.parse(localStorage.getItem('medimate_user') || '{}'); } catch (e) { return {}; }
}

function authHeader() {
  return { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + getToken() };
}

function escapeHtml(s) {
  return String(s ?? '').replace(/[&<>"']/g, c =>
    ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

// Returns the parsed { success, message, data } body, or { success:false, message } on failure.
async function apiFetch(path, options = {}) {
  let res;
  try {
    res = await fetch(API + path, { ...options, headers: { ...authHeader(), ...(options.headers || {}) } });
  } catch (e) {
    return { success: false, message: 'Cannot reach the server. Is the backend running on http://localhost:8080?' };
  }
  if (res.status === 401) {
    logout();
    return { success: false, message: 'Session expired. Please log in again.' };
  }
  try {
    return await res.json();
  } catch (e) {
    return { success: false, message: 'Server error (' + res.status + ')' };
  }
}

function saveSession(data) {
  setToken(data.token);
  localStorage.setItem('medimate_user', JSON.stringify({ name: data.name, id: data.userId }));
}

// Called from login.html "Get Started" button
async function handleLogin() {
  const name = document.getElementById('name')?.value.trim() || '';
  const age  = document.getElementById('age')?.value.trim()  || '';
  const btn  = document.getElementById('login-btn');

  if (!name) { alert('Please enter your name.'); return; }
  if (!age)  { alert('Please enter your age.');  return; }

  if (btn) { btn.disabled = true; btn.textContent = 'Signing in…'; }
  let data;
  try {
    const res = await fetch(API + '/api/users/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ name, age: parseInt(age, 10) })
    });
    data = await res.json().catch(() => ({ success: false, message: 'Server error (' + res.status + ')' }));
  } catch (e) {
    data = { success: false, message: 'Cannot reach the server. Start the backend (mvn spring-boot:run) and open http://localhost:8080/login.html' };
  }

  if (data.success && data.data) {
    saveSession(data.data);
    window.location.href = 'dashboard.html';
    return;
  }
  if (btn) { btn.disabled = false; btn.textContent = 'Get Started →'; }
  alert(data.message || 'Login failed');
}

// Email + password login
async function handleEmailLogin(email, password) {
  try {
    const res = await fetch(API + '/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, password })
    });
    const data = await res.json();
    if (data.success) {
      saveSession(data.data);
      window.location.href = 'dashboard.html';
    } else {
      alert(data.message || 'Login failed');
    }
  } catch (e) {
    alert('Cannot reach server.');
  }
}

function logout() {
  clearToken();
  localStorage.removeItem('medimate_user');
  window.location.href = 'login.html';
}

// Redirect to login if no token
function requireAuth() {
  if (!getToken()) {
    window.location.href = 'login.html';
  }
}
