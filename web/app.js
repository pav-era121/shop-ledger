(() => {
  const STORAGE_KEY = 'shopledger_state_v1';

  const ET_MONTHS_AM = ['መስከረም','ጥቅምት','ኅዳር','ታኅሣሥ','ጥር','የካቲት','መጋቢት','ሚያዝያ','ግንቦት','ሰኔ','ሐምሌ','ነሐሴ','ጳጉሜ'];
  const ET_MONTHS_EN = ['Meskerem','Tikimt','Hidar','Tahsas','Tir','Yekatit','Megabit','Miazia','Ginbot','Sene','Hamle','Nehase','Pagume'];

  function toEthiopian(ms) {
    const d = new Date(ms);
    const y = d.getFullYear(), m = d.getMonth() + 1, day = d.getDate();
    const a = Math.floor((14 - m) / 12);
    const yr = y + 4800 - a;
    const mn = m + 12 * a - 3;
    const jdn = day + Math.floor((153 * mn + 2) / 5) + 365 * yr + Math.floor(yr / 4) - Math.floor(yr / 100) + Math.floor(yr / 400) - 32045;
    const offset = 1723856;
    const r = (jdn - offset) % 1461;
    const n = (r % 365) + 365 * Math.floor(r / 1460);
    const ey = 4 * Math.floor((jdn - offset) / 1461) + Math.floor(r / 365) - Math.floor(r / 1460);
    const em = Math.floor(n / 30) + 1;
    const ed = (n % 30) + 1;
    return { year: ey, month: em, day: ed };
  }

  function fmtDate(ms, state) {
    if (state.prefs.calendar === 'GC') {
      return new Date(ms).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
    }
    const et = toEthiopian(ms);
    const list = state.prefs.lang === 'am' ? ET_MONTHS_AM : ET_MONTHS_EN;
    return `${list[et.month - 1] || ''} ${et.day}, ${et.year}`;
  }

  function fmtMonth(ms, state) {
    if (state.prefs.calendar === 'GC') {
      return new Date(ms).toLocaleDateString('en-US', { month: 'long' });
    }
    const et = toEthiopian(ms);
    const list = state.prefs.lang === 'am' ? ET_MONTHS_AM : ET_MONTHS_EN;
    return list[et.month - 1] || '';
  }

  function fmtTime(ms) {
    return new Date(ms).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: false });
  }

  const STR = {
    am: {
      home: 'መነሻ', reports: 'ሪፖርቶች', sale: 'ሽያጭ', products: 'ዕቃዎች', more: 'ተጨማሪ',
      todaysSales: 'የዛሬ ሽያጭ', cash: 'ጥሬ', credit: 'ዱቤ', bank: 'ባንክ',
      capital: 'ካፒታል', payment: 'ክፍያ', expense: 'ወጪ', profit: 'ትርፍ',
      afterExp: 'ከሁሉም ወጪ በኋላ', unpaidCredit: 'ያልተከፈለ ዱቤ', noDebt: 'ዕዳ የለም',
      stockValue: 'የክምችት ዋጋ', items: 'ዕቃዎች', lowStock: 'ዝቅተኛ ክምችት',
      needsAttn: 'ትኩረት የሚሻ', recentSales: 'የቅርብ ሽያጮች', viewAll: 'ሁሉንም እይ →',
      offlineReady: 'ከመስመር ውጭ ዝግጁ', search: 'ዕቃዎችን ይፈልጉ...',
      all: 'ሁሉም', stockCount: 'ክምችት ቆጠራ', totalStockValue: 'ጠቅላላ የክምችት ዋጋ',
      allHealthy: 'ሁሉም ጤናማ', cost: 'ወጪ', price: 'ዋጋ', add: 'ጨምር',
      save: 'አስቀምጥ', cancel: 'ሰርዝ', delete: 'አጥፋ', newSale: 'አዲስ ሽያጭ',
      completeSale: 'ሽያጭ አጠናቅቅ', discount: 'ቅናሽ', walkIn: 'ያልተመዘገበ ደንበኛ',
      voidSale: 'ሽያጭ ሰርዝ', voided: 'ተሰርዟል',
      today: 'ዛሬ', week: 'በዚህ ሳምንት', month: 'በዚህ ወር', lastMonth: 'ባለፈው ወር', year: 'በዚህ ዓመት', custom: 'ብጁ',
      sales: 'ሽያጭ', grossProfit: 'ጠቅላላ ትርፍ', margin: 'ህዳግ', netProfit: 'ተጣራ ትርፍ', ofSales: 'ከሽያጭ',
      breakEven: 'ብቁ ነጥብ', setup: 'አዘጋጅ ›',
      breakEvenHint: 'ትርፍ ከማግኘትዎ በፊት በየወሩ ምን ያህል መሸጥ እንዳለብዎ ለማየት ቋሚ ወርሃዊ ወጪዎችን (ኪራይ፣ ደመወዝ...) ይጨምሩ።',
      perf: 'የዕቃ አፈጻጸም', perfSub: 'ምርጥ አትራፊዎች እና ቀስ ተንቀሳቃሾች',
      taxSummary: 'የግብር ማጠቃለያ (ተርንኦቨር / ተእታ)', taxSub: 'የሚከፍሉትን ገምተው ለሂሳብ ባለሙያ ላኩ',
      periodExp: 'የዚህ ጊዜ ወጪዎች', cogs: 'የዕቃ ወጪ', transport: 'ትራንስፖርት', otherExp: 'ሌሎች ወጪዎች', expenses: 'ወጪዎች', totalExp: 'ጠቅላላ ወጪ',
      pdf: 'ፒዲኤፍ / አትም', csv: 'ኤክሴል (CSV)',
      business: 'ንግድ', organize: 'ማዋቀር', account: 'መለያ',
      customers: 'ደንበኞች እና ዱቤ', customersSub: 'ቀሪ ሂሳብ፣ ክፍያዎች፣ ደረሰኞች',
      stockCountSub: 'የአካል ቆጠራ እና ልዩነቶች',
      salesHistory: 'የሽያጭ ታሪክ', salesHistorySub: 'ሁሉም ሽያጮች፣ ማስተካከያዎች፣ ደረሰኞች',
      expensesSub: 'ኪራይ፣ ደመወዝ፣ ትራንስፖርት እና ሌሎች',
      purchases: 'ግዢዎች', purchasesSub: 'መሙላቶች፣ ለአቅራቢ የሚከፈሉት',
      closeShift: 'ፈረቃ ዝጋ', closeShiftSub: 'መሳቢያ ቆጥረው ጥሬ ገንዘብ ያስተርቁ',
      shiftHistory: 'የፈረቃ ታሪክ', shiftHistorySub: 'ያለፉት እይታ — ማን ቆጠረ፣ ልዩነቶች',
      categories: 'ምድቦች', brands: 'ብራንዶች', suppliers: 'አቅራቢዎች',
      users: 'ተጠቃሚዎች እና ሚናዎች', capitalFin: 'ካፒታል እና ፋይናንስ',
      activityLog: 'የእንቅስቃሴ መዝገብ', backup: 'ምትኬ እና ዳግም ማስመለስ', settings: 'ቅንብሮች እና መገለጫ',
      downloadApk: 'አንድሮይድ መተግበሪያ አውርድ (.APK)',
      privacyNote: 'መረጃዎ ሁልጊዜ የእርስዎ ነው — ሙሉ በሙሉ በመሳሪያዎ ላይ ከመስመር ውጭ ይሰራል፣ ያለ ምንም ገደብ።'
    },
    en: {
      home: 'Home', reports: 'Reports', sale: 'Sale', products: 'Products', more: 'More',
      todaysSales: "Today's Sales", cash: 'Cash', credit: 'Credit', bank: 'Bank',
      capital: 'Capital', payment: 'Payment', expense: 'Expense', profit: 'Profit',
      afterExp: 'After all expenses', unpaidCredit: 'Unpaid Credit', noDebt: 'No debt',
      stockValue: 'Stock Value', items: 'items', lowStock: 'Low Stock',
      needsAttn: 'Needs Attention', recentSales: 'Recent Sales', viewAll: 'View all →',
      offlineReady: 'Offline Ready', search: 'Search products...',
      all: 'All', stockCount: 'Stock Count', totalStockValue: 'Total Stock Value',
      allHealthy: 'All healthy', cost: 'Cost', price: 'Price', add: 'Add',
      save: 'Save', cancel: 'Cancel', delete: 'Delete', newSale: 'New Sale',
      completeSale: 'Complete Sale', discount: 'Discount', walkIn: 'Walk-in Customer',
      voidSale: 'Void Sale', voided: 'Voided',
      today: 'Today', week: 'This Week', month: 'This Month', lastMonth: 'Last Month', year: 'This Year', custom: 'Custom',
      sales: 'Sales', grossProfit: 'Gross Profit', margin: 'Margin', netProfit: 'Net Profit', ofSales: 'of sales',
      breakEven: 'Break-even Point', setup: 'Set up ›',
      breakEvenHint: 'Add fixed monthly expenses (rent, salaries...) to see how much you must sell each month before making a profit.',
      perf: 'Product Performance', perfSub: 'Top earners & slow movers',
      taxSummary: 'Tax Summary (Turnover / VAT)', taxSub: 'Estimate taxes owed and export for your accountant',
      periodExp: 'Period Expenses', cogs: 'Cost of Goods', transport: 'Transport', otherExp: 'Other Expenses', expenses: 'Expenses', totalExp: 'Total Expenses',
      pdf: 'PDF / Print', csv: 'Excel (CSV)',
      business: 'Business', organize: 'Organize', account: 'Account',
      customers: 'Customers & Credit', customersSub: 'Balances, repayments, receipts',
      stockCountSub: 'Physical counts and variances',
      salesHistory: 'Sales History', salesHistorySub: 'All sales, voids, receipts',
      expensesSub: 'Rent, salaries, transport and more',
      purchases: 'Purchases', purchasesSub: 'Restocks and supplier payments',
      closeShift: 'Close Shift', closeShiftSub: 'Count drawer and reconcile cash',
      shiftHistory: 'Shift History', shiftHistorySub: 'Past shifts, cash counts, variances',
      categories: 'Categories', brands: 'Brands', suppliers: 'Suppliers',
      users: 'Users & Roles', capitalFin: 'Capital & Finance',
      activityLog: 'Activity Log', backup: 'Backup & Restore', settings: 'Settings & Profile',
      downloadApk: 'Download Android App (.APK)',
      privacyNote: 'Your data is always yours — works 100% offline on your device with zero paywalls.'
    }
  };

  function defaultState() {
    return {
      prefs: { lang: 'am', calendar: 'ET', hide: false, activeStaff: 'Owner' },
      shop: { name: 'Main', branch: 'Beya', taxType: 'TURNOVER', taxRate: 2, fixedMonthly: 0 },
      products: [],
      customers: [],
      sales: [],
      creditPayments: [],
      expenses: [],
      purchases: [],
      capital: [],
      stockCounts: [],
      shifts: [{ id: 1, openedBy: 'Owner', openedAt: Date.now(), openingCash: 0, status: 'OPEN' }],
      categories: [],
      brands: [],
      suppliers: [],
      staff: [{ id: 1, name: 'Owner', role: 'OWNER' }],
      logs: []
    };
  }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return defaultState();
      return { ...defaultState(), ...JSON.parse(raw) };
    } catch {
      return defaultState();
    }
  }

  let state = loadState();
  let ui = {
    tab: 'home',
    sub: null,
    period: 'today',
    customStart: null,
    customEnd: null,
    search: '',
    lowOnly: false,
    cart: {},
    saleMethod: 'CASH',
    saleCustomerId: null,
    saleDiscount: '',
    modal: null,
    perfSlow: false
  };

  function save() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  }

  function addLog(type, desc) {
    state.logs.unshift({ id: Date.now() + Math.random(), actor: state.prefs.activeStaff, type, desc, at: Date.now() });
    if (state.logs.length > 200) state.logs.length = 200;
  }

  function esc(v) {
    return String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }

  function money(n, prefix = false) {
    if (state.prefs.hide) return '••••';
    const val = Number(n || 0);
    const num = Number.isInteger(val) ? val.toLocaleString('en-US') : val.toLocaleString('en-US', { maximumFractionDigits: 2 });
    const unit = state.prefs.lang === 'am' ? 'ብር' : 'ETB';
    return prefix ? `${unit} ${num}` : `${num} ${unit}`;
  }

  function periodRange() {
    const now = Date.now();
    const d = new Date();
    d.setHours(0, 0, 0, 0);
    const todayStart = d.getTime();
    if (ui.period === 'today') return [todayStart, now];
    if (ui.period === 'week') {
      const day = (d.getDay() + 6) % 7;
      return [todayStart - day * 86400000, now];
    }
    if (ui.period === 'month') {
      return [new Date(d.getFullYear(), d.getMonth(), 1).getTime(), now];
    }
    if (ui.period === 'lastMonth') {
      const s = new Date(d.getFullYear(), d.getMonth() - 1, 1).getTime();
      const e = new Date(d.getFullYear(), d.getMonth(), 1).getTime() - 1;
      return [s, e];
    }
    if (ui.period === 'year') {
      return [new Date(d.getFullYear(), 0, 1).getTime(), now];
    }
    return [ui.customStart || todayStart - 7 * 86400000, ui.customEnd || now];
  }

  function render() {
    const s = STR[state.prefs.lang];
    const root = document.getElementById('app');
    if (ui.sub) {
      root.innerHTML = renderSubScreen(s) + renderModal(s);
    } else {
      root.innerHTML = renderTopBar(s) + `<div class="main-content">${renderMainTab(s)}</div>` + renderBottomNav(s) + renderModal(s);
    }
    bindEvents();
  }

  function renderTopBar(s) {
    const title = ui.tab === 'home' ? s.home : ui.tab === 'reports' ? s.reports : ui.tab === 'products' ? s.products : s.more;
    const sub = ui.tab === 'home'
      ? `${esc(state.shop.name)} · ${esc(state.shop.branch)} · ${fmtDate(Date.now(), state)}`
      : ui.tab === 'products'
        ? `${esc(state.shop.name)} · ${state.products.length} ${s.items}`
        : `${esc(state.shop.name)} · ${esc(state.shop.branch)}`;
    return `
      <div class="top-bar">
        <div>
          <div class="top-title">${title}</div>
          <div class="top-sub" data-act="open-settings">${sub} ⌄</div>
        </div>
        <div class="top-actions">
          <button class="icon-pill" data-act="toggle-hide" title="Privacy">${state.prefs.hide ? '🙈' : '👁'}</button>
          <button class="status-pill" data-act="open-backup"><span class="dot-online"></span>${s.offlineReady}</button>
        </div>
      </div>`;
  }

  function renderBottomNav(s) {
    return `
      <div class="bottom-nav">
        <button class="nav-item ${ui.tab === 'home' ? 'active' : ''}" data-tab="home"><span>🏠</span><span>${s.home}</span></button>
        <button class="nav-item ${ui.tab === 'reports' ? 'active' : ''}" data-tab="reports"><span>📊</span><span>${s.reports}</span></button>
        <button class="nav-fab" data-sub="newSale">+</button>
        <button class="nav-item ${ui.tab === 'products' ? 'active' : ''}" data-tab="products"><span>📦</span><span>${s.products}</span></button>
        <button class="nav-item ${ui.tab === 'more' ? 'active' : ''}" data-tab="more"><span>⊞</span><span>${s.more}</span></button>
      </div>`;
  }

  function renderMainTab(s) {
    if (ui.tab === 'home') return renderHome(s);
    if (ui.tab === 'reports') return renderReports(s);
    if (ui.tab === 'products') return renderProducts(s);
    return renderMore(s);
  }

  function renderHome(s) {
    const startToday = new Date(); startToday.setHours(0, 0, 0, 0);
    const t0 = startToday.getTime();
    const active = state.sales.filter((x) => !x.voided);
    const todaySales = active.filter((x) => x.at >= t0);
    const todayTotal = todaySales.reduce((a, b) => a + b.total, 0);
    const todayCash = todaySales.filter((x) => x.method !== 'CREDIT').reduce((a, b) => a + b.total, 0);
    const todayCredit = todaySales.filter((x) => x.method === 'CREDIT').reduce((a, b) => a + b.total, 0);

    const gross = active.reduce((a, b) => a + (b.total - b.cost), 0);
    const expTotal = state.expenses.reduce((a, b) => a + b.amount, 0);
    const netProfit = gross - expTotal;
    const unpaid = state.customers.reduce((a, b) => a + (b.credit || 0), 0);
    const stockVal = state.products.reduce((a, b) => a + (b.cost * Math.max(0, b.qty)), 0);
    const lowList = state.products.filter((p) => p.qty <= (p.threshold ?? 5));

    const bars = [];
    for (let i = 6; i >= 0; i--) {
      const b0 = t0 - i * 86400000;
      const b1 = b0 + 86400000;
      bars.push(active.filter((x) => x.at >= b0 && x.at < b1).reduce((a, b) => a + b.total, 0));
    }
    const maxB = Math.max(1, ...bars);

    return `
      <div class="hero-card">
        <div>
          <div style="font-size:13px;opacity:0.85">${s.todaysSales}</div>
          <div class="hero-amount">${money(todayTotal, true)}</div>
          <div class="hero-legend">
            <span class="legend-item"><span class="dot" style="background:#34D399"></span>${s.cash}: ${state.prefs.hide ? '••••' : todayCash.toLocaleString()}</span>
            <span class="legend-item"><span class="dot" style="background:#D69A1A"></span>${s.credit}: ${state.prefs.hide ? '••••' : todayCredit.toLocaleString()}</span>
          </div>
        </div>
        <div style="text-align:center">
          <div class="mini-bars">
            ${bars.map((v, i) => `<div class="mini-bar ${i === 6 ? 'active' : ''}" style="height:${Math.max(8, Math.round((v / maxB) * 50))}px"></div>`).join('')}
          </div>
          <div style="font-size:11px;opacity:0.7;margin-top:4px">7</div>
        </div>
      </div>

      <div class="quick-grid">
        <div class="card card-clickable quick-tile" data-sub="capital"><div class="soft-icon">🏛</div><span>${s.capital}</span></div>
        <div class="card card-clickable quick-tile" data-sub="customers"><div class="soft-icon">💵</div><span>${s.payment}</span></div>
        <div class="card card-clickable quick-tile" data-sub="expenses"><div class="soft-icon">⬇</div><span>${s.expense}</span></div>
        <div class="card card-clickable quick-tile" data-tab="products"><div class="soft-icon">📦</div><span>${s.products}</span></div>
      </div>

      <div class="grid-2">
        <div class="card card-clickable" data-tab="reports">
          <div class="kpi-title">${s.profit}</div>
          <div class="kpi-val">${money(netProfit)}</div>
          <div class="kpi-sub"><span class="dot" style="background:${netProfit >= 0 ? '#146C3E' : '#C62828'}"></span>${s.afterExp}</div>
        </div>
        <div class="card card-clickable" data-sub="customers">
          <div class="kpi-title">${s.unpaidCredit}</div>
          <div class="kpi-val">${money(unpaid)}</div>
          <div class="kpi-sub"><span class="dot" style="background:${unpaid === 0 ? '#146C3E' : '#D69A1A'}"></span>${unpaid === 0 ? s.noDebt : s.customers}</div>
        </div>
        <div class="card card-clickable" data-tab="products">
          <div class="kpi-title">${s.stockValue}</div>
          <div class="kpi-val">${money(stockVal)}</div>
          <div class="kpi-sub"><span class="dot" style="background:#9BA09B"></span>${state.products.length} ${s.items}</div>
        </div>
        <div class="card card-clickable" data-tab="products">
          <div class="kpi-title">${s.lowStock}</div>
          <div class="kpi-val">${lowList.length} ${s.items}</div>
          <div class="kpi-sub"><span class="dot" style="background:${lowList.length ? '#D69A1A' : '#146C3E'}"></span>${lowList.length ? esc(lowList.slice(0, 2).map((p) => p.name).join(', ')) : s.allHealthy}</div>
        </div>
      </div>

      ${lowList.length ? `
        <div class="section-header"><span>${s.needsAttn}</span></div>
        <div class="list-stack">
          <div class="card card-clickable row-between" data-tab="products">
            <div style="display:flex;align-items:center;gap:10px">
              <span class="dot" style="background:#D69A1A"></span>
              <div>
                <div style="font-weight:600;font-size:14px">${lowList.length} ${s.lowStock}</div>
                <div class="muted">${esc(lowList.slice(0, 3).map((p) => p.name).join(', '))}</div>
              </div>
            </div>
            <span class="muted">›</span>
          </div>
        </div>` : ''}

      <div class="section-header">
        <span>${s.recentSales}</span>
        <button class="link-btn" data-sub="salesHistory">${s.viewAll}</button>
      </div>
      <div class="list-stack">
        ${state.sales.length === 0
          ? `<div class="card muted" style="text-align:center;padding:20px">${state.prefs.lang === 'am' ? 'ገና ምንም ሽያጭ የለም። + በመንካት ይሽጡ!' : 'No sales yet. Tap + below to sell!'}</div>`
          : state.sales.slice(0, 6).map((x) => renderSaleRow(x, s)).join('')}
      </div>`;
  }

  function renderSaleRow(sale, s) {
    const payLabel = sale.method === 'CREDIT' ? s.credit : sale.method === 'BANK' ? s.bank : s.cash;
    const dot = sale.voided ? '#9BA09B' : sale.method === 'CREDIT' ? '#D69A1A' : '#146C3E';
    const count = (sale.items || []).reduce((a, b) => a + b.qty, 0);
    return `
      <div class="card card-clickable row-between" data-sale-id="${sale.id}">
        <div style="display:flex;align-items:center;gap:10px;min-width:0">
          <span class="dot" style="background:${dot}"></span>
          <div style="min-width:0">
            <div class="${sale.voided ? 'strike' : ''}" style="font-weight:600;font-size:14px">${esc(sale.customerLabel || s.walkIn)}</div>
            <div class="muted ${sale.voided ? 'strike' : ''}">${fmtTime(sale.at)} · ${count} ${s.items} · ${payLabel}</div>
          </div>
        </div>
        <div class="${sale.voided ? 'strike' : ''}" style="font-weight:700;font-size:14px;white-space:nowrap">${money(sale.total, true)}</div>
      </div>`;
  }

  function renderProducts(s) {
    const q = ui.search.toLowerCase();
    const list = state.products.filter((p) => {
      const mQ = !q || p.name.toLowerCase().includes(q) || (p.barcode || '').toLowerCase().includes(q);
      const mL = !ui.lowOnly || p.qty <= (p.threshold ?? 5);
      return mQ && mL;
    });
    const stockVal = state.products.reduce((a, b) => a + (b.cost * Math.max(0, b.qty)), 0);
    const lowCount = state.products.filter((p) => p.qty <= (p.threshold ?? 5)).length;

    return `
      <div class="pad" style="display:flex;flex-direction:column;gap:10px">
        <input class="input" id="prodSearch" placeholder="${s.search}" value="${esc(ui.search)}" />
        <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap">
          <button class="chip ${ui.lowOnly ? 'active' : ''}" data-act="toggle-low">${ui.lowOnly ? `${s.lowStock} (${lowCount})` : s.all}</button>
          <button class="chip" data-sub="stockCount">📋 ${s.stockCount}</button>
          <button class="btn btn-primary" style="margin-left:auto;padding:8px 14px" data-act="add-product">+ ${s.add}</button>
        </div>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px">
          <div class="card"><div class="kpi-title">${s.totalStockValue}</div><div class="kpi-val">${money(stockVal)}</div><div class="muted">${state.products.length} ${s.items}</div></div>
          <div class="card"><div class="kpi-title">${s.lowStock}</div><div class="kpi-val" style="color:${lowCount ? '#D69A1A' : 'inherit'}">${lowCount} ${s.items}</div><div class="muted">${lowCount ? s.needsAttn : s.allHealthy}</div></div>
        </div>
        ${list.map((p) => `
          <div class="card card-clickable row-between" data-edit-product="${p.id}">
            <div>
              <div style="font-weight:600;font-size:15px">${esc(p.name)}</div>
              <div class="muted">${s.cost} ${state.prefs.hide ? '••••' : p.cost} · ${s.price} ${money(p.price)}</div>
            </div>
            <div style="text-align:right">
              <div style="font-weight:700;font-size:16px;color:${p.qty <= (p.threshold ?? 5) ? '#D69A1A' : 'inherit'}">${p.qty}</div>
              <div class="muted">${esc(p.unit || 'በእ')}</div>
            </div>
          </div>`).join('')}
      </div>`;
  }

  function renderReports(s) {
    const [p0, p1] = periodRange();
    const sales = state.sales.filter((x) => !x.voided && x.at >= p0 && x.at <= p1);
    const exps = state.expenses.filter((x) => x.at >= p0 && x.at <= p1);
    const totalSales = sales.reduce((a, b) => a + b.total, 0);
    const totalCogs = sales.reduce((a, b) => a + b.cost, 0);
    const gross = totalSales - totalCogs;
    const grossPct = totalSales > 0 ? Math.round((gross / totalSales) * 100) : 0;
    const transExp = exps.filter((x) => x.category === 'TRANSPORT').reduce((a, b) => a + b.amount, 0);
    const opExp = exps.reduce((a, b) => a + b.amount, 0);
    const otherExp = Math.max(0, opExp - transExp);
    const net = gross - opExp;
    const netPct = totalSales > 0 ? Math.round((net / totalSales) * 100) : 0;

    const hours = [8, 10, 12, 14, 16, 18, 20, 22];
    const buckets = ui.period === 'today'
      ? hours.map((h) => [String(h), sales.filter((x) => { const hr = new Date(x.at).getHours(); return hr >= h - 1 && hr <= h; }).reduce((a, b) => a + b.total, 0)])
      : Array.from({ length: 8 }, (_, i) => {
          const step = Math.max(1, Math.floor((p1 - p0) / 8));
          const bs = p0 + i * step;
          const be = i === 7 ? p1 : bs + step;
          return [String(i + 1), sales.filter((x) => x.at >= bs && x.at <= be).reduce((a, b) => a + b.total, 0)];
        });
    const maxV = Math.max(1, ...buckets.map((b) => b[1]));

    const fixedM = Number(state.shop.fixedMonthly || 0);
    const mStart = new Date(new Date().getFullYear(), new Date().getMonth(), 1).getTime();
    const mSales = state.sales.filter((x) => !x.voided && x.at >= mStart).reduce((a, b) => a + b.total, 0);
    const ratio = grossPct > 1 ? grossPct / 100 : 0.25;
    const beTarget = fixedM > 0 ? fixedM / ratio : 0;

    const periods = [
      ['today', s.today], ['week', s.week], ['month', s.month],
      ['lastMonth', s.lastMonth], ['year', s.year], ['custom', s.custom]
    ];

    return `
      <div class="chips-scroll">
        ${periods.map(([k, lbl]) => `<button class="chip ${ui.period === k ? 'active' : ''}" data-period="${k}">${lbl}</button>`).join('')}
      </div>
      <div class="list-stack">
        <div class="card">
          <div class="row-between"><span class="muted">${s.sales}</span><span class="muted">${sales.length}</span></div>
          <div style="font-size:26px;font-weight:700;margin-top:6px">${money(totalSales, true)}</div>
          <div class="chart-bars">
            ${buckets.map(([lbl, val]) => `
              <div class="chart-col">
                <div class="chart-bar-fill" style="height:${Math.max(5, Math.round((val / maxV) * 58))}px;opacity:${val > 0 ? 1 : 0.3}"></div>
                <span style="font-size:10px;color:#9BA09B">${lbl}</span>
              </div>`).join('')}
          </div>
        </div>

        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px">
          <div class="card">
            <div class="kpi-title">${s.grossProfit}</div>
            <div class="kpi-val" style="color:#146C3E">${state.prefs.hide ? '••••' : gross.toLocaleString()}</div>
            <span class="badge">${grossPct}% ${s.margin}</span>
          </div>
          <div class="card">
            <div class="kpi-title">${s.netProfit}</div>
            <div class="kpi-val" style="color:${net >= 0 ? '#146C3E' : '#C62828'}">${state.prefs.hide ? '••••' : net.toLocaleString()}</div>
            <span class="badge" style="background:#F0F1EC;color:#6B726B">${netPct}% ${s.ofSales}</span>
          </div>
        </div>

        <div class="card card-clickable" data-act="setup-breakeven">
          <div class="row-between">
            <strong>${s.breakEven} · ${fmtMonth(Date.now(), state)}</strong>
            <span style="color:#146C3E;font-weight:600;font-size:13px">${s.setup}</span>
          </div>
          <div class="muted" style="margin-top:6px;line-height:1.4">
            ${fixedM <= 0 ? s.breakEvenHint : `${money(mSales)} / ${money(beTarget)}`}
          </div>
        </div>

        <div class="card card-clickable row-between" data-sub="perf">
          <div style="display:flex;align-items:center;gap:12px">
            <div class="soft-icon">📊</div>
            <div><div style="font-weight:600">${s.perf}</div><div class="muted">${s.perfSub}</div></div>
          </div>
          <span class="muted">›</span>
        </div>

        <div class="card card-clickable row-between" data-sub="settings">
          <div style="display:flex;align-items:center;gap:12px">
            <div class="soft-icon">🏷</div>
            <div>
              <div style="font-weight:600">${s.taxSummary}</div>
              <div class="muted">${state.shop.taxType === 'NONE' ? s.taxSub : `${state.shop.taxType} (${state.shop.taxRate}%): ${money(totalSales * (state.shop.taxRate / 100))}`}</div>
            </div>
          </div>
          <span class="muted">›</span>
        </div>

        <div class="card" style="display:flex;flex-direction:column;gap:8px">
          <div class="muted" style="font-weight:600">${s.periodExp}</div>
          <div class="row-between"><span>${s.cogs}</span><strong>${money(totalCogs, true)}</strong></div>
          <div class="row-between"><span>${s.transport}</span><strong>${money(transExp, true)}</strong></div>
          <div class="row-between"><span>${s.otherExp}</span><strong>${money(otherExp, true)}</strong></div>
          <div class="row-between"><span>${s.expenses}</span><strong>${money(opExp, true)}</strong></div>
          <hr style="border:none;border-top:1px solid #E6E8DF;width:100%" />
          <div class="row-between"><strong>${s.totalExp}</strong><strong>${money(totalCogs + opExp, true)}</strong></div>
        </div>

        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px" class="no-print">
          <button class="card card-clickable" style="font-weight:600;color:#C62828" data-act="print-pdf">⬇ ${s.pdf}</button>
          <button class="card card-clickable" style="font-weight:600;color:#146C3E" data-act="export-csv">⬇ ${s.csv}</button>
        </div>
      </div>`;
  }

  function renderMore(s) {
    const row = (icon, title, sub, subRoute, tab) => `
      <div class="menu-row" ${subRoute ? `data-sub="${subRoute}"` : `data-tab="${tab}"`}>
        <div class="soft-icon">${icon}</div>
        <div style="flex:1"><div style="font-weight:600;font-size:15px">${title}</div><div class="muted">${sub}</div></div>
        <span class="muted">›</span>
      </div>`;
    return `
      <div class="section-header"><span>${s.business}</span></div>
      <div class="menu-group">
        ${row('👥', s.customers, s.customersSub, 'customers')}
        ${row('📦', s.products, `${s.cost}, ${s.stockValue}`, null, 'products')}
        ${row('📋', s.stockCount, s.stockCountSub, 'stockCount')}
        ${row('🕒', s.salesHistory, s.salesHistorySub, 'salesHistory')}
        ${row('💵', s.expenses, s.expensesSub, 'expenses')}
        ${row('🚚', s.purchases, s.purchasesSub, 'purchases')}
        ${row('🧾', s.closeShift, s.closeShiftSub, 'closeShift')}
        ${row('📦', s.shiftHistory, s.shiftHistorySub, 'shiftHistory')}
      </div>
      <div class="section-header"><span>${s.organize}</span></div>
      <div class="menu-group">
        ${row('⊞', s.categories, s.categories, 'categories')}
        ${row('🏷', s.brands, s.brands, 'brands')}
        ${row('🚚', s.suppliers, s.suppliers, 'suppliers')}
      </div>
      <div class="section-header"><span>${s.account}</span></div>
      <div class="menu-group">
        ${row('👥', s.users, s.users, 'users')}
        ${row('🏛', s.capitalFin, s.capitalFin, 'capital')}
        ${row('🕒', s.activityLog, s.activityLog, 'logs')}
        ${row('🔄', s.backup, s.backup, 'backup')}
        ${row('⚙', s.settings, s.settings, 'settings')}
        <a class="menu-row" href="./download/shop-ledger.apk" download="shop-ledger.apk" style="text-decoration:none;color:inherit">
          <div class="soft-icon">📱</div>
          <div style="flex:1"><div style="font-weight:600;font-size:15px">${s.downloadApk}</div><div class="muted">Android APK (17 MB)</div></div>
          <span class="muted">⬇</span>
        </a>
      </div>
      <div class="pad muted" style="font-size:11px;line-height:1.4">🛡 ${s.privacyNote}</div>`;
  }

  function renderSubScreen(s) {
    const top = (title, rightHtml = '') => `
      <div class="top-bar">
        <div style="display:flex;align-items:center;gap:10px">
          <button class="icon-pill" data-act="back">←</button>
          <div class="top-title">${title}</div>
        </div>
        <div>${rightHtml}</div>
      </div>`;

    if (ui.sub === 'newSale') {
      const items = Object.entries(ui.cart).filter(([, q]) => q > 0).map(([id, q]) => {
        const p = state.products.find((x) => String(x.id) === String(id));
        return p ? { p, qty: q, line: p.price * q, cost: p.cost * q } : null;
      }).filter(Boolean);
      const sub = items.reduce((a, b) => a + b.line, 0);
      const disc = Math.min(sub, Math.max(0, Number(ui.saleDiscount || 0)));
      const tax = state.shop.taxType === 'NONE' ? 0 : (sub - disc) * (state.shop.taxRate / 100);
      const tot = Math.max(0, sub - disc + tax);
      const q = ui.search.toLowerCase();
      const prods = state.products.filter((p) => !q || p.name.toLowerCase().includes(q) || (p.barcode || '').toLowerCase().includes(q));

      return top(s.newSale) + `
        <div class="main-content pad" style="display:flex;flex-direction:column;gap:10px;padding-bottom:210px">
          <input class="input" id="prodSearch" placeholder="${s.search}" value="${esc(ui.search)}" />
          ${items.length ? `<div class="card" style="display:flex;flex-direction:column;gap:8px">
            <strong>${s.sale} (${items.reduce((a, b) => a + b.qty, 0)})</strong>
            ${items.map((it) => `
              <div class="row-between">
                <span style="flex:1">${esc(it.p.name)}</span>
                <button class="btn btn-outline" style="padding:4px 10px" data-cart-dec="${it.p.id}">-</button>
                <strong>${it.qty}</strong>
                <button class="btn btn-outline" style="padding:4px 10px" data-cart-inc="${it.p.id}">+</button>
                <span style="min-width:70px;text-align:right">${money(it.line)}</span>
              </div>`).join('')}
          </div>` : ''}
          ${prods.map((p) => {
            const c = ui.cart[p.id] || 0;
            return `
              <div class="card card-clickable row-between" data-cart-inc="${p.id}">
                <div><div style="font-weight:600">${esc(p.name)}</div><div class="muted">${money(p.price)} · ${p.qty} ${esc(p.unit || 'በእ')}</div></div>
                ${c ? `<span class="badge">×${c}</span>` : `<span style="color:#146C3E;font-weight:700">+</span>`}
              </div>`;
          }).join('')}
        </div>
        <div class="bottom-nav" style="flex-direction:column;align-items:stretch;gap:8px;padding:12px 16px">
          <div style="display:flex;gap:6px">
            ${[['CASH', s.cash], ['CREDIT', s.credit], ['BANK', s.bank]].map(([m, lbl]) => `
              <button class="chip ${ui.saleMethod === m ? 'active' : ''}" style="flex:1" data-sale-method="${m}">${lbl}</button>`).join('')}
          </div>
          <div style="display:flex;gap:8px">
            <select class="input" id="saleCustSelect" style="flex:1">
              <option value="">${s.walkIn}</option>
              ${state.customers.map((c) => `<option value="${c.id}" ${String(ui.saleCustomerId) === String(c.id) ? 'selected' : ''}>${esc(c.name)}</option>`).join('')}
            </select>
            <input class="input" id="saleDisc" style="width:100px" type="number" placeholder="${s.discount}" value="${esc(ui.saleDiscount)}" />
          </div>
          <button class="btn btn-primary" ${!items.length || (ui.saleMethod === 'CREDIT' && !ui.saleCustomerId) ? 'disabled style="opacity:0.5"' : ''} data-act="finish-sale">
            ${s.completeSale} · ${money(tot)}
          </button>
        </div>`;
    }

    if (ui.sub === 'customers') {
      const totalDebt = state.customers.reduce((a, b) => a + (b.credit || 0), 0);
      return top(s.customers, `<button class="icon-pill" data-act="add-customer">+</button>`) + `
        <div class="main-content pad" style="display:flex;flex-direction:column;gap:10px">
          <div class="card"><div class="kpi-title">${s.unpaidCredit}</div><div class="kpi-val" style="color:${totalDebt ? '#D69A1A' : '#146C3E'}">${money(totalDebt)}</div></div>
          ${state.customers.map((c) => `
            <div class="card row-between">
              <div><div style="font-weight:600">${esc(c.name)}</div><div class="muted">${esc(c.phone || '')}</div></div>
              <div style="text-align:right">
                <div style="font-weight:700;color:${c.credit > 0 ? '#D69A1A' : '#146C3E'}">${money(c.credit)}</div>
                ${c.credit > 0 ? `<button class="link-btn" data-pay-cust="${c.id}">${s.payment}</button>` : ''}
              </div>
            </div>`).join('')}
        </div>`;
    }

    if (ui.sub === 'salesHistory') {
      return top(s.salesHistory) + `<div class="main-content pad list-stack">${state.sales.map((x) => renderSaleRow(x, s)).join('')}</div>`;
    }

    if (ui.sub === 'expenses') {
      const tot = state.expenses.reduce((a, b) => a + b.amount, 0);
      return top(s.expenses, `<button class="icon-pill" data-act="add-expense">+</button>`) + `
        <div class="main-content pad" style="display:flex;flex-direction:column;gap:10px">
          <div class="card"><div class="kpi-title">${s.totalExp}</div><div class="kpi-val">${money(tot)}</div></div>
          ${state.expenses.map((e) => `
            <div class="card row-between">
              <div><div style="font-weight:600">${esc(e.title)}</div><div class="muted">${esc(e.category)} · ${fmtDate(e.at, state)}</div></div>
              <div style="display:flex;align-items:center;gap:8px"><strong style="color:#C62828">${money(e.amount)}</strong><button class="btn btn-outline" style="padding:4px 8px" data-del-exp="${e.id}">🗑</button></div>
            </div>`).join('')}
        </div>`;
    }

    if (ui.sub === 'purchases') {
      return top(s.purchases, `<button class="icon-pill" data-act="add-purchase">+</button>`) + `
        <div class="main-content pad" style="display:flex;flex-direction:column;gap:10px">
          ${state.purchases.map((p) => `
            <div class="card">
              <div class="row-between"><strong>${esc(p.supplierName)}</strong><strong>${money(p.total)}</strong></div>
              <div class="muted">${esc(p.productName)} ×${p.qty} · ${fmtDate(p.at, state)}</div>
            </div>`).join('')}
        </div>`;
    }

    if (ui.sub === 'stockCount') {
      return top(s.stockCount) + `
        <div class="main-content pad" style="display:flex;flex-direction:column;gap:8px;padding-bottom:90px">
          ${state.products.map((p) => `
            <div class="card row-between">
              <div><div style="font-weight:600">${esc(p.name)}</div><div class="muted">System: ${p.qty}</div></div>
              <input class="input" style="width:90px" type="number" data-sc-prod="${p.id}" value="${p.qty}" />
            </div>`).join('')}
        </div>
        <div class="bottom-nav" style="padding:12px 16px"><button class="btn btn-primary" style="width:100%" data-act="apply-stock-count">${s.save} & Apply</button></div>`;
    }

    if (ui.sub === 'capital') {
      const net = state.capital.reduce((a, c) => a + (c.type === 'DEPOSIT' ? c.amount : -c.amount), 0);
      return top(s.capitalFin, `<button class="icon-pill" data-act="add-capital">+</button>`) + `
        <div class="main-content pad" style="display:flex;flex-direction:column;gap:10px">
          <div class="card"><div class="kpi-title">${s.capital}</div><div class="kpi-val" style="color:#146C3E">${money(net)}</div></div>
          ${state.capital.map((c) => `
            <div class="card row-between">
              <div><div style="font-weight:600">${esc(c.source)}</div><div class="muted">${fmtDate(c.at, state)}</div></div>
              <strong style="color:${c.type === 'DEPOSIT' ? '#146C3E' : '#C62828'}">${c.type === 'DEPOSIT' ? '+' : '-'}${money(c.amount)}</strong>
            </div>`).join('')}
        </div>`;
    }

    if (ui.sub === 'closeShift') {
      const open = state.shifts.find((sh) => sh.status === 'OPEN') || state.shifts[0];
      const cashSales = state.sales.filter((x) => !x.voided && x.at >= open.openedAt && x.method === 'CASH').reduce((a, b) => a + b.total, 0);
      const exps = state.expenses.filter((x) => x.at >= open.openedAt).reduce((a, b) => a + b.amount, 0);
      const expected = (open.openingCash || 0) + cashSales - exps;
      return top(s.closeShift) + `
        <div class="main-content pad" style="display:flex;flex-direction:column;gap:10px">
          <div class="card" style="display:flex;flex-direction:column;gap:8px">
            <strong>Shift #${open.id}</strong>
            <div class="row-between"><span>Opening</span><strong>${money(open.openingCash)}</strong></div>
            <div class="row-between"><span>${s.cash} ${s.sales}</span><strong>${money(cashSales)}</strong></div>
            <div class="row-between"><span>${s.expenses}</span><strong>${money(exps)}</strong></div>
            <div class="row-between"><strong>Expected</strong><strong>${money(expected)}</strong></div>
          </div>
          <input class="input" id="shiftCounted" type="number" value="${expected}" placeholder="Counted Cash" />
          <input class="input" id="shiftNextOpen" type="number" value="0" placeholder="Next Opening Float" />
          <button class="btn btn-primary" data-act="do-close-shift" data-expected="${expected}">${s.closeShift}</button>
        </div>`;
    }

    if (ui.sub === 'shiftHistory') {
      return top(s.shiftHistory) + `
        <div class="main-content pad" style="display:flex;flex-direction:column;gap:10px">
          ${state.shifts.map((sh) => `
            <div class="card">
              <div class="row-between"><strong>#${sh.id} · ${esc(sh.openedBy)} (${sh.status})</strong>${sh.status === 'CLOSED' ? `<strong>${money((sh.countedCash || 0) - (sh.expectedCash || 0))}</strong>` : ''}</div>
              <div class="muted">${fmtDate(sh.openedAt, state)} ${fmtTime(sh.openedAt)}</div>
            </div>`).join('')}
        </div>`;
    }

    if (ui.sub === 'perf') {
      const [p0, p1] = periodRange();
      const map = {};
      state.sales.filter((x) => !x.voided && x.at >= p0 && x.at <= p1).forEach((sale) => {
        (sale.items || []).forEach((it) => {
          map[it.id] = map[it.id] || { qty: 0, rev: 0, cost: 0 };
          map[it.id].qty += it.qty;
          map[it.id].rev += it.line;
          map[it.id].cost += it.cost;
        });
      });
      const rows = state.products.map((p) => {
        const st = map[p.id] || { qty: 0, rev: 0, cost: 0 };
        return { p, qty: st.qty, rev: st.rev, profit: st.rev - st.cost };
      }).sort((a, b) => ui.perfSlow ? a.qty - b.qty : b.profit - a.profit);
      return top(s.perf) + `
        <div class="main-content pad" style="display:flex;flex-direction:column;gap:10px">
          <div style="display:flex;gap:8px">
            <button class="chip ${!ui.perfSlow ? 'active' : ''}" style="flex:1" data-perf-slow="0">Top Earners</button>
            <button class="chip ${ui.perfSlow ? 'active' : ''}" style="flex:1" data-perf-slow="1">Slow Movers</button>
          </div>
          ${rows.map((r) => `
            <div class="card row-between">
              <div><div style="font-weight:600">${esc(r.p.name)}</div><div class="muted">Sold: ${r.qty} · Stock: ${r.p.qty}</div></div>
              <div style="text-align:right"><strong style="color:#146C3E">${money(r.profit)}</strong><div class="muted">${money(r.rev)}</div></div>
            </div>`).join('')}
        </div>`;
    }

    if (ui.sub === 'categories' || ui.sub === 'brands' || ui.sub === 'suppliers' || ui.sub === 'users') {
      const key = ui.sub;
      const list = state[key];
      const title = s[key] || key;
      return top(title) + `
        <div class="main-content pad" style="display:flex;flex-direction:column;gap:10px">
          <div style="display:flex;gap:8px">
            <input class="input" id="simpleAddInput" placeholder="${title}" />
            <button class="btn btn-primary" data-simple-add="${key}">${s.save}</button>
          </div>
          ${list.map((it) => `
            <div class="card row-between">
              <strong>${esc(it.name)}</strong>
              <button class="btn btn-outline" style="padding:4px 8px" data-simple-del="${key}:${it.id}">🗑</button>
            </div>`).join('')}
        </div>`;
    }

    if (ui.sub === 'logs') {
      return top(s.activityLog) + `
        <div class="main-content pad" style="display:flex;flex-direction:column;gap:8px">
          ${state.logs.map((l) => `
            <div class="card">
              <div class="row-between"><strong style="color:#146C3E;font-size:12px">${esc(l.type)}</strong><span class="muted">${fmtDate(l.at, state)} ${fmtTime(l.at)}</span></div>
              <div style="font-size:13px;margin-top:4px">${esc(l.desc)}</div>
            </div>`).join('')}
        </div>`;
    }

    if (ui.sub === 'backup') {
      return top(s.backup) + `
        <div class="main-content pad" style="display:flex;flex-direction:column;gap:12px">
          <div class="card" style="display:flex;flex-direction:column;gap:8px">
            <strong>JSON Backup & Restore</strong>
            <button class="btn btn-primary" data-act="export-json">Export JSON Backup</button>
            <input type="file" id="importJsonFile" accept=".json" class="input" />
          </div>
          <div class="card" style="display:flex;flex-direction:column;gap:8px">
            <strong>Bulk CSV Product Import (name,cost,price,qty,unit)</strong>
            <textarea id="csvImportBox" class="input" rows="4" placeholder="A01,0,150,20,በእ"></textarea>
            <button class="btn btn-dark" data-act="import-csv">Import CSV Products</button>
          </div>
        </div>`;
    }

    // settings
    return top(s.settings) + `
      <div class="main-content pad" style="display:flex;flex-direction:column;gap:12px">
        <div class="card" style="display:flex;flex-direction:column;gap:10px">
          <strong>Language / ቋንቋ</strong>
          <div style="display:flex;gap:8px">
            <button class="chip ${state.prefs.lang === 'am' ? 'active' : ''}" data-set-lang="am">አማርኛ</button>
            <button class="chip ${state.prefs.lang === 'en' ? 'active' : ''}" data-set-lang="en">English</button>
          </div>
          <strong>Calendar / ቀን መቁጠሪያ</strong>
          <div style="display:flex;gap:8px">
            <button class="chip ${state.prefs.calendar === 'ET' ? 'active' : ''}" data-set-cal="ET">Ethiopian (ET)</button>
            <button class="chip ${state.prefs.calendar === 'GC' ? 'active' : ''}" data-set-cal="GC">Gregorian</button>
          </div>
        </div>
        <div class="card" style="display:flex;flex-direction:column;gap:8px">
          <strong>Shop & Tax</strong>
          <input class="input" id="setShopName" value="${esc(state.shop.name)}" placeholder="Shop Name" />
          <input class="input" id="setBranchName" value="${esc(state.shop.branch)}" placeholder="Branch" />
          <select class="input" id="setTaxType">
            ${['NONE', 'TURNOVER', 'VAT'].map((t) => `<option value="${t}" ${state.shop.taxType === t ? 'selected' : ''}>${t}</option>`).join('')}
          </select>
          <input class="input" id="setTaxRate" type="number" value="${state.shop.taxRate}" placeholder="Tax %" />
          <button class="btn btn-primary" data-act="save-settings">${s.save}</button>
        </div>
      </div>`;
  }

  function renderModal(s) {
    if (!ui.modal) return '';
    const m = ui.modal;
    let body = '';
    if (m.type === 'product') {
      const p = m.data || { name: '', barcode: '', cost: 0, price: 0, qty: 0, threshold: 5, unit: 'በእ' };
      body = `
        <strong>${p.id ? 'Edit Product' : 'Add Product'}</strong>
        <input class="input" id="mProdName" placeholder="Name" value="${esc(p.name)}" />
        <input class="input" id="mProdBar" placeholder="Barcode / SKU" value="${esc(p.barcode)}" />
        <div style="display:flex;gap:8px">
          <input class="input" id="mProdCost" type="number" placeholder="${s.cost}" value="${p.id ? p.cost : ''}" />
          <input class="input" id="mProdPrice" type="number" placeholder="${s.price}" value="${p.id ? p.price : ''}" />
        </div>
        <div style="display:flex;gap:8px">
          <input class="input" id="mProdQty" type="number" placeholder="Qty" value="${p.id ? p.qty : ''}" />
          <input class="input" id="mProdUnit" placeholder="Unit" value="${esc(p.unit || 'በእ')}" />
        </div>
        <input class="input" id="mProdThresh" type="number" placeholder="Low Stock Threshold" value="${p.threshold ?? 5}" />
        <div style="display:flex;gap:8px;justify-content:flex-end">
          ${p.id ? `<button class="btn btn-danger" data-act="del-product" data-id="${p.id}">${s.delete}</button>` : ''}
          <button class="btn btn-outline" data-act="close-modal">${s.cancel}</button>
          <button class="btn btn-primary" data-act="save-product" data-id="${p.id || ''}">${s.save}</button>
        </div>`;
    } else if (m.type === 'sale') {
      const x = m.data;
      body = `
        <strong>#${x.id} · ${esc(x.customerLabel || s.walkIn)} ${x.voided ? `(${s.voided})` : ''}</strong>
        <div class="muted">${fmtDate(x.at, state)} ${fmtTime(x.at)}</div>
        ${(x.items || []).map((i) => `<div class="row-between"><span>${esc(i.name)} ×${i.qty}</span><span>${money(i.line)}</span></div>`).join('')}
        <hr style="border:none;border-top:1px solid #E6E8DF" />
        <div class="row-between"><strong>Total</strong><strong>${money(x.total)}</strong></div>
        <div style="display:flex;gap:8px;justify-content:flex-end">
          ${!x.voided ? `<button class="btn btn-danger" data-act="void-sale" data-id="${x.id}">${s.voidSale}</button>` : ''}
          <button class="btn btn-outline" data-act="close-modal">${s.cancel}</button>
        </div>`;
    } else if (m.type === 'customer') {
      body = `
        <strong>Add Customer</strong>
        <input class="input" id="mCustName" placeholder="Name" />
        <input class="input" id="mCustPhone" placeholder="+251..." />
        <input class="input" id="mCustDebt" type="number" placeholder="Opening Debt (0)" />
        <div style="display:flex;gap:8px;justify-content:flex-end">
          <button class="btn btn-outline" data-act="close-modal">${s.cancel}</button>
          <button class="btn btn-primary" data-act="save-customer">${s.save}</button>
        </div>`;
    } else if (m.type === 'payCust') {
      body = `
        <strong>${s.payment} · ${esc(m.data.name)}</strong>
        <input class="input" id="mPayAmt" type="number" value="${m.data.credit}" />
        <div style="display:flex;gap:8px;justify-content:flex-end">
          <button class="btn btn-outline" data-act="close-modal">${s.cancel}</button>
          <button class="btn btn-primary" data-act="save-pay-cust" data-id="${m.data.id}">${s.save}</button>
        </div>`;
    } else if (m.type === 'expense') {
      body = `
        <strong>${s.expense}</strong>
        <select class="input" id="mExpCat">
          <option value="OTHER">Other</option><option value="RENT">Rent</option>
          <option value="SALARY">Salary</option><option value="TRANSPORT">Transport</option><option value="UTILITIES">Utilities</option>
        </select>
        <input class="input" id="mExpTitle" placeholder="Title" />
        <input class="input" id="mExpAmt" type="number" placeholder="Amount" />
        <div style="display:flex;gap:8px;justify-content:flex-end">
          <button class="btn btn-outline" data-act="close-modal">${s.cancel}</button>
          <button class="btn btn-primary" data-act="save-expense">${s.save}</button>
        </div>`;
    } else if (m.type === 'purchase') {
      body = `
        <strong>${s.purchases}</strong>
        <select class="input" id="mPurProd">${state.products.map((p) => `<option value="${p.id}">${esc(p.name)} (${p.qty})</option>`).join('')}</select>
        <input class="input" id="mPurSup" placeholder="Supplier Name" />
        <input class="input" id="mPurQty" type="number" value="10" placeholder="Quantity" />
        <input class="input" id="mPurCost" type="number" value="0" placeholder="Unit Cost" />
        <div style="display:flex;gap:8px;justify-content:flex-end">
          <button class="btn btn-outline" data-act="close-modal">${s.cancel}</button>
          <button class="btn btn-primary" data-act="save-purchase">${s.save}</button>
        </div>`;
    } else if (m.type === 'capital') {
      body = `
        <strong>${s.capitalFin}</strong>
        <select class="input" id="mCapType"><option value="DEPOSIT">Deposit</option><option value="WITHDRAWAL">Withdrawal</option></select>
        <input class="input" id="mCapSrc" placeholder="Source (e.g. Owner Equity)" />
        <input class="input" id="mCapAmt" type="number" placeholder="Amount" />
        <div style="display:flex;gap:8px;justify-content:flex-end">
          <button class="btn btn-outline" data-act="close-modal">${s.cancel}</button>
          <button class="btn btn-primary" data-act="save-capital">${s.save}</button>
        </div>`;
    } else if (m.type === 'breakeven') {
      body = `
        <strong>${s.breakEven}</strong>
        <input class="input" id="mFixedCost" type="number" value="${state.shop.fixedMonthly || ''}" placeholder="Monthly Fixed Costs (Rent, Salaries...)" />
        <div style="display:flex;gap:8px;justify-content:flex-end">
          <button class="btn btn-outline" data-act="close-modal">${s.cancel}</button>
          <button class="btn btn-primary" data-act="save-breakeven">${s.save}</button>
        </div>`;
    }
    return `<div class="modal-backdrop"><div class="modal-box">${body}</div></div>`;
  }

  function bindEvents() {
    document.querySelectorAll('[data-tab]').forEach((el) => el.addEventListener('click', () => {
      ui.tab = el.dataset.tab; ui.sub = null; render();
    }));
    document.querySelectorAll('[data-sub]').forEach((el) => el.addEventListener('click', () => {
      ui.sub = el.dataset.sub; ui.search = ''; render();
    }));
    document.querySelectorAll('[data-period]').forEach((el) => el.addEventListener('click', () => {
      const p = el.dataset.period;
      if (p === 'custom') {
        const sStr = prompt('Start date (YYYY-MM-DD):', new Date().toISOString().slice(0, 10));
        const eStr = prompt('End date (YYYY-MM-DD):', new Date().toISOString().slice(0, 10));
        if (sStr && eStr) {
          ui.customStart = new Date(sStr + 'T00:00:00').getTime();
          ui.customEnd = new Date(eStr + 'T23:59:59').getTime();
        }
      }
      ui.period = p; render();
    }));

    const searchEl = document.getElementById('prodSearch');
    if (searchEl) searchEl.addEventListener('input', (e) => {
      ui.search = e.target.value; render();
      const nf = document.getElementById('prodSearch');
      if (nf) { nf.focus(); nf.setSelectionRange(nf.value.length, nf.value.length); }
    });

    document.querySelectorAll('[data-edit-product]').forEach((el) => el.addEventListener('click', () => {
      const p = state.products.find((x) => String(x.id) === el.dataset.editProduct);
      ui.modal = { type: 'product', data: p }; render();
    }));
    document.querySelectorAll('[data-sale-id]').forEach((el) => el.addEventListener('click', () => {
      const x = state.sales.find((s) => String(s.id) === el.dataset.saleId);
      ui.modal = { type: 'sale', data: x }; render();
    }));
    document.querySelectorAll('[data-cart-inc]').forEach((el) => el.addEventListener('click', () => {
      const id = el.dataset.cartInc; ui.cart[id] = (ui.cart[id] || 0) + 1; render();
    }));
    document.querySelectorAll('[data-cart-dec]').forEach((el) => el.addEventListener('click', () => {
      const id = el.dataset.cartDec; ui.cart[id] = Math.max(0, (ui.cart[id] || 0) - 1); render();
    }));
    document.querySelectorAll('[data-sale-method]').forEach((el) => el.addEventListener('click', () => {
      ui.saleMethod = el.dataset.saleMethod; render();
    }));
    const scSel = document.getElementById('saleCustSelect');
    if (scSel) scSel.addEventListener('change', (e) => { ui.saleCustomerId = e.target.value || null; render(); });
    const sdEl = document.getElementById('saleDisc');
    if (sdEl) sdEl.addEventListener('input', (e) => { ui.saleDiscount = e.target.value; });

    document.querySelectorAll('[data-pay-cust]').forEach((el) => el.addEventListener('click', () => {
      const c = state.customers.find((x) => String(x.id) === el.dataset.payCust);
      ui.modal = { type: 'payCust', data: c }; render();
    }));
    document.querySelectorAll('[data-del-exp]').forEach((el) => el.addEventListener('click', () => {
      state.expenses = state.expenses.filter((x) => String(x.id) !== el.dataset.delExp);
      save(); render();
    }));
    document.querySelectorAll('[data-perf-slow]').forEach((el) => el.addEventListener('click', () => {
      ui.perfSlow = el.dataset.perfSlow === '1'; render();
    }));
    document.querySelectorAll('[data-simple-add]').forEach((el) => el.addEventListener('click', () => {
      const key = el.dataset.simpleAdd;
      const val = document.getElementById('simpleAddInput')?.value.trim();
      if (val) { state[key].push({ id: Date.now(), name: val }); addLog(key.toUpperCase(), `Added ${val}`); save(); render(); }
    }));
    document.querySelectorAll('[data-simple-del]').forEach((el) => el.addEventListener('click', () => {
      const [key, id] = el.dataset.simpleDel.split(':');
      state[key] = state[key].filter((x) => String(x.id) !== id); save(); render();
    }));
    document.querySelectorAll('[data-set-lang]').forEach((el) => el.addEventListener('click', () => {
      state.prefs.lang = el.dataset.setLang; save(); render();
    }));
    document.querySelectorAll('[data-set-cal]').forEach((el) => el.addEventListener('click', () => {
      state.prefs.calendar = el.dataset.setCal; save(); render();
    }));

    const importFile = document.getElementById('importJsonFile');
    if (importFile) importFile.addEventListener('change', (e) => {
      const file = e.target.files?.[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        try {
          const parsed = JSON.parse(reader.result);
          state = { ...defaultState(), ...parsed };
          save(); render();
        } catch { alert('Invalid JSON'); }
      };
      reader.readAsText(file);
    });

    document.querySelectorAll('[data-act]').forEach((el) => el.addEventListener('click', () => {
      const act = el.dataset.act;
      if (act === 'back') { ui.sub = null; render(); }
      else if (act === 'toggle-hide') { state.prefs.hide = !state.prefs.hide; save(); render(); }
      else if (act === 'open-settings') { ui.sub = 'settings'; render(); }
      else if (act === 'open-backup') { ui.sub = 'backup'; render(); }
      else if (act === 'toggle-low') { ui.lowOnly = !ui.lowOnly; render(); }
      else if (act === 'close-modal') { ui.modal = null; render(); }
      else if (act === 'add-product') { ui.modal = { type: 'product', data: null }; render(); }
      else if (act === 'add-customer') { ui.modal = { type: 'customer' }; render(); }
      else if (act === 'add-expense') { ui.modal = { type: 'expense' }; render(); }
      else if (act === 'add-purchase') {
        if (!state.products.length) return alert('Add a product first');
        ui.modal = { type: 'purchase' }; render();
      }
      else if (act === 'add-capital') { ui.modal = { type: 'capital' }; render(); }
      else if (act === 'setup-breakeven') { ui.modal = { type: 'breakeven' }; render(); }
      else if (act === 'print-pdf') { window.print(); }
      else if (act === 'export-csv') {
        const [p0, p1] = periodRange();
        const rows = [['Type', 'Date', 'Label', 'Method/Cat', 'Amount', 'Cost']];
        state.sales.filter((x) => !x.voided && x.at >= p0 && x.at <= p1).forEach((x) => {
          rows.push(['Sale', fmtDate(x.at, state), x.customerLabel, x.method, x.total, x.cost]);
        });
        state.expenses.filter((x) => x.at >= p0 && x.at <= p1).forEach((e) => {
          rows.push(['Expense', fmtDate(e.at, state), e.title, e.category, e.amount, 0]);
        });
        const csv = '\uFEFF' + rows.map((r) => r.map((v) => `"${String(v).replace(/"/g, '""')}"`).join(',')).join('\n');
        downloadFile(`shop_report_${Date.now()}.csv`, csv, 'text/csv');
      }
      else if (act === 'export-json') {
        downloadFile(`shopledger_backup_${Date.now()}.json`, JSON.stringify(state, null, 2), 'application/json');
      }
      else if (act === 'import-csv') {
        const txt = document.getElementById('csvImportBox')?.value || '';
        txt.split(/\r?\n/).map((l) => l.trim()).filter(Boolean).forEach((line, idx) => {
          const cols = line.split(',').map((c) => c.trim());
          if (idx === 0 && cols[0].toLowerCase() === 'name') return;
          if (!cols[0]) return;
          state.products.push({
            id: Date.now() + idx,
            name: cols[0],
            cost: Number(cols[1] || 0),
            price: Number(cols[2] || 0),
            qty: Number(cols[3] || 0),
            unit: cols[4] || 'በእ',
            threshold: 5,
            barcode: cols[5] || ''
          });
        });
        addLog('CSV_IMPORT', 'Imported products via CSV');
        save(); ui.sub = null; ui.tab = 'products'; render();
      }
      else if (act === 'save-product') {
        const name = document.getElementById('mProdName').value.trim();
        if (!name) return;
        const id = el.dataset.id ? Number(el.dataset.id) : Date.now();
        const obj = {
          id,
          name,
          barcode: document.getElementById('mProdBar').value.trim(),
          cost: Number(document.getElementById('mProdCost').value || 0),
          price: Number(document.getElementById('mProdPrice').value || 0),
          qty: Number(document.getElementById('mProdQty').value || 0),
          unit: document.getElementById('mProdUnit').value.trim() || 'በእ',
          threshold: Number(document.getElementById('mProdThresh').value || 5)
        };
        const idx = state.products.findIndex((p) => p.id === id);
        if (idx >= 0) state.products[idx] = obj; else state.products.push(obj);
        addLog('PRODUCT', `Saved ${name}`);
        ui.modal = null; save(); render();
      }
      else if (act === 'del-product') {
        const id = Number(el.dataset.id);
        state.products = state.products.filter((p) => p.id !== id);
        ui.modal = null; save(); render();
      }
      else if (act === 'finish-sale') {
        const items = Object.entries(ui.cart).filter(([, q]) => q > 0).map(([id, q]) => {
          const p = state.products.find((x) => String(x.id) === String(id));
          return { id: p.id, name: p.name, qty: q, price: p.price, cost: p.cost * q, line: p.price * q };
        });
        if (!items.length) return;
        const sub = items.reduce((a, b) => a + b.line, 0);
        const disc = Math.min(sub, Math.max(0, Number(ui.saleDiscount || 0)));
        const tax = state.shop.taxType === 'NONE' ? 0 : (sub - disc) * (state.shop.taxRate / 100);
        const total = Math.max(0, sub - disc + tax);
        const cost = items.reduce((a, b) => a + b.cost, 0);
        const cust = state.customers.find((c) => String(c.id) === String(ui.saleCustomerId));
        items.forEach((it) => {
          const p = state.products.find((x) => x.id === it.id);
          if (p) p.qty = Math.max(0, p.qty - it.qty);
        });
        if (ui.saleMethod === 'CREDIT' && cust) cust.credit = (cust.credit || 0) + total;
        const sale = {
          id: Date.now(),
          customerId: cust?.id || null,
          customerLabel: cust?.name || STR[state.prefs.lang].walkIn,
          method: ui.saleMethod,
          total, cost, voided: false, at: Date.now(), items
        };
        state.sales.unshift(sale);
        addLog('SALE', `Sale ${total} (${ui.saleMethod})`);
        ui.cart = {}; ui.saleDiscount = ''; ui.sub = null; ui.tab = 'home';
        save(); render();
      }
      else if (act === 'void-sale') {
        const id = Number(el.dataset.id);
        const sObj = state.sales.find((x) => x.id === id);
        if (sObj && !sObj.voided) {
          sObj.voided = true;
          (sObj.items || []).forEach((it) => {
            const p = state.products.find((x) => x.id === it.id);
            if (p) p.qty += it.qty;
          });
          if (sObj.method === 'CREDIT' && sObj.customerId) {
            const c = state.customers.find((x) => x.id === sObj.customerId);
            if (c) c.credit = Math.max(0, (c.credit || 0) - sObj.total);
          }
          addLog('VOID', `Voided sale #${id}`);
        }
        ui.modal = null; save(); render();
      }
      else if (act === 'save-customer') {
        const name = document.getElementById('mCustName').value.trim();
        if (!name) return;
        state.customers.push({
          id: Date.now(),
          name,
          phone: document.getElementById('mCustPhone').value.trim(),
          credit: Number(document.getElementById('mCustDebt').value || 0)
        });
        ui.modal = null; save(); render();
      }
      else if (act === 'save-pay-cust') {
        const id = Number(el.dataset.id);
        const amt = Number(document.getElementById('mPayAmt').value || 0);
        const c = state.customers.find((x) => x.id === id);
        if (c && amt > 0) {
          c.credit = Math.max(0, (c.credit || 0) - amt);
          state.creditPayments.unshift({ id: Date.now(), customerId: id, amount: amt, at: Date.now() });
          addLog('PAYMENT', `${c.name} paid ${amt}`);
        }
        ui.modal = null; save(); render();
      }
      else if (act === 'save-expense') {
        const title = document.getElementById('mExpTitle').value.trim();
        const amt = Number(document.getElementById('mExpAmt').value || 0);
        const cat = document.getElementById('mExpCat').value;
        if (title && amt > 0) {
          state.expenses.unshift({ id: Date.now(), category: cat, title, amount: amt, at: Date.now() });
          addLog('EXPENSE', `${title} (${amt})`);
        }
        ui.modal = null; save(); render();
      }
      else if (act === 'save-purchase') {
        const pid = Number(document.getElementById('mPurProd').value);
        const sup = document.getElementById('mPurSup').value.trim() || 'Supplier';
        const qty = Number(document.getElementById('mPurQty').value || 0);
        const cost = Number(document.getElementById('mPurCost').value || 0);
        const p = state.products.find((x) => x.id === pid);
        if (p && qty > 0) {
          p.qty += qty;
          p.cost = cost;
          state.purchases.unshift({ id: Date.now(), supplierName: sup, productName: p.name, qty, total: qty * cost, at: Date.now() });
          addLog('PURCHASE', `${p.name} +${qty}`);
        }
        ui.modal = null; save(); render();
      }
      else if (act === 'save-capital') {
        const type = document.getElementById('mCapType').value;
        const source = document.getElementById('mCapSrc').value.trim();
        const amt = Number(document.getElementById('mCapAmt').value || 0);
        if (source && amt > 0) {
          state.capital.unshift({ id: Date.now(), type, source, amount: amt, at: Date.now() });
          addLog('CAPITAL', `${type}: ${source} (${amt})`);
        }
        ui.modal = null; save(); render();
      }
      else if (act === 'save-breakeven') {
        state.shop.fixedMonthly = Number(document.getElementById('mFixedCost').value || 0);
        ui.modal = null; save(); render();
      }
      else if (act === 'apply-stock-count') {
        document.querySelectorAll('[data-sc-prod]').forEach((inp) => {
          const p = state.products.find((x) => String(x.id) === inp.dataset.scProd);
          if (p) p.qty = Math.max(0, Number(inp.value || 0));
        });
        addLog('STOCK_COUNT', 'Applied physical stock count');
        save(); ui.sub = null; ui.tab = 'products'; render();
      }
      else if (act === 'do-close-shift') {
        const open = state.shifts.find((sh) => sh.status === 'OPEN');
        const expected = Number(el.dataset.expected || 0);
        const counted = Number(document.getElementById('shiftCounted').value || 0);
        const nextOpen = Number(document.getElementById('shiftNextOpen').value || 0);
        if (open) {
          open.status = 'CLOSED';
          open.closedAt = Date.now();
          open.expectedCash = expected;
          open.countedCash = counted;
        }
        state.shifts.unshift({ id: state.shifts.length + 1, openedBy: state.prefs.activeStaff, openedAt: Date.now(), openingCash: nextOpen, status: 'OPEN' });
        addLog('SHIFT_CLOSE', `Expected ${expected}, Counted ${counted}`);
        save(); ui.sub = 'shiftHistory'; render();
      }
      else if (act === 'save-settings') {
        state.shop.name = document.getElementById('setShopName').value.trim() || 'Main';
        state.shop.branch = document.getElementById('setBranchName').value.trim() || 'Beya';
        state.shop.taxType = document.getElementById('setTaxType').value;
        state.shop.taxRate = Number(document.getElementById('setTaxRate').value || 0);
        save(); ui.sub = null; render();
      }
    }));
  }

  function downloadFile(name, content, type) {
    const blob = new Blob([content], { type });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = name;
    a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 1000);
  }

  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }
  render();
})();
