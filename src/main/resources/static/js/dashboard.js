requireAuth();

function greeting() {
  const h = new Date().getHours();
  if (h < 12) return 'Good morning';
  if (h < 17) return 'Good afternoon';
  return 'Good evening';
}

// "14:05" → "2:05 PM"
function fmtTime(t) {
  if (!t) return '--';
  const [h, m] = t.split(':').map(Number);
  return ((h % 12) || 12) + ':' + String(m).padStart(2, '0') + ' ' + (h < 12 ? 'AM' : 'PM');
}

function minutesUntil(t) {
  const [h, m] = t.split(':').map(Number);
  const now = new Date();
  return h * 60 + m - (now.getHours() * 60 + now.getMinutes());
}

const STATUS_STYLE = {
  SENT:     { dot: '#34d399', bg: 'rgba(52,211,153,0.09)',  border: 'rgba(52,211,153,0.22)',  label: '✓ Sent' },
  NOW:      { dot: '#a78bfa', bg: 'rgba(167,139,250,0.12)', border: 'rgba(167,139,250,0.35)', label: 'Now' },
  UPCOMING: { dot: '#fbbf24', bg: 'rgba(251,191,36,0.08)',  border: 'rgba(251,191,36,0.2)',   label: 'Upcoming' },
};

function emptyMsg(text, linkHref, linkText) {
  return `<div style="font-size:13px;color:#94a3b8;">${text}${linkHref
    ? ` <a href="${linkHref}" style="color:#7c3aed;font-weight:600;">${linkText}</a>` : ''}</div>`;
}

