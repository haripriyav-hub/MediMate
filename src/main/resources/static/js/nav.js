// Shared top navigation for logged-in pages. Renders into <div id="app-nav"></div>.
(function () {
  const links = [
    ['dashboard.html', 'Dashboard'],
    ['medicines.html', 'My Medicines'],
    ['medicine.html',  'Add Medicine'],
    ['history.html',   'History'],
  ];
  const current = location.pathname.split('/').pop() || 'index.html';
  const user = getUser();
  const initial = (user.name || '?').trim().charAt(0).toUpperCase();

  const style = document.createElement('style');
  style.textContent = `
    .mm-nav{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:12px;margin-bottom:20px;}
    .mm-brand{display:flex;align-items:center;gap:10px;text-decoration:none;}
    .mm-logo{width:40px;height:40px;border-radius:12px;background:linear-gradient(135deg,#a78bfa,#60a5fa);box-shadow:0 4px 16px rgba(167,139,250,0.45);display:flex;align-items:center;justify-content:center;}
    .mm-name{font-family:'Plus Jakarta Sans',sans-serif;font-size:22px;font-weight:800;background:linear-gradient(135deg,#f472b6,#a78bfa,#60a5fa,#34d399,#fbbf24,#f472b6);background-size:300% 300%;-webkit-background-clip:text;-webkit-text-fill-color:transparent;background-clip:text;}
    .mm-right{display:flex;align-items:center;gap:12px;flex-wrap:wrap;}
    .mm-tabs{display:flex;gap:4px;padding:5px;border-radius:14px;background:rgba(255,255,255,0.5);backdrop-filter:blur(12px);border:1.5px solid rgba(255,255,255,0.8);flex-wrap:wrap;}
    .mm-tab{padding:7px 14px;border-radius:10px;color:#64748b;font-family:'Plus Jakarta Sans',sans-serif;font-weight:500;font-size:13px;text-decoration:none;}
    .mm-tab.active{background:white;box-shadow:0 2px 8px rgba(167,139,250,0.2);color:#7c3aed;font-weight:600;}
    .mm-avatar{width:40px;height:40px;border-radius:50%;background:linear-gradient(135deg,#fbbf24,#f472b6);display:flex;align-items:center;justify-content:center;color:white;font-family:'Plus Jakarta Sans',sans-serif;font-weight:700;font-size:14px;text-decoration:none;}
    .mm-avatar.active{outline:3px solid rgba(167,139,250,0.6);}
  `;
  document.head.appendChild(style);

  const el = document.getElementById('app-nav');
  if (!el) return;
  el.innerHTML = `
    <nav class="mm-nav">
      <a class="mm-brand" href="dashboard.html">
        <div class="mm-logo"><svg width="22" height="22" viewBox="0 0 48 48" fill="none"><rect x="4" y="18" width="40" height="12" rx="6" fill="rgba(255,255,255,0.3)" stroke="white" stroke-width="2"/><rect x="4" y="18" width="20" height="12" rx="6" fill="rgba(255,255,255,0.65)"/></svg></div>
        <span class="mm-name">MediMate</span>
      </a>
      <div class="mm-right">
        <div class="mm-tabs">
          ${links.map(([href, label]) =>
            `<a class="mm-tab${href === current ? ' active' : ''}" href="${href}">${label}</a>`).join('')}
        </div>
        <a class="mm-avatar${current === 'profile.html' ? ' active' : ''}" href="profile.html" title="Profile">${escapeHtml(initial)}</a>
      </div>
    </nav>`;
})();
