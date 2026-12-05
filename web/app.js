(() => {
  const STORAGE_KEY = 'expense_ledger_state_v1';
  const ET_AM = ['መስከረም','ጥቅምት','ኅዳር','ታኅሣሥ','ጥር','የካቲት','መጋቢት','ሚያዝያ','ግንቦት','ሰኔ','ሐምሌ','ነሐሴ','ጳጉሜ'];
  const ET_EN = ['Meskerem','Tikimt','Hidar','Tahsas','Tir','Yekatit','Megabit','Miazia','Ginbot','Sene','Hamle','Nehase','Pagume'];

  function toEt(ms) {
    const d = new Date(ms), y = d.getFullYear(), m = d.getMonth() + 1, day = d.getDate();
    const a = Math.floor((14 - m) / 12), yr = y + 4800 - a, mn = m + 12 * a - 3;
    const jdn = day + Math.floor((153 * mn + 2) / 5) + 365 * yr + Math.floor(yr / 4) - Math.floor(yr / 100) + Math.floor(yr / 400) - 32045;
    const r = (jdn - 1723856) % 1461;
    const n = (r % 365) + 365 * Math.floor(r / 1460);
    return { year: 4 * Math.floor((jdn - 1723856) / 1461) + Math.floor(r / 365) - Math.floor(r / 1460), month: Math.floor(n / 30) + 1, day: (n % 30) + 1 };
  }
  function fmtDate(ms) {
    if (state.cal === 'GC') return new Date(ms).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
    const et = toEt(ms);
    return `${(state.lang === 'am' ? ET_AM : ET_EN)[et.month - 1] || ''} ${et.day}, ${et.year}`;
  }
  function esc(v) { return String(v ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c])); }

  const BASE_CATS = [
    { id: 'RENT', am: 'ኪራይ', en: 'Rent', icon: '🏠' },
    { id: 'SALARY', am: 'ደመወዝ', en: 'Salaries', icon: '👥' },
    { id: 'TRANSPORT', am: 'ትራንስፖርት', en: 'Transport', icon: '🚕' },
    { id: 'UTILITIES', am: 'መብራት / ውሃ', en: 'Utilities', icon: '💡' },
    { id: 'SUPPLIES', am: 'ዕቃ / ግብዓት', en: 'Supplies', icon: '📦' },
    { id: 'FOOD', am: 'ምግብ / ሻይ', en: 'Food & Tea', icon: '☕' },
    { id: 'MAINT', am: 'ጥገና', en: 'Maintenance', icon: '🔧' },
    { id: 'OTHER', am: 'ሌላ', en: 'Other', icon: '🧾' }
  ];

  const METHODS = [
    { id: 'CASH', am: 'ጥሬ ገንዘብ', en: 'Cash' },
    { id: 'TELEBIRR', am: 'ቴሌብር', en: 'Telebirr' },
    { id: 'BANK', am: 'ባንክ', en: 'Bank' }
  ];

  const STR = {
    am: {
      title: 'ወጪ መዝገብ', home: 'መነሻ', reports: 'ሪፖርቶች', history: 'ታሪክ', settings: 'ቅንብሮች',
      offline: 'ከመስመር ውጭ ዝግጁ', thisMonthExp: 'የዚህ ወር ወጪ', today: 'ዛሬ', week: 'በዚህ ሳምንት',
      month: 'በዚህ ወር', lastMonth: 'ባለፈው ወር', year: 'በዚህ ዓመት', custom: 'ብጁ',
      budget: 'ወርሃዊ በጀት', setBudget: 'በጀት አዘጋጅ', fixed: 'ቋሚ ወጪ', variable: 'ተለዋዋጭ ወጪ',
      recent: 'የቅርብ ወጪዎች', viewAll: 'ሁሉንም እይ →', noExp: 'ገና ምንም ወጪ አልተመዘገበም። ከታች + በመንካት ይመዝግቡ!',
      add: 'አዲስ ወጪ ጨምር', edit: 'ወጪ አስተካክል', amount: 'መጠን (ብር)', desc: 'መግለጫ (ምሳሌ፡ ሱቅ ኪራይ)',
      note: 'ማስታወሻ (አማራጭ)', recurring: 'ቋሚ ወርሃዊ ወጪ', save: 'አስቀምጥ', cancel: 'ሰርዝ', del: 'አጥፋ',
      breakdown: 'በምድብ ክፍፍል', payBreakdown: 'በክፍያ መንገድ', totalExp: 'ጠቅላላ ወጪ',
      pdf: 'ፒዲኤፍ / አትም', csv: 'ኤክሴል (CSV)', search: 'ወጪ ይፈልጉ...', all: 'ሁሉም',
      lang: 'ቋንቋ / Language', cal: 'ቀን መቁጠሪያ / Calendar', customCats: 'ተጨማሪ ምድቦች',
      backup: 'JSON ምትኬ ላክ / አስመልስ', downloadApk: 'አንድሮይድ መተግበሪያ አውርድ (.APK)'
    },
    en: {
      title: 'ExpenseLedger', home: 'Home', reports: 'Reports', history: 'History', settings: 'Settings',
      offline: 'Offline Ready', thisMonthExp: 'This Month Expenses', today: 'Today', week: 'This Week',
      month: 'This Month', lastMonth: 'Last Month', year: 'This Year', custom: 'Custom',
      budget: 'Monthly Budget', setBudget: 'Set Budget', fixed: 'Fixed', variable: 'Variable',
      recent: 'Recent Expenses', viewAll: 'View all →', noExp: 'No expenses yet. Tap + below to log your first expense!',
      add: 'Add Expense', edit: 'Edit Expense', amount: 'Amount (ETB)', desc: 'Description (e.g. Shop Rent)',
      note: 'Note (Optional)', recurring: 'Fixed Monthly Expense', save: 'Save', cancel: 'Cancel', del: 'Delete',
      breakdown: 'Category Breakdown', payBreakdown: 'Payment Method Breakdown', totalExp: 'Total Expenses',
      pdf: 'PDF / Print', csv: 'Excel (CSV)', search: 'Search expenses...', all: 'All',
      lang: 'Language', cal: 'Calendar', customCats: 'Custom Categories',
      backup: 'Export / Restore JSON Backup', downloadApk: 'Download Android App (.APK)'
    }
  };

  function defaultState() {
    return { lang: 'am', cal: 'ET', hide: false, monthlyBudget: 0, customCats: [], expenses: [] };
  }
  function loadState() {
    try { return { ...defaultState(), ...JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}') }; }
    catch { return defaultState(); }
  }

  let state = loadState();
  let ui = {
    tab: 'home', period: 'month', customStart: null, customEnd: null,
    filterCat: 'ALL', search: '', modal: null, formCat: 'TRANSPORT', formMethod: 'CASH', formFixed: false, formDate: ''
  };

  function save() { localStorage.setItem(STORAGE_KEY, JSON.stringify(state)); }
  function money(n, prefix = true) {
    if (state.hide) return '••••';
    const v = Number(n || 0).toLocaleString('en-US', { maximumFractionDigits: 2 });
    const u = state.lang === 'am' ? 'ብር' : 'ETB';
    return prefix ? `${u} ${v}` : `${v} ${u}`;
  }
  function allCategories() {
    return [...BASE_CATS, ...state.customCats.map(c => ({ id: c, am: c, en: c, icon: '🏷' }))];
  }
  function catObj(id) { return allCategories().find(c => c.id === id) || BASE_CATS[BASE_CATS.length - 1]; }
  function catName(id) { const c = catObj(id); return state.lang === 'am' ? c.am : c.en; }
  function methodName(id) { const m = METHODS.find(x => x.id === id) || METHODS[0]; return state.lang === 'am' ? m.am : m.en; }

  function periodRange(p) {
    const d = new Date(); d.setHours(0,0,0,0);
    const t0 = d.getTime();
    if (p === 'today') return [t0, Date.now()];
    if (p === 'week') { const day = (d.getDay() + 6) % 7; return [t0 - day * 86400000, Date.now()]; }
    if (p === 'month') return [new Date(d.getFullYear(), d.getMonth(), 1).getTime(), Date.now()];
    if (p === 'lastMonth') return [new Date(d.getFullYear(), d.getMonth() - 1, 1).getTime(), new Date(d.getFullYear(), d.getMonth(), 1).getTime() - 1];
    if (p === 'year') return [new Date(d.getFullYear(), 0, 1).getTime(), Date.now()];
    return [ui.customStart || t0 - 7 * 86400000, ui.customEnd || Date.now()];
  }

  function render() {
    const s = STR[state.lang];
    document.getElementById('app').innerHTML = renderTop(s) + `<div class="main-content">${renderBody(s)}</div>` + renderNav(s) + renderModal(s);
    bind();
  }

  function renderTop(s) {
    return `
      <div class="top-bar">
        <div>
          <div class="top-title">${s.title}</div>
          <div class="top-sub" data-tab="settings">${fmtDate(Date.now())}</div>
        </div>
        <div class="top-actions">
          <button class="icon-pill" data-act="toggle-hide">${state.hide ? '🙈' : '👁'}</button>
          <button class="status-pill" data-tab="settings"><span class="dot-online"></span>${s.offline}</button>
        </div>
      </div>`;
  }

  function renderNav(s) {
    return `
      <div class="bottom-nav">
        <button class="nav-item ${ui.tab==='home'?'active':''}" data-tab="home"><span>🏠</span><span>${s.home}</span></button>
        <button class="nav-item ${ui.tab==='reports'?'active':''}" data-tab="reports"><span>📊</span><span>${s.reports}</span></button>
        <button class="nav-fab" data-act="open-add">+</button>
        <button class="nav-item ${ui.tab==='history'?'active':''}" data-tab="history"><span>🕒</span><span>${s.history}</span></button>
        <button class="nav-item ${ui.tab==='settings'?'active':''}" data-tab="settings"><span>⚙</span><span>${s.settings}</span></button>
      </div>`;
  }

  function renderBody(s) {
    if (ui.tab === 'home') {
      const [t0] = periodRange('today');
      const [w0] = periodRange('week');
      const [m0] = periodRange('month');
      const todayTot = state.expenses.filter(e => e.at >= t0).reduce((a, b) => a + b.amount, 0);
      const weekTot = state.expenses.filter(e => e.at >= w0).reduce((a, b) => a + b.amount, 0);
      const mExps = state.expenses.filter(e => e.at >= m0);
      const monthTot = mExps.reduce((a, b) => a + b.amount, 0);
      const fixedTot = mExps.filter(e => e.fixed).reduce((a, b) => a + b.amount, 0);
      const varTot = monthTot - fixedTot;
      const pct = state.monthlyBudget > 0 ? Math.min(100, Math.round((monthTot / state.monthlyBudget) * 100)) : 0;

      const bars = Array.from({ length: 7 }, (_, i) => {
        const s0 = t0 - (6 - i) * 86400000;
        return state.expenses.filter(e => e.at >= s0 && e.at < s0 + 86400000).reduce((a, b) => a + b.amount, 0);
      });
      const maxB = Math.max(1, ...bars);

      return `
        <div class="hero-card">
          <div>
            <div style="font-size:13px;opacity:0.85">${s.thisMonthExp}</div>
            <div class="hero-amount">${money(monthTot)}</div>
            <div class="hero-legend">
              <span>${s.today}: ${money(todayTot)}</span>
              <span>· ${s.week}: ${money(weekTot)}</span>
            </div>
          </div>
          <div class="mini-bars">
            ${bars.map((v, i) => `<div class="mini-bar ${i===6?'active':''}" style="height:${Math.max(8, Math.round((v/maxB)*50))}px;${i===6?'background:#FBBF24':''}"></div>`).join('')}
          </div>
        </div>

        <div class="pad" style="padding-bottom:4px">
          <div class="card card-clickable" data-act="open-budget">
            <div class="row-between" style="font-size:13px">
              <strong>${state.monthlyBudget > 0 ? `${s.budget} (${pct}%)` : s.budget}</strong>
              <span style="color:#146C3E;font-weight:600">${state.monthlyBudget > 0 ? money(state.monthlyBudget) : s.setBudget} ›</span>
            </div>
            ${state.monthlyBudget > 0 ? `<div style="height:8px;border-radius:99px;background:#E6E8DF;margin-top:8px;overflow:hidden"><div style="height:100%;width:${pct}%;background:${pct>=90?'#C62828':'#146C3E'}"></div></div>` : ''}
          </div>
        </div>

        <div class="grid-2">
          <div class="card"><div class="kpi-title">${s.fixed}</div><div class="kpi-val">${money(fixedTot)}</div></div>
          <div class="card"><div class="kpi-title">${s.variable}</div><div class="kpi-val">${money(varTot)}</div></div>
        </div>

        <div class="quick-grid">
          ${BASE_CATS.slice(0, 4).map(c => `
            <div class="card card-clickable quick-tile" data-quick-cat="${c.id}">
              <div class="soft-icon">${c.icon}</div><span>${state.lang==='am'?c.am:c.en}</span>
            </div>`).join('')}
        </div>

        <div class="section-header">
          <span>${s.recent}</span>
          <button class="link-btn" data-tab="history">${s.viewAll}</button>
        </div>
        <div class="list-stack">
          ${state.expenses.length ? state.expenses.slice(0, 6).map(e => renderExpRow(e)).join('') : `<div class="card muted" style="text-align:center;padding:22px">${s.noExp}</div>`}
        </div>`;
    }

    if (ui.tab === 'reports') {
      const [p0, p1] = periodRange(ui.period);
      const list = state.expenses.filter(e => e.at >= p0 && e.at <= p1);
      const tot = list.reduce((a, b) => a + b.amount, 0);
      const byCat = allCategories().map(c => {
        const sum = list.filter(e => e.cat === c.id).reduce((a, b) => a + b.amount, 0);
        return { c, sum, pct: tot > 0 ? Math.round((sum / tot) * 100) : 0 };
      }).filter(x => x.sum > 0).sort((a, b) => b.sum - a.sum);
      const byMethod = METHODS.map(m => {
        const sum = list.filter(e => e.method === m.id).reduce((a, b) => a + b.amount, 0);
        return { m, sum, pct: tot > 0 ? Math.round((sum / tot) * 100) : 0 };
      }).filter(x => x.sum > 0);

      const periods = [['today', s.today], ['week', s.week], ['month', s.month], ['lastMonth', s.lastMonth], ['year', s.year], ['custom', s.custom]];
      return `
        <div class="chips-scroll">
          ${periods.map(([k, lb]) => `<button class="chip ${ui.period===k?'active':''}" data-period="${k}">${lb}</button>`).join('')}
        </div>
        <div class="list-stack">
          <div class="card">
            <div class="muted">${s.totalExp} (${list.length})</div>
            <div style="font-size:26px;font-weight:700;margin-top:6px">${money(tot)}</div>
          </div>
          <div class="card" style="display:flex;flex-direction:column;gap:10px">
            <div class="muted" style="font-weight:600">${s.breakdown}</div>
            ${byCat.length ? byCat.map(x => `
              <div>
                <div class="row-between" style="font-size:13px;margin-bottom:4px">
                  <span>${x.c.icon} ${state.lang==='am'?x.c.am:x.c.en} (${x.pct}%)</span><strong>${money(x.sum)}</strong>
                </div>
                <div style="height:6px;border-radius:99px;background:#E6E8DF;overflow:hidden"><div style="height:100%;width:${x.pct}%;background:#146C3E"></div></div>
              </div>`).join('') : '<div class="muted">—</div>'}
          </div>
          ${byMethod.length ? `<div class="card" style="display:flex;flex-direction:column;gap:8px">
            <div class="muted" style="font-weight:600">${s.payBreakdown}</div>
            ${byMethod.map(x => `<div class="row-between" style="font-size:13px"><span>${methodName(x.m.id)} (${x.pct}%)</span><strong>${money(x.sum)}</strong></div>`).join('')}
          </div>` : ''}
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px" class="no-print">
            <button class="card card-clickable" style="font-weight:600;color:#C62828" data-act="print">⬇ ${s.pdf}</button>
            <button class="card card-clickable" style="font-weight:600;color:#146C3E" data-act="csv">⬇ ${s.csv}</button>
          </div>
        </div>`;
    }

    if (ui.tab === 'history') {
      const q = ui.search.toLowerCase();
      const list = state.expenses.filter(e =>
        (ui.filterCat === 'ALL' || e.cat === ui.filterCat) &&
        (!q || e.title.toLowerCase().includes(q) || catName(e.cat).toLowerCase().includes(q))
      );
      return `
        <div class="pad" style="display:flex;flex-direction:column;gap:10px">
          <input class="input" id="eSearch" placeholder="${s.search}" value="${esc(ui.search)}" />
          <div style="display:flex;gap:6px;overflow-x:auto;padding-bottom:4px">
            <button class="chip ${ui.filterCat==='ALL'?'active':''}" data-fcat="ALL">${s.all}</button>
            ${allCategories().map(c => `<button class="chip ${ui.filterCat===c.id?'active':''}" data-fcat="${esc(c.id)}">${c.icon} ${esc(state.lang==='am'?c.am:c.en)}</button>`).join('')}
          </div>
          ${list.map(e => renderExpRow(e)).join('')}
        </div>`;
    }

    // settings
    return `
      <div class="pad" style="display:flex;flex-direction:column;gap:12px">
        <div class="card" style="display:flex;flex-direction:column;gap:10px">
          <strong>${s.lang}</strong>
          <div style="display:flex;gap:8px">
            <button class="chip ${state.lang==='am'?'active':''}" data-lang="am">አማርኛ</button>
            <button class="chip ${state.lang==='en'?'active':''}" data-lang="en">English</button>
          </div>
          <strong>${s.cal}</strong>
          <div style="display:flex;gap:8px">
            <button class="chip ${state.cal==='ET'?'active':''}" data-cal="ET">Ethiopian (ET)</button>
            <button class="chip ${state.cal==='GC'?'active':''}" data-cal="GC">Gregorian</button>
          </div>
        </div>
        <div class="card card-clickable row-between" data-act="open-budget">
          <strong>${s.budget}</strong><strong style="color:#146C3E">${money(state.monthlyBudget)}</strong>
        </div>
        <div class="card" style="display:flex;flex-direction:column;gap:8px">
          <strong>${s.customCats}</strong>
          <div style="display:flex;gap:8px">
            <input class="input" id="newCatInp" placeholder="${s.customCats}" />
            <button class="btn btn-primary" data-act="add-cat">${s.save}</button>
          </div>
          ${state.customCats.map(c => `<div class="row-between"><span>${esc(c)}</span><button class="btn btn-outline" style="padding:4px 8px" data-del-cat="${esc(c)}">🗑</button></div>`).join('')}
        </div>
        <div class="card" style="display:flex;flex-direction:column;gap:8px">
          <strong>${s.backup}</strong>
          <button class="btn btn-primary" data-act="export-json">Export JSON</button>
          <input type="file" id="impJson" accept=".json" class="input" />
        </div>
        <a class="card row-between" href="./download/shop-ledger.apk" download="expense-ledger.apk" style="text-decoration:none;color:inherit">
          <strong>📱 ${s.downloadApk}</strong><span>⬇</span>
        </a>
      </div>`;
  }

  function renderExpRow(e) {
    const c = catObj(e.cat);
    return `
      <div class="card card-clickable row-between" data-edit-exp="${e.id}">
        <div style="display:flex;align-items:center;gap:10px;min-width:0">
          <div class="soft-icon">${c.icon}</div>
          <div style="min-width:0">
            <div style="font-weight:600;font-size:14px">${esc(e.title)}</div>
            <div class="muted">${esc(catName(e.cat))} · ${methodName(e.method)} · ${fmtDate(e.at)}</div>
          </div>
        </div>
        <strong style="color:#C62828;white-space:nowrap">-${money(e.amount)}</strong>
      </div>`;
  }

  function renderModal(s) {
    if (!ui.modal) return '';
    if (ui.modal === 'budget') {
      return `<div class="modal-backdrop"><div class="modal-box">
        <strong>${s.setBudget}</strong>
        <input class="input" id="bInp" type="number" value="${state.monthlyBudget || ''}" placeholder="${s.amount}" />
        <div style="display:flex;gap:8px;justify-content:flex-end">
          <button class="btn btn-outline" data-act="close-m">${s.cancel}</button>
          <button class="btn btn-primary" data-act="save-budget">${s.save}</button>
        </div>
      </div></div>`;
    }
    const ed = ui.modal?.type === 'edit' ? ui.modal.exp : null;
    const dStr = ui.formDate || new Date(ed ? ed.at : Date.now()).toISOString().slice(0, 10);
    return `<div class="modal-backdrop"><div class="modal-box">
      <strong>${ed ? s.edit : s.add}</strong>
      <div style="display:flex;flex-wrap:wrap;gap:6px">
        ${allCategories().map(c => `<button class="chip ${ui.formCat===c.id?'active':''}" style="padding:5px 10px;font-size:12px" data-pick-cat="${esc(c.id)}">${c.icon} ${esc(state.lang==='am'?c.am:c.en)}</button>`).join('')}
      </div>
      <input class="input" id="eAmt" type="number" placeholder="${s.amount}" value="${ed ? ed.amount : ''}" />
      <input class="input" id="eTitle" placeholder="${s.desc}" value="${ed ? esc(ed.title) : ''}" />
      <div style="display:flex;gap:6px">
        ${METHODS.map(m => `<button class="chip ${ui.formMethod===m.id?'active':''}" style="flex:1;padding:6px" data-pick-m="${m.id}">${state.lang==='am'?m.am:m.en}</button>`).join('')}
      </div>
      <div class="row-between">
        <label style="font-size:12px;display:flex;align-items:center;gap:6px"><input type="checkbox" id="eFixed" ${ui.formFixed?'checked':''} />${s.recurring}</label>
        <input class="input" id="eDate" type="date" style="width:140px;padding:6px" value="${dStr}" />
      </div>
      <input class="input" id="eNote" placeholder="${s.note}" value="${ed ? esc(ed.note || '') : ''}" />
      <div style="display:flex;gap:8px;justify-content:flex-end">
        ${ed ? `<button class="btn btn-danger" data-act="del-exp" data-id="${ed.id}">${s.del}</button>` : ''}
        <button class="btn btn-outline" data-act="close-m">${s.cancel}</button>
        <button class="btn btn-primary" data-act="save-exp" data-id="${ed ? ed.id : ''}">${s.save}</button>
      </div>
    </div></div>`;
  }

  function bind() {
    document.querySelectorAll('[data-tab]').forEach(el => el.onclick = () => { ui.tab = el.dataset.tab; render(); });
    document.querySelectorAll('[data-period]').forEach(el => el.onclick = () => {
      const p = el.dataset.period;
      if (p === 'custom') {
        const s1 = prompt('Start (YYYY-MM-DD):', new Date().toISOString().slice(0, 10));
        const s2 = prompt('End (YYYY-MM-DD):', new Date().toISOString().slice(0, 10));
        if (s1 && s2) { ui.customStart = new Date(s1 + 'T00:00:00').getTime(); ui.customEnd = new Date(s2 + 'T23:59:59').getTime(); }
      }
      ui.period = p; render();
    });
    document.querySelectorAll('[data-fcat]').forEach(el => el.onclick = () => { ui.filterCat = el.dataset.fcat; render(); });
    document.querySelectorAll('[data-lang]').forEach(el => el.onclick = () => { state.lang = el.dataset.lang; save(); render(); });
    document.querySelectorAll('[data-cal]').forEach(el => el.onclick = () => { state.cal = el.dataset.cal; save(); render(); });
    document.querySelectorAll('[data-pick-cat]').forEach(el => el.onclick = () => { ui.formCat = el.dataset.pickCat; render(); });
    document.querySelectorAll('[data-pick-m]').forEach(el => el.onclick = () => { ui.formMethod = el.dataset.pickM; render(); });
    document.querySelectorAll('[data-quick-cat]').forEach(el => el.onclick = () => {
      ui.formCat = el.dataset.quickCat; ui.formMethod = 'CASH'; ui.formFixed = false; ui.formDate = ''; ui.modal = 'add'; render();
    });
    document.querySelectorAll('[data-edit-exp]').forEach(el => el.onclick = () => {
      const exp = state.expenses.find(x => String(x.id) === el.dataset.editExp);
      if (exp) { ui.formCat = exp.cat; ui.formMethod = exp.method; ui.formFixed = !!exp.fixed; ui.formDate = ''; ui.modal = { type: 'edit', exp }; render(); }
    });
    document.querySelectorAll('[data-del-cat]').forEach(el => el.onclick = () => {
      state.customCats = state.customCats.filter(c => c !== el.dataset.delCat); save(); render();
    });
    const es = document.getElementById('eSearch');
    if (es) es.oninput = (e) => { ui.search = e.target.value; render(); const n = document.getElementById('eSearch'); if (n) { n.focus(); n.setSelectionRange(n.value.length, n.value.length); } };
    const imp = document.getElementById('impJson');
    if (imp) imp.onchange = (e) => {
      const f = e.target.files?.[0]; if (!f) return;
      const r = new FileReader();
      r.onload = () => { try { state = { ...defaultState(), ...JSON.parse(r.result) }; save(); render(); } catch { alert('Invalid JSON'); } };
      r.readAsText(f);
    };

    document.querySelectorAll('[data-act]').forEach(el => el.onclick = () => {
      const a = el.dataset.act;
      if (a === 'toggle-hide') { state.hide = !state.hide; save(); render(); }
      else if (a === 'open-add') { ui.formCat = 'TRANSPORT'; ui.formMethod = 'CASH'; ui.formFixed = false; ui.formDate = ''; ui.modal = 'add'; render(); }
      else if (a === 'open-budget') { ui.modal = 'budget'; render(); }
      else if (a === 'close-m') { ui.modal = null; render(); }
      else if (a === 'save-budget') { state.monthlyBudget = Math.max(0, Number(document.getElementById('bInp').value || 0)); ui.modal = null; save(); render(); }
      else if (a === 'add-cat') {
        const v = document.getElementById('newCatInp').value.trim();
        if (v && !state.customCats.includes(v)) { state.customCats.push(v); save(); render(); }
      }
      else if (a === 'save-exp') {
        const amt = Number(document.getElementById('eAmt').value || 0);
        if (amt <= 0) return;
        const title = document.getElementById('eTitle').value.trim() || catName(ui.formCat);
        const fixed = !!document.getElementById('eFixed').checked;
        const note = document.getElementById('eNote').value.trim();
        const dVal = document.getElementById('eDate').value;
        const at = dVal ? new Date(dVal + 'T12:00:00').getTime() : Date.now();
        const id = el.dataset.id ? Number(el.dataset.id) : Date.now();
        const idx = state.expenses.findIndex(x => x.id === id);
        const obj = { id, cat: ui.formCat, title, amount: amt, method: ui.formMethod, fixed, note, at };
        if (idx >= 0) state.expenses[idx] = obj; else state.expenses.unshift(obj);
        state.expenses.sort((a, b) => b.at - a.at);
        ui.modal = null; save(); render();
      }
      else if (a === 'del-exp') {
        state.expenses = state.expenses.filter(x => String(x.id) !== el.dataset.id);
        ui.modal = null; save(); render();
      }
      else if (a === 'print') { window.print(); }
      else if (a === 'csv') {
        const [p0, p1] = periodRange(ui.period);
        const list = state.expenses.filter(e => e.at >= p0 && e.at <= p1);
        const rows = [['Date', 'Category', 'Description', 'Method', 'Fixed', 'Amount', 'Note'], ...list.map(e => [fmtDate(e.at), catName(e.cat), e.title, methodName(e.method), e.fixed ? 'Yes' : 'No', e.amount, e.note || ''])];
        const csv = '\uFEFF' + rows.map(r => r.map(v => `"${String(v).replace(/"/g, '""')}"`).join(',')).join('\n');
        dl(`expenses_${Date.now()}.csv`, csv, 'text/csv');
      }
      else if (a === 'export-json') {
        dl(`expenses_backup_${Date.now()}.json`, JSON.stringify(state, null, 2), 'application/json');
      }
    });
  }

  function dl(name, content, type) {
    const b = new Blob([content], { type });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(b);
    a.download = name;
    a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 1000);
  }

  if ('serviceWorker' in navigator) navigator.serviceWorker.register('./sw.js').catch(() => {});
  render();
})();