async function loadDashboard() {
  const user = getUser();
  document.getElementById('greet').textContent = greeting() + ', ' + (user.name || 'there') + ' 👋';

  const res = await apiFetch('/api/dashboard');
  const todayLine = document.getElementById('today-line');
  const dateStr = new Date().toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });

  if (!res.success) {
    todayLine.textContent = dateStr;
    const msg = emptyMsg('⚠ ' + escapeHtml(res.message || 'Could not load dashboard'));
    ['today-schedule', 'med-bars', 'alerts-list'].forEach(id => document.getElementById(id).innerHTML = msg);
    renderPushStatus();
    return;
  }
  const d = res.data;
  const schedule = d.todaySchedule || [];

  todayLine.textContent = dateStr + ' · ' + schedule.length + ' dose' + (schedule.length === 1 ? '' : 's') + ' today';
  document.getElementById('due-badge').textContent = schedule.length + ' due';
  document.getElementById('active-med-count').textContent = d.activeMedicineCount ?? 0;
  document.getElementById('adherence-pct').textContent = (d.weeklyAdherencePct ?? 0) + '%';

  // Next dose
  if (d.nextDose) {
    document.getElementById('next-dose-time').textContent = fmtTime(d.nextDose.reminderTime);
    document.getElementById('next-dose-med').textContent = d.nextDose.medicineName;
    const mins = minutesUntil(d.nextDose.reminderTime);
    document.getElementById('next-dose-in').textContent =
      mins <= 0 ? 'Now' : mins < 60 ? 'In ' + mins + ' min' : 'In ' + Math.floor(mins / 60) + 'h ' + (mins % 60) + 'm';
  }

  // Today's schedule
  document.getElementById('today-schedule').innerHTML = schedule.length
    ? schedule.map(s => {
        const st = STATUS_STYLE[s.status] || STATUS_STYLE.UPCOMING;
        return `<div style="display:flex;align-items:center;gap:12px;padding:12px 14px;border-radius:16px;background:${st.bg};border:1.5px solid ${st.border};">
          <div style="width:10px;height:10px;border-radius:50%;background:${st.dot};flex-shrink:0;"></div>
          <div style="flex:1;min-width:0;">
            <div style="font-family:'Plus Jakarta Sans',sans-serif;font-weight:600;font-size:13px;color:#1e1b4b;">${escapeHtml(s.medicineName)}</div>
            <div style="font-size:11px;color:#94a3b8;margin-top:1px;">${fmtTime(s.reminderTime)}${s.dosage ? ' · ' + escapeHtml(s.dosage) : ''}</div>
          </div>
          <div style="padding:4px 10px;border-radius:99px;background:${st.dot}26;font-size:11px;font-weight:600;color:#1e1b4b;">${st.label}</div>
        </div>`;
      }).join('')
    : emptyMsg('No doses scheduled today.', 'medicine.html', 'Add a medicine →');

  // Weekly bars
  const bars = d.weeklyBar || [];
  const colors = ['#a78bfa', '#60a5fa', '#34d399', '#fbbf24', '#f472b6', '#a78bfa', '#60a5fa'];
  document.getElementById('week-bars').innerHTML = bars.map((b, i) =>
    `<div title="${b.day}: ${b.sent}/${b.total}" style="flex:1;background:${b.total ? colors[i % colors.length] : 'rgba(200,190,240,0.3)'};border-radius:4px 4px 0 0;height:${Math.max(b.pct, 8)}%;"></div>`).join('');
  document.getElementById('week-labels').innerHTML = bars.map(b => `<span>${b.day.charAt(0)}</span>`).join('');

  // Medicines progress
  const adh = d.medicineAdherence || [];
  document.getElementById('med-bars').innerHTML = adh.length
    ? adh.map(m => `<div style="display:flex;align-items:center;gap:12px;">
        <div style="width:130px;font-size:12px;font-weight:600;color:#374151;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escapeHtml(m.medicineName)}${m.dosage ? ' ' + escapeHtml(m.dosage) : ''}</div>
        <div class="pill-bar-track" style="flex:1;"><div class="pill-bar-fill" style="width:${m.pct}%;background:linear-gradient(90deg,#a78bfa,#60a5fa);"></div></div>
        <span style="font-size:12px;color:#6b7280;width:36px;text-align:right;">${m.pct}%</span>
      </div>`).join('')
    : emptyMsg('No active medicines yet.', 'medicine.html', 'Add one →');

  // Recent alerts
  const alerts = d.recentAlerts || [];
  document.getElementById('alerts-list').innerHTML = alerts.length
    ? alerts.map(a => {
        const ok = a.status === 'SENT';
        const when = new Date(a.sentAt).toLocaleString([], { day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' });
        return `<div style="display:flex;align-items:center;gap:10px;padding:10px 12px;border-radius:14px;background:${ok ? 'rgba(167,139,250,0.08)' : 'rgba(248,113,113,0.08)'};border:1px solid ${ok ? 'rgba(167,139,250,0.18)' : 'rgba(248,113,113,0.2)'};">
          <div style="flex:1;"><div style="font-size:12px;font-weight:600;color:#1e1b4b;">${escapeHtml(a.medicineName)} ${ok ? 'sent' : 'failed'}</div><div style="font-size:11px;color:#94a3b8;">${when} · ${escapeHtml(a.channel || '')}</div></div>
          <div style="width:8px;height:8px;border-radius:50%;background:${ok ? '#34d399' : '#f87171'};flex-shrink:0;"></div>
        </div>`;
      }).join('') + `<a href="history.html" style="font-size:12px;color:#7c3aed;font-weight:600;text-decoration:none;">View full history →</a>`
    : emptyMsg('No reminders sent yet.');

  renderPushStatus();
}

// Push status reflects this browser: the account may have a token from another device.
function renderPushStatus(message) {
  const status = document.getElementById('fcm-status');
  const enableBtn = document.getElementById('push-enable-btn');
  const testBtn = document.getElementById('push-test-btn');
  const active = pushSupported() && Notification.permission === 'granted';
  status.textContent = message
    || (active ? 'Notifications active on this device' : 'Notifications not enabled on this device');
  enableBtn.style.display = active ? 'none' : '';
  testBtn.style.display = active ? '' : 'none';
}

document.getElementById('push-enable-btn').addEventListener('click', async e => {
  e.target.disabled = true;
  const r = await enablePushNotifications();
  e.target.disabled = false;
  renderPushStatus(r.ok ? null : r.message);
});

document.getElementById('push-test-btn').addEventListener('click', async e => {
  e.target.disabled = true;
  const r = await registerFcmToken().catch(err => ({ ok: false, message: err.message }));
  const res = r.ok ? await apiFetch('/api/users/test-push', { method: 'POST' }) : { success: false, message: r.message };
  e.target.disabled = false;
  renderPushStatus(res.success ? 'Test sent — check for the notification' : '⚠ ' + (res.message || 'Test failed'));
});

loadDashboard();
