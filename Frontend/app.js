
"use strict";

const API_BASE_URL = "http://localhost:8080";

const API_ENDPOINTS = {
    login: "/api/auth/login",
    register: "/api/auth/register",

    overview: "/api/demand-analytics/summary",
    businesses: "/api/businesses",
    outlets: "/api/outlets",
    products: "/api/products-services",
    sales: "/api/sales-bookings",
    inventory: "/api/inventory-capacity",
    demand: "/api/demand-analytics/products",
    prediction: "/api/demand-prediction?historyDays=30&forecastDays=7",
    pricing: "/api/dynamic-pricing/recommendations",
    approvals: "/api/price-approvals/pending",
    history: "/api/price-approvals/history"
};

const $ = (id) => document.getElementById(id);

let isRegisterMode = false;

document.addEventListener("DOMContentLoaded", () => {
    initializeAuthentication();
    initializeDashboardNavigation();
    initializeMobileMenu();
    initializeLogout();
    initializeRefresh();
    restoreSession();
});

function getToken() {
    return sessionStorage.getItem("demandiq_token");
}

function getUser() {
    try {
        return JSON.parse(
            sessionStorage.getItem("demandiq_user") || "{}"
        );
    } catch {
        return {};
    }
}

function getRole() { return String(getUser().role || '').replace(/^ROLE_/, '').toUpperCase(); }
function canCreate() { return ['ADMIN', 'MANAGER'].includes(getRole()); }
function canEdit() { return canCreate(); }
function canDelete() { return getRole() === 'ADMIN'; }
function canManagePricing() { return canCreate(); }
function canManageUsers() { return getRole() === 'ADMIN'; }

// Common function for all backend API requests.
async function apiRequest(path, options = {}) {
    const headers = {
        "Content-Type": "application/json",
        ...(options.headers || {})
    };

    const token = getToken();

    if (token && ![API_ENDPOINTS.login, API_ENDPOINTS.register].includes(path)) {
        headers.Authorization = `Bearer ${token}`;
    }

    let response;
    try {
        response = await fetch(API_BASE_URL + path, {
            ...options,
            headers
        });
    } catch (networkError) {
        throw new Error(
            `Cannot reach the backend at ${API_BASE_URL}. Confirm Spring Boot is running on port 8080 and open this frontend from http://localhost:5500 or http://127.0.0.1:5500. If the browser console reports CORS, restart the backend after updating CorsConfig.`
        );
    }

    const text = await response.text();

    let data = null;

    try {
        data = text ? JSON.parse(text) : null;
    } catch {
        data = text;
    }

    if (response.status === 401 && ![API_ENDPOINTS.login, API_ENDPOINTS.register].includes(path)) {
        sessionStorage.removeItem("demandiq_token");
        sessionStorage.removeItem("demandiq_user");
        showAuthScreen();
        throw new Error("Your session expired. Please sign in again.");
    }

    if (!response.ok) {
        const message =
            data?.message ||
            data?.error ||
            (typeof data === "string" ? data : null) ||
            `Request failed: HTTP ${response.status}`;

        throw new Error(message);
    }

    return data;
}

function initializeAuthentication() {
    const form = $("authForm");

    if (!form) return;

    $("switchAuth")?.addEventListener("click", toggleAuthMode);
    form.addEventListener("submit", handleAuthentication);
}

function toggleAuthMode() {
    isRegisterMode = !isRegisterMode;

    const register = isRegisterMode;

    $("nameField")?.classList.toggle("hidden", !register);

    if ($("fullName")) {
        $("fullName").required = register;
    }

    if ($("password")) {
        $("password").autocomplete =
            register ? "new-password" : "current-password";
    }

    if ($("authTitle")) {
        $("authTitle").textContent = register
            ? "Create your workspace account"
            : "Sign in to your workspace";
    }

    if ($("authSubtitle")) {
        $("authSubtitle").textContent = register
            ? "Start making better decisions with demand intelligence."
            : "Your demand intelligence, all in one place.";
    }

    if ($("authEyebrow")) {
        $("authEyebrow").textContent =
            register ? "CREATE YOUR ACCOUNT" : "WELCOME BACK";
    }

    if ($("authSubmit")) {
        $("authSubmit").textContent =
            register ? "Create account →" : "Sign in →";
    }

    if ($("switchText")) {
        $("switchText").textContent =
            register ? "Already have an account?" : "New to DemandIQ?";
    }

    if ($("switchAuth")) {
        $("switchAuth").textContent =
            register ? "Sign in" : "Create account";
    }

    showAuthMessage("");
}

async function handleAuthentication(event) {
    event.preventDefault();

    const email = $("email")?.value.trim();
    const password = $("password")?.value;
    const fullName = $("fullName")?.value.trim();
    const button = $("authSubmit");

    if (!email || !password) {
        showAuthMessage("Enter your email and password.");
        return;
    }

    if (isRegisterMode && !fullName) {
        showAuthMessage("Enter your full name.");
        return;
    }

    const endpoint = isRegisterMode
        ? API_ENDPOINTS.register
        : API_ENDPOINTS.login;

    // Matches your Spring Boot RegisterRequest and LoginRequest DTOs.
    const payload = isRegisterMode
        ? { fullName, email, password }
        : { email, password };

    if (button) {
        button.disabled = true;
        button.textContent = "Please wait...";
    }

    try {
        const data = await apiRequest(endpoint, {
            method: "POST",
            body: JSON.stringify(payload)
        });

        if (isRegisterMode) {
            showAuthMessage(
                "Account created. Please sign in.",
                true
            );

            toggleAuthMode();
            return;
        }

        // Your AuthResponse DTO returns token, email and role.
        if (!data?.token) {
            throw new Error("The backend did not return a JWT token.");
        }

        sessionStorage.setItem("demandiq_token", data.token);

        sessionStorage.setItem(
            "demandiq_user",
            JSON.stringify({
                email: data.email || email,
                role: data.role || "USER"
            })
        );

        showDashboard(getUser());
        await loadPage("overview");

    } catch (error) {
        showAuthMessage(
            error.message || "Unable to connect to the backend."
        );
    } finally {
        if (button) {
            button.disabled = false;
            button.textContent = isRegisterMode
                ? "Create account →"
                : "Sign in →";
        }
    }
}

function showAuthMessage(message, success = false) {
    const element = $("authMessage");

    if (!element) return;

    element.textContent = message;
    element.classList.toggle("success", success);
}

function showDashboard(user = {}) {
    $("authScreen")?.classList.add("hidden");
    $("app")?.classList.remove("hidden");

    if ($("userEmail")) {
        $("userEmail").textContent = user.email || "User";
    }

    if ($("userRole")) {
        $("userRole").textContent = user.role || "Workspace member";
    }

    if ($("userAvatar")) {
        $("userAvatar").textContent =
            (user.email || "U").charAt(0).toUpperCase();
    }
}

function showAuthScreen() {
    $("app")?.classList.add("hidden");
    $("authScreen")?.classList.remove("hidden");
}

function restoreSession() {
    if (!getToken()) {
        showAuthScreen();
        return;
    }

    showDashboard(getUser());

    loadPage("overview").catch(() => {
        // The page displays the API error.
    });
}

function initializeDashboardNavigation() {
    $("mainNav")?.addEventListener("click", async (event) => {
        const button = event.target.closest("[data-page]");

        if (!button) return;

        document.querySelectorAll(".nav-item").forEach((item) => {
            item.classList.toggle("active", item === button);
        });

        const page = button.dataset.page;

        if ($("crumbTitle")) {
            $("crumbTitle").textContent = button.textContent.trim();
        }

        $("sidebar")?.classList.remove("open");

        await loadPage(page);
    });

    $("pageView")?.addEventListener("click", (event) => {
        const shortcut = event.target.closest("[data-dashboard-page]");

        if (!shortcut) return;

        const navigationButton = document.querySelector(
            `.nav-item[data-page="${shortcut.dataset.dashboardPage}"]`
        );
        navigationButton?.click();
    });

    // Also supports the "Explore recommendations" sidebar link.
    document.querySelectorAll(".help-link[data-page]").forEach((button) => {
        button.addEventListener("click", () => loadPage(button.dataset.page));
    });
}

function initializeMobileMenu() {
    $("mobileMenu")?.addEventListener("click", () => {
        $("sidebar")?.classList.toggle("open");
    });
}

function initializeLogout() {
    $("logoutBtn")?.addEventListener("click", () => {
        sessionStorage.removeItem("demandiq_token");
        sessionStorage.removeItem("demandiq_user");

        $("authForm")?.reset();
        showAuthMessage("");
        showAuthScreen();
    });
}

function initializeRefresh() {
    $("refreshBtn")?.addEventListener("click", () => {
        const active = document.querySelector(".nav-item.active");
        loadPage(active?.dataset.page || "overview");
    });
}

async function loadPage(page) {
    const endpoint = API_ENDPOINTS[page];
    const view = $("pageView");

    if (!endpoint || !view) return;
    document.querySelector(".page-content")?.classList.toggle(
        "overview-page",
        page === "overview"
    );

    if (!getToken()) {
        showAuthScreen();
        return;
    }

    if ($("pageTitle")) {
        $("pageTitle").textContent = pageLabel(page);
    }

    if ($("pageDescription")) {
        $("pageDescription").textContent =
            page === "overview"
                ? "Track the performance signals returned by your connected workspace."
                : "Live data retrieved from your Spring Boot backend.";
    }

    view.innerHTML = "<p>Loading data from backend...</p>";

    try {
        const data = await apiRequest(endpoint);
        renderData(view, data, page);
    } catch (error) {
        view.innerHTML = `
            <div class="form-message">
                <strong>Unable to load ${escapeHtml(pageLabel(page))}.</strong>
                <p>${escapeHtml(error.message)}</p>
                <p>Check the backend, database and JWT session.</p>
            </div>
        `;
    }
}

function pageLabel(page) {
    const labels = {
        overview: "Overview",
        businesses: "Businesses",
        outlets: "Outlets & locations",
        products: "Products & services",
        sales: "Sales & bookings",
        inventory: "Inventory & capacity",
        demand: "Demand analytics",
        prediction: "Demand prediction",
        pricing: "Dynamic pricing",
        approvals: "Pending price approvals",
        history: "Price history"
    };

    return labels[page] || page;
}

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, (character) => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[character]);
}


// Distinct visual identities for operational modules. All metrics are derived
// from API response rows; decorative charts never invent business figures.
function premiumModuleIdentity(page, rows = []) {
    const safe = escapeHtml;
    const items = Array.isArray(rows) ? rows : [];
    const count = items.length;
    const number = value => Number(value) || 0;
    const sum = key => items.reduce((total, row) => total + number(row?.[key]), 0);
    const money = value => new Intl.NumberFormat('en-IN', {style:'currency',currency:'INR',maximumFractionDigits:0}).format(value);
    const statusCount = value => items.filter(row => String(row?.status || '').toUpperCase() === value).length;
    const groups = key => Object.entries(items.reduce((acc,row) => {const k=String(row?.[key] || 'Unspecified');acc[k]=(acc[k]||0)+1;return acc;},{})).sort((a,b)=>b[1]-a[1]).slice(0,5);
    const bars = (pairs, title) => `<div class="pi-viz"><div class="pi-viz-heading">${safe(title)}<span>LIVE DISTRIBUTION</span></div>${pairs.length ? pairs.map(([name,value]) => `<div class="pi-bar-row"><div><span>${safe(name)}</span><b>${value}</b></div><div class="pi-track"><span style="width:${Math.max(4,Math.round(value/Math.max(1,...pairs.map(p=>p[1]))*100))}%"></span></div></div>`).join('') : '<p class="pi-empty">Add records to see the breakdown.</p>'}</div>`;
    const metric = (label,value,detail) => `<div class="pi-metric"><span>${safe(label)}</span><strong>${safe(value)}</strong><small>${safe(detail)}</small></div>`;
    const heading = (kicker,title,subtitle,mark) => `<div class="pi-intro"><div><span class="pi-kicker">${safe(kicker)}</span><h2>${safe(title)}</h2><p>${safe(subtitle)}</p></div><span class="pi-mark" aria-hidden="true">${mark}</span></div>`;
    const cards = (html) => `<div class="pi-metrics">${html}</div>`;
    let inner = '';
    switch(page) {
      case 'businesses': {
        const active=statusCount('ACTIVE');
        inner = heading('01 / CORPORATE PORTFOLIO','Your business ecosystem','A strategic view of the companies powering your network.','◈') +
          cards(metric('Registered businesses',count,'Entities in portfolio')+metric('Active businesses',active,'Currently operational')+metric('Industries',new Set(items.map(x=>x.industry).filter(Boolean)).size,'Distinct sectors')) +
          `<div class="pi-feature pi-business-feature"><div class="pi-feature-copy"><span>PORTFOLIO COMPOSITION</span><h3>Industry exposure</h3><p>See where your business portfolio is concentrated, based on registered industry data.</p><div class="pi-business-seal">DEMANDIQ <b>ENTERPRISE</b></div></div>${bars(groups('industry'),'BUSINESSES BY INDUSTRY')}</div>`;
        break;
      }
      case 'outlets': {
        const open=statusCount('OPEN');
        inner = heading('02 / LOCATION OPERATIONS','Geographic command','Understand your network across cities and states.','⌖') +
          `<div class="pi-location-layout"><div class="pi-location-map"><div class="pi-map-grid"></div><div class="pi-map-cross">✣</div><div class="pi-map-coordinate">REGIONAL OPERATIONS · LOCATION COVERAGE</div><div class="pi-map-label"><b>${count}</b><span>Mapped outlet records</span></div></div><div class="pi-location-side">${cards(metric('Total outlets',count,'Locations registered')+metric('Open outlets',open,'Operating now per data')+metric('Cities',new Set(items.map(x=>x.city).filter(Boolean)).size,'Markets represented'))}${bars(groups('state'),'COVERAGE BY STATE')}</div></div>`;
        break;
      }
      case 'products': {
        const active=statusCount('ACTIVE');
        const categories=groups('category');
        inner = heading('03 / PRODUCT COMMERCE','Commercial catalog','Product assortment, service mix and current pricing at a glance.','▦') +
          cards(metric('Catalog items',count,'Products and services')+metric('Active listings',active,'Available in catalog')+metric('Categories',categories.length,'Categories in current data')) +
          `<div class="pi-product-feature"><div class="pi-product-display"><div class="pi-product-cube"><span>◇</span></div><div><span>ASSORTMENT OVERVIEW</span><h3>Built for every product and service</h3><p>Browse and maintain your connected catalog below.</p></div></div>${bars(categories,'CATEGORY MIX')}</div>`;
        break;
      }
      case 'sales': {
        const totals=items.map(x=>number(x.totalAmount));
        const max=Math.max(1,...totals);
        const chart=totals.slice(-18).map((v,i)=>`<span title="${safe(money(v))}" style="height:${Math.max(4,Math.round(v/max*100))}%"></span>`).join('');
        inner=heading('04 / REVENUE INTELLIGENCE','Sales performance desk','Track transaction activity, booking flow and realized values.','↗')+
          cards(metric('Transaction records',count,'Recorded sales and bookings')+metric('Recorded value',money(sum('totalAmount')),'Sum of transaction amounts')+metric('Completed',statusCount('COMPLETED'),'Completed transactions'))+
          `<div class="pi-sales-feature"><div class="pi-sales-chart"><div class="pi-viz-heading">TRANSACTION VALUES<span>RECENT RECORDS</span></div><div class="pi-sales-bars">${chart||'<span class="pi-empty">No transactions yet</span>'}</div></div><div class="pi-sales-ledger"><span>REVENUE OPERATIONS</span><h3>From booking to completion.</h3><p>Manage transaction records, validate amounts and follow the status of every order.</p><div class="pi-sales-divider"></div><b>${count} <small>transactions in the current dataset</small></b></div></div>`;
        break;
      }
      case 'inventory': {
        const total=sum('totalStock'), reserved=sum('reservedStock');
        const capacity=sum('totalCapacity'), booked=sum('reservedCapacity');
        const gauge=(name,used,all) => `<div class="pi-gauge"><div class="pi-gauge-ring" style="--pi-progress:${Math.min(100,Math.round(used/Math.max(1,all)*100))}%"><div><strong>${Math.round(used/Math.max(1,all)*100)}%</strong><small>reserved</small></div></div><div><h3>${safe(name)}</h3><p>${used.toLocaleString('en-IN')} reserved of ${all.toLocaleString('en-IN')}</p></div></div>`;
        inner=heading('05 / RESOURCE CONTROL','Inventory health center','A capacity-first workspace for stock and service availability.','▤')+
          cards(metric('Inventory records',count,'Tracked resources')+metric('Available stock',Math.max(0,total-reserved).toLocaleString('en-IN'),'Total less reserved')+metric('Available capacity',Math.max(0,capacity-booked).toLocaleString('en-IN'),'Total less reserved'))+
          `<div class="pi-inventory-feature">${gauge('Stock allocation',reserved,total)}${gauge('Service capacity',booked,capacity)}<div class="pi-inventory-note"><span>RESOURCE ASSURANCE</span><h3>Capacity without guesswork</h3><p>Reservation ratios are calculated from your live inventory records.</p></div></div>`;
        break;
      }
      case 'demand': {
        const entries=items.slice(0,7);
        const values=entries.map(r=>number(r.demandScore??r.demandQuantity??r.totalDemand??r.quantity??r.salesCount??r.demand??0));
        const max=Math.max(1,...values);
        const graph=entries.map((r,i)=>`<div class="signature-demand-row"><span>${safe(r.productName||r.productServiceName||r.name||r.city||'Signal '+(i+1))}</span><div class="signature-track"><i style="width:${Math.max(2,values[i]/max*100)}%"></i></div><b>${safe(values[i].toLocaleString('en-IN'))}</b></div>`).join('');
        inner=`<section class="signature-demand"><div class="signature-demand-head"><div><span class="signature-eyebrow">DEMAND INTELLIGENCE / SIGNAL MONITOR</span><h2>Read the market.<br><em>Find the momentum.</em></h2><p>Compare actual demand indicators from your connected business data.</p></div><div class="signature-pulse"><span>◉</span><strong>${count}</strong><small>Signals available</small></div></div><div class="signature-demand-grid"><div class="signature-panel"><div class="signature-panel-title">DEMAND INTENSITY <small>API RECORDS</small></div>${graph||'<p class="signature-empty">No demand signals returned yet.</p>'}</div><aside class="signature-demand-aside"><span>NETWORK INTELLIGENCE</span><strong>${new Set(items.map(r=>r.city||r.region||r.state).filter(Boolean)).size}</strong><p>Distinct reported markets</p><div class="signature-mini-lines"><i></i><i></i><i></i><i></i><i></i><i></i><i></i></div><small>Data-derived market coverage</small></aside></div></section>`;
        break;
      }
      case 'prediction': {
        const entries=items.slice(0,10);
        const nums=entries.map(r=>number(r.predictedDemand??r.predictedQuantity??r.forecastDemand??r.prediction??r.quantity??r.value??0));
        const max=Math.max(1,...nums);
        const plot=entries.map((r,i)=>`<div class="signature-forecast-col"><div class="signature-forecast-bar" style="height:${Math.max(5,nums[i]/max*100)}%"><span>${safe(nums[i].toLocaleString('en-IN'))}</span></div><small>${safe(r.forecastDate||r.date||r.day||'P'+(i+1))}</small></div>`).join('');
        inner=`<section class="signature-forecast"><div class="signature-forecast-top"><div><span class="signature-eyebrow">PREDICTIVE INTELLIGENCE / FORECAST STUDIO</span><h2>Tomorrow, in focus.</h2><p>Model output visualized as a forward-looking planning canvas.</p></div><div class="signature-forecast-counter"><strong>${count}</strong><span>FORECAST POINTS</span></div></div><div class="signature-forecast-chart"><div class="signature-forecast-chart-top"><strong>PROJECTED DEMAND</strong><span>Forecast API · ordered records</span></div><div class="signature-forecast-grid"><div class="signature-forecast-guides"><i></i><i></i><i></i><i></i></div>${plot||'<p class="signature-empty">No forecast points returned yet.</p>'}</div></div><div class="signature-forecast-footer"><span>◷ &nbsp; Forecast horizon is determined by your backend request</span><span>◈ &nbsp; Values reflect API output, not sample estimates</span></div></section>`;
        break;
      }
      case 'pricing': {
        const entries=items.slice(0,6);
        const panels=entries.map((r,i)=>{
          const current=r.currentPrice??r.basePrice??r.originalPrice;
          const proposed=r.recommendedPrice??r.suggestedPrice??r.optimalPrice;
          const delta=current!=null&&proposed!=null&&number(current)!==0?((number(proposed)-number(current))/number(current)*100):null;
          return `<article class="signature-price-item"><div class="signature-price-index">${String(i+1).padStart(2,'0')}</div><div class="signature-price-copy"><strong>${safe(r.productName||r.productServiceName||r.name||'Pricing recommendation '+(i+1))}</strong><small>${safe(r.reason||r.demandLevel||r.status||'Connected pricing record')}</small></div><div class="signature-price-amount"><small>CURRENT</small><b>${current==null?'—':money(number(current))}</b></div><span class="signature-price-arrow">→</span><div class="signature-price-amount"><small>PROPOSED</small><b>${proposed==null?'—':money(number(proposed))}</b></div><div class="signature-price-delta">${delta===null?'—':(delta>0?'+':'')+delta.toFixed(1)+'%'}</div></article>`;
        }).join('');
        inner=`<section class="signature-pricing"><div class="signature-pricing-head"><div><span class="signature-eyebrow">REVENUE OPTIMIZATION / PRICING STRATEGY</span><h2>Price with purpose<span>.</span></h2><p>Evaluate price adjustments before approval and application.</p></div><div class="signature-pricing-emblem">₹<span>DEMANDIQ<br>STRATEGY</span></div></div><div class="signature-price-board"><div class="signature-price-board-header"><span>RECOMMENDATION WORKBENCH</span><b>${count} AVAILABLE</b></div>${panels||'<p class="signature-empty">No pricing recommendations returned yet.</p>'}</div><div class="signature-pricing-footer"><span>01 / ANALYZE</span><span>02 / REVIEW</span><span>03 / APPROVE</span><span>04 / APPLY</span></div></section>`;
        break;
      }
      case 'history': {
        const entries=items.slice(0,9);
        const timeline=entries.map((r,i)=>`<article class="signature-history-event"><div class="signature-history-marker"><i></i></div><div class="signature-history-body"><div class="signature-history-event-top"><strong>${safe(r.productName||r.productServiceName||r.action||r.status||'Pricing event '+(i+1))}</strong><time>${safe(r.approvedAt||r.appliedAt||r.createdAt||r.updatedAt||r.date||'Date unavailable')}</time></div><p>${safe(r.reason||r.notes||r.status||'Price change record')}</p><div class="signature-history-chips"><span>PREVIOUS ${r.oldPrice!=null?money(number(r.oldPrice)):'—'}</span><span>NEW ${r.newPrice!=null?money(number(r.newPrice)):r.recommendedPrice!=null?money(number(r.recommendedPrice)):'—'}</span></div></div></article>`).join('');
        inner=`<section class="signature-history"><div class="signature-history-header"><div><span class="signature-eyebrow">GOVERNANCE / IMMUTABLE ACTIVITY VIEW</span><h2>Every decision<br>has a history.</h2><p>A chronological view of pricing events returned by your backend.</p></div><div class="signature-history-stamp"><strong>${count}</strong><span>RECORDED EVENTS</span></div></div><div class="signature-history-paper"><div class="signature-history-paper-head"><span>CHANGE REGISTER</span><span>ACTIVITY LOG · MOST RECENT API RESULTS</span></div><div class="signature-history-timeline">${timeline||'<p class="signature-empty">No pricing history returned yet.</p>'}</div></div></section>`;
        break;
      }
      case 'approvals': {
        inner=heading('09 / PRICING GOVERNANCE','Decision approval desk','Review, authorize and apply recommended price changes.','✓')+cards(metric('Pending recommendations',count,'Items in current queue')+metric('Action access',canManagePricing()?'Enabled':'Read only','Based on signed-in role')+metric('Review process','CONTROLLED','Approval workflow'));
        break;
      }
      default:return '';
    }
    return `<div class="pi-identity pi-${safe(page)}">${inner}</div>`;
}

function renderData(container, data, page) {
    if (data === null || data === undefined) {
        container.innerHTML = "<p>No data returned by the backend.</p>";
        return;
    }

    if (page === "overview" && !Array.isArray(data) && typeof data === "object") {
        renderOverview(container, data);
        return;
    }

    if (Array.isArray(data) && ['businesses', 'outlets', 'sales', 'inventory'].includes(page)) {
        renderModuleCrud(container, data, page);
        container.insertAdjacentHTML("afterbegin", premiumModuleIdentity(page, data));
        return;
    }
    if (page === "products" && Array.isArray(data)) {
        renderProductsCrud(container, data);
        container.insertAdjacentHTML("afterbegin", premiumModuleIdentity(page, data));
        return;
    }

    if (page === "approvals" && Array.isArray(data)) {
        renderPricingApprovals(container, data);
        container.insertAdjacentHTML("afterbegin", premiumModuleIdentity(page, data));
        return;
    }
    // Read-only analytics, predictions, pricing preview and price history.
    renderCorporateWorkspace(container, data, page);
    container.insertAdjacentHTML("afterbegin", premiumModuleIdentity(page, Array.isArray(data) ? data : [data]));
}

function renderCorporateWorkspace(container, data, page) {
    const rows = Array.isArray(data) ? data : (data && typeof data === "object" ? [data] : []);
    const titles = {
        businesses:["Business portfolio","Manage your business ecosystem, entities and operational footprint.","Building2"],
        outlets:["Location intelligence","A clearer view of your branches, coverage and market presence.","MapPin"],
        sales:["Revenue operations","Monitor transactions and commercial performance in one workspace.","TrendingUp"],
        inventory:["Inventory command center","Stay on top of availability, capacity and stock movement.","Boxes"],
        demand:["Demand intelligence","Explore demand signals and patterns across your network.","Activity"],
        prediction:["Forecast studio","Plan ahead with predictive demand intelligence.","ChartNoAxesCombined"],
        pricing:["Pricing strategy","Explore price decisions and revenue opportunities.","BadgeIndianRupee"],
        approvals:["Approval center","Review pending pricing decisions with confidence.","ShieldCheck"],
        history:["Pricing audit trail","Follow pricing changes with a transparent history.","History"]
    };
    const [title,subtitle] = titles[page] || [pageLabel(page),"Your connected business workspace."];
    const pageConfig = {
      businesses: {tag:'ENTITY DIRECTORY', overview:'Business network', table:'Registered businesses', note:'Legal entities and operational profiles', labels:['Business records','Profile fields','Data source']},
      outlets: {tag:'LOCATION NETWORK', overview:'Location coverage', table:'Outlet directory', note:'Branches, regions and operational locations', labels:['Outlet locations','Location fields','Data source']},
      sales: {tag:'COMMERCIAL ANALYTICS', overview:'Sales performance', table:'Transaction ledger', note:'Revenue activity and recorded transactions', labels:['Sales records','Transaction fields','Data source']},
      inventory: {tag:'SUPPLY OPERATIONS', overview:'Stock visibility', table:'Inventory register', note:'Stock and capacity records across operations', labels:['Stock records','Inventory fields','Data source']},
      demand: {tag:'MARKET SIGNALS', overview:'Demand monitoring', table:'Demand signal register', note:'Observed demand and historical trends', labels:['Demand records','Signal fields','Data source']},
      prediction: {tag:'PREDICTIVE PLANNING', overview:'Forecast outlook', table:'Prediction results', note:'Forecast output from your prediction API', labels:['Forecast records','Model fields','Data source']},
      pricing: {tag:'REVENUE OPTIMIZATION', overview:'Pricing decisions', table:'Pricing recommendations', note:'Price proposals and commercial decision data', labels:['Pricing records','Pricing fields','Data source']},
      approvals: {tag:'GOVERNANCE & CONTROL', overview:'Decision workflow', table:'Approval queue', note:'Pricing governance and approval status', labels:['Approval records','Review fields','Data source']},
      history: {tag:'AUDIT & COMPLIANCE', overview:'Change traceability', table:'Price change history', note:'Historical changes and audit records', labels:['History records','Audit fields','Data source']}
    };
    const config = pageConfig[page] || {tag:'OPERATIONS',overview:'Workspace overview',table:pageLabel(page),note:'Connected business data',labels:['Total records','Data attributes','Data source']};
    const columns = [...new Set(rows.filter(x=>x && typeof x === 'object').flatMap(x=>Object.keys(x)))];
    const display = key => key.replace(/([a-z])([A-Z])/g,'$1 $2').replace(/[_-]/g,' ').replace(/\b\w/g,c=>c.toUpperCase());
    const value = v => escapeHtml(formatValue(v));
    const badge = v => /^(active|approved|completed|success|available|paid)$/i.test(String(v??'')) ? 'positive' : /^(inactive|rejected|cancelled|failed|out of stock)$/i.test(String(v??'')) ? 'negative' : 'neutral';
    const cell = (v,k) => /status|state/i.test(k) && (typeof v==='string') ? `<span class="corp-status corp-${badge(v)}"><i></i>${value(v)}</span>` : `<span class="corp-cell-value" title="${value(v)}">${value(v)}</span>`;
    container.innerHTML = `<div class="corp-workspace" data-corp-page="${escapeHtml(page)}">
      <div class="corp-hero"><span class="dq-v6-page-icon">${corporateIcon(page)}</span><div class="corp-hero-orbit" aria-hidden="true"></div><div><div class="corp-eyebrow"><span class="corp-pulse"></span> ${escapeHtml(config.tag)}</div><h2>${escapeHtml(title)}</h2><p>${escapeHtml(subtitle)}</p></div><div class="corp-hero-symbol" aria-hidden="true"><div class="corp-graphic-top"><span>DEMAND SIGNAL</span><b>${rows.length} records</b></div><svg viewBox="0 0 250 82" preserveAspectRatio="none"><defs><linearGradient id="corpFill" x1="0" x2="0" y1="0" y2="1"><stop stop-color="#89f8bf" stop-opacity=".34"/><stop offset="1" stop-color="#89f8bf" stop-opacity="0"/></linearGradient></defs><path d="M0 70 L25 58 L47 64 L70 40 L92 48 L117 25 L141 36 L165 16 L189 27 L212 8 L250 13 L250 82 L0 82Z" fill="url(#corpFill)"/><path d="M0 70 L25 58 L47 64 L70 40 L92 48 L117 25 L141 36 L165 16 L189 27 L212 8 L250 13" fill="none" stroke="#9bffd0" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/><path d="M0 81H250 M0 41H250" stroke="#ffffff" stroke-opacity=".12" stroke-dasharray="4 5"/></svg><div class="corp-graphic-foot"><span>PERFORMANCE INSIGHT</span><span>● LIVE</span></div></div></div>
      <div class="corp-section-label"><span>${escapeHtml(config.overview.toUpperCase())}</span><span class="corp-section-rule"></span><span>LIVE WORKSPACE</span></div><div class="corp-stats"><div class="corp-stat"><span><i class="corp-stat-icon">${corporateIcon("database")}</i> ${escapeHtml(config.labels[0])}</span><strong>${rows.length.toLocaleString()}</strong><small>Connected data</small></div><div class="corp-stat"><span><i class="corp-stat-icon">${corporateIcon("columns")}</i> ${escapeHtml(config.labels[1])}</span><strong>${columns.length}</strong><small>Available fields</small></div><div class="corp-stat"><span><i class="corp-stat-icon">${corporateIcon("wifi")}</i> ${escapeHtml(config.labels[2])}</span><strong class="corp-connected">Live</strong><small>Spring Boot API</small></div></div>
      <section class="corp-panel"><div class="corp-panel-accent"></div><div class="corp-panel-head"><div><span class="corp-overline"> ${escapeHtml(config.tag)}</span><h3>${escapeHtml(config.table)} <span class="corp-count">${rows.length}</span></h3><p>${escapeHtml(config.note)}</p></div><div class="corp-toolbar"><label class="corp-search">${corporateIcon("search")} <input type="search" placeholder="Search records..." aria-label="Search records"></label><button type="button" class="corp-export">${corporateIcon("download")} Export CSV</button></div></div>
      <div class="corp-table-scroll">${rows.length && columns.length ? `<table class="corp-table"><thead><tr>${columns.map(k=>`<th>${escapeHtml(display(k))}</th>`).join('')}</tr></thead><tbody>${rows.map(item=>`<tr>${columns.map(k=>`<td>${cell(item?.[k],k)}</td>`).join('')}</tr>`).join('')}</tbody></table>` : `<div class="corp-empty"><span>◇</span><h4>No records yet</h4><p>Once records are available from your backend, they will appear here.</p></div>`}</div>
      <div class="corp-panel-foot"><span class="corp-visible">Showing ${rows.length} of ${rows.length} records</span><span>DemandIQ · Connected workspace</span></div></section></div>`;
    const input=container.querySelector('.corp-search input');
    const trs=[...container.querySelectorAll('.corp-table tbody tr')];
    input?.addEventListener('input',()=>{const q=input.value.toLowerCase().trim();let n=0;trs.forEach(tr=>{const match=tr.textContent.toLowerCase().includes(q);tr.hidden=!match;if(match)n++;});const counter=container.querySelector('.corp-visible');if(counter)counter.textContent=`Showing ${n} of ${rows.length} records`;});
    container.querySelector('.corp-export')?.addEventListener('click',()=>{
        if(!columns.length)return;
        const csv=[columns,...rows.map(r=>columns.map(k=>{const v=formatValue(r?.[k]);return String(v??'');}))].map(row=>row.map(v=>'"'+String(v).replace(/"/g,'""')+'"').join(',')).join('\r\n');
        const blob=new Blob([csv],{type:'text/csv;charset=utf-8'});const url=URL.createObjectURL(blob);const link=document.createElement('a');link.href=url;link.download=`demandiq-${page}.csv`;link.click();setTimeout(()=>URL.revokeObjectURL(url),1000);
    });
}


// Shared CRUD workspace for Business, Outlets, Sales and Inventory.
// Field names and enum options match the backend JPA models.
const CRUD_MODULES = {
    businesses: {
        title: 'Business management', endpoint: API_ENDPOINTS.businesses,
        columns: ['id','businessName','industry','businessType','contactEmail','contactPhone','status'],
        fields: [
            ['businessName','Business name','text',true], ['industry','Industry','text',true],
            ['businessType','Business type','text',true], ['description','Description','textarea'],
            ['contactEmail','Contact email','email'], ['contactPhone','Contact phone','text'],
            ['status','Status','select',true,['ACTIVE','INACTIVE','SUSPENDED']]
        ]
    },
    outlets: {
        title: 'Outlets & locations', endpoint: API_ENDPOINTS.outlets,
        parent: ['businessId','Business ID','business'],
        columns: ['id','outletName','city','state','country','capacity','status'],
        fields: [
            ['outletName','Outlet name','text',true], ['city','City','text',true],
            ['state','State','text',true], ['country','Country','text',true],
            ['address','Address','textarea'], ['latitude','Latitude','number'],
            ['longitude','Longitude','number'], ['capacity','Capacity','integer'],
            ['status','Status','select',true,['OPEN','TEMPORARILY_CLOSED','MAINTENANCE','PERMANENTLY_CLOSED']]
        ]
    },
    sales: {
        title: 'Sales & bookings', endpoint: API_ENDPOINTS.sales,
        parent: ['outletId','Outlet ID','outlet'], extraParent: ['productServiceId','Product/service ID','productService'],
        columns: ['id','transactionCode','transactionType','quantity','unitPrice','totalAmount','status'],
        fields: [
            ['transactionCode','Transaction code','text'],
            ['transactionType','Transaction type','select',true,['SALE','BOOKING']],
            ['quantity','Quantity','integer',true], ['unitPrice','Unit price','number',true],
            ['transactionDate','Transaction date','datetime'],
            ['customerReference','Customer reference','text'],
            ['status','Status','select',true,['PENDING','CONFIRMED','COMPLETED','CANCELLED','REFUNDED']]
        ]
    },
    inventory: {
        title: 'Inventory & capacity', endpoint: API_ENDPOINTS.inventory,
        parent: ['outletId','Outlet ID','outlet'], extraParent: ['productServiceId','Product/service ID','productService'],
        columns: ['id','recordType','totalStock','reservedStock','totalCapacity','reservedCapacity','status'],
        fields: [
            ['recordType','Record type','select',true,['PRODUCT','SERVICE']],
            ['totalStock','Total stock','integer'], ['reservedStock','Reserved stock','integer'],
            ['reorderLevel','Reorder level','integer'], ['totalCapacity','Total capacity','integer'],
            ['reservedCapacity','Reserved capacity','integer'],
            ['status','Status','select',true,['ACTIVE','INACTIVE','DISCONTINUED']]
        ]
    }
};

function renderModuleCrud(container, rows, page) {
    const cfg = CRUD_MODULES[page];
    if (!cfg) return;
    const fieldMarkup = ([key, label, type, required, choices]) => {
        const attr = required ? 'required' : '';
        if (type === 'select') return `<label>${escapeHtml(label)}<select name="${key}" ${attr}>${(choices || []).map(v => `<option value="${escapeHtml(v)}">${escapeHtml(v)}</option>`).join('')}</select></label>`;
        if (type === 'textarea') return `<label class="crud-wide">${escapeHtml(label)}<textarea name="${key}" rows="2"></textarea></label>`;
        const htmlType = type === 'integer' || type === 'number' ? 'number' : type === 'datetime' ? 'datetime-local' : type;
        const step = type === 'integer' ? 'step="1"' : type === 'number' ? 'step="any"' : '';
        return `<label>${escapeHtml(label)}<input name="${key}" type="${htmlType}" ${step} ${attr}></label>`;
    };
    const parentFields = [cfg.parent, cfg.extraParent].filter(Boolean);
    container.innerHTML = `<section class="crud-panel">
      <div class="crud-toolbar"><div><h3>${escapeHtml(cfg.title)}</h3><p>Manage your connected records.</p></div>
      ${canCreate() ? `<button type="button" class="dq-cta" data-crud-add>+ Add record</button>` : ''}</div>
      <form class="crud-form hidden" data-crud-form>
        <div class="crud-form-heading"><strong data-crud-heading>Add record</strong><button type="button" class="crud-cancel" data-crud-cancel>Cancel</button></div>
        <input type="hidden" name="recordId"><div class="crud-fields">
        ${parentFields.map(([key,label]) => fieldMarkup([key,label,'integer',true])).join('')}
        ${cfg.fields.map(fieldMarkup).join('')}</div>
        <p class="form-message" data-crud-message></p><button class="dq-cta" type="submit" data-crud-save>Save record</button>
      </form>
      <div class="crud-table-wrap"><table class="crud-table"><thead><tr>${cfg.columns.map(k => `<th>${escapeHtml(metricLabel(k))}</th>`).join('')}<th>Actions</th></tr></thead>
      <tbody>${rows.map(row => `<tr>${cfg.columns.map(k => `<td>${escapeHtml(formatValue(row[k]))}</td>`).join('')}
      <td class="crud-actions">${canEdit() ? `<button type="button" data-crud-edit="${escapeHtml(row.id)}">Edit</button>` : ''}
      ${canDelete() ? `<button type="button" class="crud-delete" data-crud-delete="${escapeHtml(row.id)}">Delete</button>` : ''}</td></tr>`).join('') || `<tr><td colspan="${cfg.columns.length+1}">No records found.</td></tr>`}</tbody></table></div>
      ${!canCreate() ? '<p class="crud-footnote">Read-only access for ANALYST.</p>' : ''}
    </section>`;
    const form = container.querySelector('[data-crud-form]');
    const message = container.querySelector('[data-crud-message]');
    const open = row => {
        form.reset(); message.textContent = '';
        form.elements.namedItem('recordId').value = row?.id ?? '';
        container.querySelector('[data-crud-heading]').textContent = row ? `Edit record #${row.id}` : 'Add record';
        for (const [key,,type] of cfg.fields) {
            const control = form.elements.namedItem(key);
            if (!control) continue;
            let value = row?.[key] ?? '';
            if (type === 'datetime' && value) value = String(value).slice(0,16);
            control.value = value;
        }
        for (const [key,,relation] of parentFields) {
            const value = row?.[relation]?.id ?? row?.[key] ?? '';
            form.elements.namedItem(key).value = value;
            form.elements.namedItem(key).disabled = !!row;
        }
        form.classList.remove('hidden');
        form.scrollIntoView({behavior:'smooth',block:'start'});
    };
    container.querySelector('[data-crud-add]')?.addEventListener('click', () => open(null));
    container.querySelector('[data-crud-cancel]').addEventListener('click', () => form.classList.add('hidden'));
    container.querySelectorAll('[data-crud-edit]').forEach(btn => btn.addEventListener('click', () => {
        if (!canEdit()) return;
        const row = rows.find(r => String(r.id) === btn.dataset.crudEdit);
        if (row) open(row);
    }));
    container.querySelectorAll('[data-crud-delete]').forEach(btn => btn.addEventListener('click', async () => {
        if (!canDelete()) return;
        const id = btn.dataset.crudDelete;
        if (!confirm(`Delete ${page} record #${id}? This cannot be undone.`)) return;
        btn.disabled = true;
        try { await apiRequest(`${cfg.endpoint}/${encodeURIComponent(id)}`, {method:'DELETE'}); await loadPage(page); }
        catch (error) { alert(`Delete failed: ${error.message}`); btn.disabled = false; }
    }));
    form.addEventListener('submit', async event => {
        event.preventDefault();
        const id = form.elements.namedItem('recordId').value;
        if (id ? !canEdit() : !canCreate()) { message.textContent = 'Your role cannot perform this operation.'; return; }
        const payload = {};
        for (const [key,,type] of cfg.fields) {
            const value = form.elements.namedItem(key).value.trim();
            if (!value && type !== 'select') { payload[key] = null; continue; }
            payload[key] = type === 'integer' || type === 'number' ? Number(value) : type === 'datetime' ? `${value}:00` : value;
        }
        let path = `${cfg.endpoint}/${encodeURIComponent(id)}`;
        if (!id) {
            path = cfg.endpoint;
            if (cfg.parent) path += `/${cfg.parent[2] === 'business' ? 'business' : 'outlet'}/${encodeURIComponent(form.elements.namedItem(cfg.parent[0]).value)}`;
            if (cfg.extraParent) path += `/product-service/${encodeURIComponent(form.elements.namedItem(cfg.extraParent[0]).value)}`;
        }
        const save = container.querySelector('[data-crud-save]');
        save.disabled = true;
        try { await apiRequest(path, {method:id?'PUT':'POST',body:JSON.stringify(payload)}); await loadPage(page); }
        catch (error) { message.textContent = `Save failed: ${error.message}`; }
        finally { save.disabled = false; }
    });
}


// Price approval operations exposed by PriceApprovalController and SecurityConfig.
// Only ADMIN/MANAGER can generate, approve, reject and apply.
function renderPricingApprovals(container, rows) {
    const allowed = canManagePricing();
    const columns = ['id','productServiceId','productName','currentPrice','recommendedPrice','status'];
    const safe = escapeHtml;
    const pick = (row, key) => {
        if (key === 'productServiceId') return row.productServiceId ?? row.productService?.id ?? '';
        if (key === 'productName') return row.productName ?? row.productService?.productName ?? row.productService?.name ?? '';
        return row[key] ?? '';
    };
    container.innerHTML = `<section class="crud-panel pricing-approval-panel">
      <div class="crud-toolbar"><div><h3>Price approval center</h3><p>Review recommendations and apply approved prices.</p></div>
      ${allowed ? `<button class="dq-cta" type="button" data-pricing-generate>Generate recommendations</button>` : '<span class="crud-footnote">Read-only access for ANALYST.</span>'}
      </div>
      <p class="form-message" data-pricing-feedback role="status"></p>
      <div class="crud-table-wrap"><table class="crud-table"><thead><tr>${columns.map(k=>`<th>${safe(metricLabel(k))}</th>`).join('')}<th>Actions</th></tr></thead>
      <tbody>${rows.map(row=>{
          const id = row.id;
          const status = String(row.status ?? '').toUpperCase();
          const pending = status === 'PENDING';
          const approved = status === 'APPROVED';
          return `<tr>${columns.map(k=>`<td>${safe(formatValue(pick(row,k)))}</td>`).join('')}
          <td class="crud-actions">${allowed && pending ? `<button type="button" data-pricing-action="approve" data-pricing-id="${safe(id)}">Approve</button><button type="button" data-pricing-action="reject" data-pricing-id="${safe(id)}">Reject</button>` : ''}
          ${allowed && approved ? `<button type="button" data-pricing-action="apply" data-pricing-id="${safe(id)}">Apply price</button>` : ''}
          ${!allowed || (!pending && !approved) ? '—' : ''}</td></tr>`;
      }).join('') || `<tr><td colspan="${columns.length+1}">No pending recommendations.</td></tr>`}</tbody></table></div>
    </section>`;
    const feedback = container.querySelector('[data-pricing-feedback]');
    const generate = container.querySelector('[data-pricing-generate]');
    generate?.addEventListener('click', async () => {
        if (!canManagePricing()) return;
        generate.disabled = true;
        feedback.textContent = 'Generating recommendations...';
        try {
            const generated = await apiRequest('/api/price-approvals/generate', {method:'POST'});
            feedback.textContent = `Generated ${Array.isArray(generated) ? generated.length : ''} recommendation(s).`;
            await loadPage('approvals');
        } catch (error) { feedback.textContent = `Generation failed: ${error.message}`; }
        finally { generate.disabled = false; }
    });
    container.querySelectorAll('[data-pricing-action]').forEach(button => button.addEventListener('click', async () => {
        if (!canManagePricing()) return;
        const action = button.dataset.pricingAction;
        const id = button.dataset.pricingId;
        if (!['approve','reject','apply'].includes(action) || !/^\d+$/.test(id)) return;
        if (!confirm(`${action === 'apply' ? 'Apply the approved price' : action === 'reject' ? 'Reject this recommendation' : 'Approve this recommendation'} #${id}?`)) return;
        let suffix = '';
        if (action === 'reject') {
            const reason = prompt('Reason for rejection (optional):');
            if (reason === null) return;
            if (reason.trim()) suffix = `?reason=${encodeURIComponent(reason.trim())}`;
        }
        button.disabled = true;
        feedback.textContent = `Processing ${action}...`;
        try {
            await apiRequest(`/api/price-approvals/${encodeURIComponent(id)}/${action}${suffix}`, {method:'PUT'});
            await loadPage('approvals');
        } catch (error) { feedback.textContent = `${action} failed: ${error.message}`; button.disabled = false; }
    }));
}

function renderProductsCrud(container, products) {
    const columns = ["id", "name", "category", "type", "basePrice", "currentPrice", "availableQuantity", "capacity", "status"];
    container.innerHTML = `
      <section class="crud-panel">
        <div class="crud-toolbar"><div><h3>Products & services</h3><p>Create, edit, or remove records from your connected database.</p></div>${canCreate() ? `<button type="button" class="dq-cta" id="addProductBtn">+ Add product / service</button>` : ""}</div>
        <form id="productForm" class="crud-form hidden">
          <div class="crud-form-heading"><strong id="productFormTitle">Add product / service</strong><button type="button" id="cancelProductBtn" class="crud-cancel">Cancel</button></div>
          <input type="hidden" id="productId">
          <div class="crud-fields">
            <label>Product / service name<input id="productName" required maxlength="150" placeholder="e.g. Rice"></label>
            <label>Category<input id="productCategory" required placeholder="e.g. Grocery"></label>
            <label>Type<select id="productType" required><option value="PRODUCT">PRODUCT</option><option value="SERVICE">SERVICE</option></select></label>
            <label>Outlet ID <input id="productOutletId" type="number" min="1" required placeholder="Existing outlet ID"></label>
            <label>Base price (₹)<input id="productBasePrice" type="number" min="0" step="0.01" required></label>
            <label>Current price (₹)<input id="productCurrentPrice" type="number" min="0" step="0.01"></label>
            <label>Available quantity<input id="productQuantity" type="number" min="0"></label>
            <label>Capacity<input id="productCapacity" type="number" min="0"></label>
            <label>Status<select id="productStatus"><option>ACTIVE</option><option>INACTIVE</option><option>OUT_OF_STOCK</option></select></label>
            <label class="crud-wide">Description<textarea id="productDescription" maxlength="500" rows="2" placeholder="Optional details"></textarea></label>
          </div>
          <p id="productFormMessage" class="form-message"></p><button type="submit" class="dq-cta" id="saveProductBtn">Save product</button>
        </form>
        <div class="crud-table-wrap"><table class="crud-table"><thead><tr>${columns.map(c=>`<th>${escapeHtml(metricLabel(c))}</th>`).join("")}<th>Actions</th></tr></thead><tbody>${products.map(item=>`<tr>${columns.map(c=>`<td>${escapeHtml(formatValue(item[c]))}</td>`).join("")}<td class="crud-actions">${canEdit() ? `<button type="button" data-edit-product="${Number(item.id)}">Edit</button>` : ''}${canDelete() ? `<button type="button" data-delete-product="${Number(item.id)}" class="crud-delete">Delete</button>` : ''}</td></tr>`).join("") || `<tr><td colspan="${columns.length+1}">No products found. Use “Add product / service” to create one.</td></tr>`}</tbody></table></div>
        <p class="crud-footnote">Creating a product requires an existing Outlet ID. Find it under Outlets & locations.</p>
      </section>`;

    const form = document.getElementById("productForm");
    const byId = id => document.getElementById(id);
    const openForm = item => {
        form.classList.remove("hidden");
        byId("productFormMessage").textContent = "";
        byId("productFormTitle").textContent = item ? `Edit product #${item.id}` : "Add product / service";
        byId("productId").value = item?.id ?? "";
        byId("productName").value = item?.name ?? "";
        byId("productCategory").value = item?.category ?? "";
        byId("productType").value = item?.type ?? "PRODUCT";
        byId("productOutletId").value = item?.outlet?.id ?? item?.outletId ?? "";
        byId("productOutletId").required = !item;
        byId("productBasePrice").value = item?.basePrice ?? "";
        byId("productCurrentPrice").value = item?.currentPrice ?? "";
        byId("productQuantity").value = item?.availableQuantity ?? "";
        byId("productCapacity").value = item?.capacity ?? "";
        byId("productStatus").value = item?.status ?? "ACTIVE";
        byId("productDescription").value = item?.description ?? "";
        form.scrollIntoView({behavior:"smooth",block:"start"});
    };
    byId("addProductBtn")?.addEventListener("click",()=>openForm(null));
    byId("cancelProductBtn").addEventListener("click",()=>form.classList.add("hidden"));
    container.querySelectorAll("[data-edit-product]").forEach(button=>button.addEventListener("click",()=>{
        const item=products.find(p=>Number(p.id)===Number(button.dataset.editProduct));
        if(item) openForm(item);
    }));
    container.querySelectorAll("[data-delete-product]").forEach(button=>button.addEventListener("click",async()=>{
        const id=button.dataset.deleteProduct;
        if(!confirm(`Delete product/service #${id}? This cannot be undone.`)) return;
        button.disabled=true;
        try { await apiRequest(`${API_ENDPOINTS.products}/${id}`,{method:"DELETE"}); await loadPage("products"); }
        catch(error) { alert(`Delete failed: ${error.message}`); button.disabled=false; }
    }));
    form.addEventListener("submit",async event=>{
        event.preventDefault();
        const id=byId("productId").value;
        const outletId=byId("productOutletId").value.trim();
        if(!id && !outletId) { byId("productFormMessage").textContent="Enter an existing Outlet ID to create this record."; return; }
        const nullableNumber=value=>value.trim()===""?null:Number(value);
        const payload={name:byId("productName").value.trim(),category:byId("productCategory").value.trim(),type:byId("productType").value,description:byId("productDescription").value.trim(),basePrice:Number(byId("productBasePrice").value),currentPrice:nullableNumber(byId("productCurrentPrice").value),availableQuantity:nullableNumber(byId("productQuantity").value),capacity:nullableNumber(byId("productCapacity").value),status:byId("productStatus").value};
        const save=byId("saveProductBtn"); save.disabled=true; save.textContent="Saving…";
        try {
            const path=id?`${API_ENDPOINTS.products}/${id}`:`${API_ENDPOINTS.products}/outlet/${encodeURIComponent(outletId)}`;
            await apiRequest(path,{method:id?"PUT":"POST",body:JSON.stringify(payload)});
            await loadPage("products");
        } catch(error) { byId("productFormMessage").textContent=`Save failed: ${error.message}`; }
        finally { save.disabled=false; save.textContent="Save product"; }
    });
}

function renderOverview(container, data) {
    return renderReferenceDashboard(container, data);
    const entries = Object.entries(data || {});
    const summaryEntries = entries.filter(([key, value]) =>
        !/top.?product|product.?name|best.?seller|top.?selling|top.?location|location.?name|region.?name|city.?name|address|description|category|industry|business.?name|outlet.?name|(?:^|[_-])id$/i.test(key) &&
        (typeof value === "number" || (
            typeof value === "string" &&
            /demand|forecast|prediction|inventory|capacity|stock|health|status|signal|approval/i.test(key)
        ))
    );
    const findMetric = (pattern) => summaryEntries.find(([key]) => pattern.test(key)) || null;
    const metricDefs = [
        { pattern: /revenue|income|grossSales|totalSalesAmount/i, label: 'Revenue', tone: 'green', icon: '₹' },
        { pattern: /totalSales|salesCount|bookingCount|transactions/i, label: 'Total sales', tone: 'blue', icon: '↗' },
        { pattern: /demand|forecast|prediction/i, label: 'Demand signal', tone: 'purple', icon: '⌁' },
        { pattern: /inventory|capacity|stock/i, label: 'Inventory & capacity', tone: 'orange', icon: '◇' }
    ];
    const user = getUser();
    const displayName = user.fullName || user.name || user.username || user.email?.split('@')[0] || 'there';
    const firstName = String(displayName).split(/[ .@_-]/)[0];
    const chosen = [];
    const used = new Set();
    metricDefs.forEach(def => {
        const entry = findMetric(def.pattern);
        if (!entry) return;
        chosen.push({...def, entry});
        used.add(entry[0]);
    });
    const extras = summaryEntries.filter(([key]) => !used.has(key));
    container.innerHTML = `
      <section class="dq-dashboard">
        <header class="dq-hero">
          <div class="dq-hero-copy">
            <span class="dq-eyebrow">WELCOME BACK, ${escapeHtml(firstName.toUpperCase())}</span>
            <h2>Smarter Pricing. <em>Stronger Demand.</em></h2>
            <p>Turn demand into actionable strategies with DemandIQ.</p>
            <button class="dq-cta" data-dashboard-page="pricing" type="button">View pricing recommendations <b>↗</b></button>
          </div>
          <div class="dq-hero-art" aria-hidden="true">
            <div class="dq-hero-orbit"><span>✳</span></div>
            <div class="dq-hero-signal"><b>AI DEMAND SIGNAL</b><strong>Pricing insights</strong><small>Powered by live workspace data</small></div>
            <svg class="dq-hero-chart" viewBox="0 0 320 150" preserveAspectRatio="none">
              <defs><linearGradient id="dqHeroFill" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#8cf0bd" stop-opacity=".42"/><stop offset="1" stop-color="#8cf0bd" stop-opacity="0"/></linearGradient></defs>
              <path class="dq-hero-chart-area" d="M4 132 L54 112 L91 119 L132 84 L174 96 L224 54 L269 60 L313 14 L313 150 L4 150 Z"/>
              <path class="dq-hero-chart-line" d="M4 132 L54 112 L91 119 L132 84 L174 96 L224 54 L269 60 L313 14"/>
              <path class="dq-hero-chart-arrow" d="M299 17 L315 12 L311 29"/>
            </svg>
            <div class="dq-hero-bars"><i></i><i></i><i></i><i></i><i></i></div>
          </div>
        </header>
        <div class="dq-heading"><div><span class="dq-kicker">YOUR WORKSPACE</span><h3>Business performance</h3></div></div>
        <div id="dqMetrics" class="dq-metrics">${chosen.map(m=>`<article class="dq-metric dq-${m.tone}${m.entry[1] == null ? ' dq-metric-unavailable' : ''}"><span class="dq-metric-icon" aria-hidden="true">${escapeHtml(m.icon)}</span><div class="dq-metric-content"><span class="dq-metric-label">${escapeHtml(m.label)}</span><strong>${escapeHtml(formatOverviewMetric(m.entry[1], m.label))}</strong><small>${m.entry[1] == null ? 'Awaiting API data' : escapeHtml(metricLabel(m.entry[0]))}</small></div><span class="dq-metric-accent" aria-hidden="true"></span></article>`).join('')}</div>
        <div class="dq-dashboard-grid">
          <section class="dq-panel dq-trend-panel"><div class="dq-panel-head"><div><span class="dq-kicker">DEMAND INTELLIGENCE</span><h3>Demand trend</h3></div><div class="dq-chart-legend"><span><i class="dq-legend-actual"></i> Recorded sales</span></div></div><div id="dqSalesTrend" class="dq-sales-chart"><div class="dq-loading"><span></span> Preparing sales trend…</div></div></section>
          <section class="dq-panel dq-products-panel"><div class="dq-panel-head"><div><span class="dq-kicker">BEST PERFORMERS</span><h3>Top products</h3></div><button class="dq-panel-link" type="button" data-dashboard-page="products">View all <b>↗</b></button></div><div class="dq-product-table-head"><span>PRODUCT</span><span>SALES</span></div><div id="dqTopProducts" class="dq-product-list"><div class="dq-loading"><span></span> Loading products…</div></div></section>
          <section class="dq-panel dq-channel-panel"><div class="dq-panel-head"><div><span class="dq-kicker">REVENUE MIX</span><h3>Sales by channel</h3></div></div><div id="dqSalesChannels" class="dq-channel-content"><div class="dq-loading"><span></span> Loading sales channels…</div></div></section>
          <section class="dq-panel dq-forecast-panel"><div class="dq-panel-head"><div><span class="dq-kicker">AI FORECAST</span><h3>Next 7 days</h3></div></div><div id="dqForecast" class="dq-forecast-content"><div class="dq-loading"><span></span> Loading forecast…</div></div></section>
          <section class="dq-panel dq-regional-panel"><div class="dq-panel-head"><div><span class="dq-kicker">LOCATION INSIGHTS</span><h3>Regional demand</h3></div></div><div id="dqRegional" class="dq-regional-content"><div class="dq-loading"><span></span> Loading regional data…</div></div></section>
          <section class="dq-panel dq-shortcuts-panel"><div class="dq-panel-head"><div><span class="dq-kicker">WORKSPACE</span><h3>Quick actions</h3></div></div><div class="dq-quick-actions"><button type="button" data-dashboard-page="products"><i>◇</i><span>Products</span></button><button type="button" data-dashboard-page="outlets"><i>⌖</i><span>Outlets</span></button><button type="button" data-dashboard-page="sales"><i>↗</i><span>Sales</span></button><button type="button" data-dashboard-page="inventory"><i>▤</i><span>Inventory</span></button><button type="button" data-dashboard-page="pricing"><i>✳</i><span>Pricing</span></button><button type="button" data-dashboard-page="reports"><i>▧</i><span>Reports</span></button></div></section>
          <section class="dq-panel dq-activity-panel"><div class="dq-panel-head"><div><span class="dq-kicker">WORKSPACE UPDATES</span><h3>Recent activity</h3></div><button class="dq-panel-link" type="button" data-dashboard-page="sales">View all <b>↗</b></button></div><div id="dqRecentSales" class="dq-record-list"><div class="dq-loading"><span></span> Loading activity…</div></div></section>
        </div>
        ${extras.length ? `<div class="dq-summary-strip"><span class="dq-summary-label">MORE WORKSPACE METRICS</span>${extras.map(([k,v], i)=>`<span class="dq-summary-chip dq-summary-chip-${i % 4}"><i>${escapeHtml(metricIcon(k))}</i><small>${escapeHtml(metricLabel(k))}</small><b>${escapeHtml(formatOverviewMetric(v, metricLabel(k)))}</b></span>`).join('')}</div>`:''}
      </section>`;

    container.querySelectorAll('[data-dashboard-scroll]').forEach(button => button.addEventListener('click', () => {
        document.getElementById(button.dataset.dashboardScroll)?.scrollIntoView({ behavior: "smooth", block: "center" });
    }));
    container.querySelectorAll('[data-dashboard-page]').forEach(button => button.addEventListener('click', () => {
        const page = button.dataset.dashboardPage;
        const navItem = document.querySelector(`.nav-item[data-page="${page}"]`);
        if (navItem) navItem.click(); else loadPage(page);
    }));
    loadDashboardRecords();
}

async function loadDashboardRecords() {
    const productHost = document.getElementById('dqTopProducts');
    const salesHost = document.getElementById('dqRecentSales');
    const chartHost = document.getElementById('dqSalesTrend');
    const channelHost = document.getElementById('dqSalesChannels');
    const forecastHost = document.getElementById('dqForecast');
    const regionalHost = document.getElementById('dqRegional');
    const metricsHost = document.getElementById('dqMetrics');
    const safeData = async path => {
        try {
            return { data: await apiRequest(path), error: null };
        } catch (error) {
            return { data: null, error: error.message };
        }
    };
    const [productsResult, salesResult, demandResult, predictionResult, inventoryResult] = await Promise.all([
        safeData(API_ENDPOINTS.products),
        safeData(API_ENDPOINTS.sales),
        safeData(API_ENDPOINTS.demand),
        safeData(API_ENDPOINTS.prediction),
        safeData(API_ENDPOINTS.inventory)
    ]);
    const getRecords = result => {
        if (Array.isArray(result.data)) return result.data;
        if (result.data && typeof result.data === "object") {
            for (const key of ["content", "items", "records", "results", "data", "predictions", "forecasts", "products", "sales", "bookings", "inventory", "outlets", "demandRecords"]) {
                if (Array.isArray(result.data[key])) return result.data[key];
            }
        }
        return [];
    };
    const getRecordCount = (result, records) => {
        if (Array.isArray(result.data) || records.length) return records.length;
        if (result.data && typeof result.data === "object") {
            const recordList = ["content", "items", "records", "results", "data", "predictions", "forecasts", "products", "sales", "bookings", "inventory", "outlets", "demandRecords"]
                .find(key => Array.isArray(result.data[key]));
            if (recordList) return result.data[recordList].length;
            const countEntry = Object.entries(result.data).find(([key, value]) =>
                /count|total|units|items|records|quantity|capacity|stock/i.test(key) &&
                typeof value === "number" &&
                Number.isFinite(value)
            );
            if (countEntry) return countEntry[1];
        }
        return null;
    };
    const products = getRecords(productsResult);
    const sales = getRecords(salesResult);
    const demand = getRecords(demandResult);
    const predictions = getRecords(predictionResult);
    const inventory = getRecords(inventoryResult);
    const dashboardEmpty = (icon, title, description, page, action) =>
        `<div class="dq-empty-state dq-empty-state-${page || "info"}"><span class="dq-empty-visual" aria-hidden="true">${icon}</span><strong>${title}</strong><p>${description}</p>${page ? `<button type="button" data-dashboard-page="${page}">${action} <b>↗</b></button>` : ""}</div>`;
    const getMetricRecord = (label, value, icon, tone) =>
        `<article class="dq-metric dq-${tone}"><span class="dq-metric-icon" aria-hidden="true">${icon}</span><div class="dq-metric-content"><span class="dq-metric-label">${label}</span><strong>${value}</strong><small>Live workspace records</small></div><span class="dq-metric-accent" aria-hidden="true"></span></article>`;
    if (metricsHost) {
        const additionalMetrics = [
            { label: "Demand signals", result: demandResult, records: demand, count: getRecordCount(demandResult, demand), icon: "⌁", tone: "purple" },
            { label: "Inventory items", result: inventoryResult, records: inventory, count: getRecordCount(inventoryResult, inventory), icon: "◇", tone: "orange" }
        ];
        additionalMetrics.forEach(metric => {
            const existing = [...metricsHost.querySelectorAll(".dq-metric-label")].some(label =>
                label.textContent.toLowerCase() === metric.label.toLowerCase()
            );
            if (existing) return;
            const card = metric.result.error || metric.count === null
                ? `<article class="dq-metric dq-${metric.tone} dq-metric-unavailable"><span class="dq-metric-icon" aria-hidden="true">${metric.icon}</span><div class="dq-metric-content"><span class="dq-metric-label">${metric.label}</span><strong>—</strong><small>Data unavailable</small></div></article>`
                : getMetricRecord(escapeHtml(metric.label), escapeHtml(formatMetricValue(metric.count)), metric.icon, metric.tone);
            metricsHost.insertAdjacentHTML("beforeend", card);
        });
    }
    const getSaleAmount = sale => {
        const amount = Number(sale.totalAmount ?? sale.amount ?? sale.totalPrice ?? sale.price);
        return Number.isFinite(amount) ? amount : null;
    };
    const formatSaleAmount = amount => {
        const numericAmount = Number(amount);
        return Number.isFinite(numericAmount)
            ? new Intl.NumberFormat(undefined, {
                style: "currency",
                currency: "INR",
                maximumFractionDigits: 0
            }).format(numericAmount)
            : formatMetricValue(amount);
    };
    if (chartHost) {
        if (salesResult.error) {
            chartHost.innerHTML = `<div class="dq-no-records">Sales trend unavailable: ${escapeHtml(salesResult.error)}</div>`;
        } else {
        const chartSales = sales
            .map((sale, index) => ({ sale, index, amount: getSaleAmount(sale) }))
            .filter(item => item.amount !== null)
            .slice(-8);
        if (!chartSales.length) {
            chartHost.innerHTML = dashboardEmpty("↗", "Your sales story starts here", "Add sales records to see revenue trends and workspace momentum.", "sales", "Explore sales");
        } else {
            const width = 600;
            const height = 190;
            const padX = 12;
            const padY = 18;
            const maxAmount = Math.max(...chartSales.map(item => item.amount), 1);
            const points = chartSales.map((item, index) => {
                const x = padX + index * (width - padX * 2) / Math.max(chartSales.length - 1, 1);
                const y = height - padY - item.amount / maxAmount * (height - padY * 2);
                return { x, y, item };
            });
            const line = points.map((point, index) =>
                `${index ? 'L' : 'M'}${point.x.toFixed(1)} ${point.y.toFixed(1)}`
            ).join(' ');
            const area = `${line} L${points[points.length - 1].x.toFixed(1)} ${height - padY} L${points[0].x.toFixed(1)} ${height - padY} Z`;
            const labels = points.map(point => {
                const rawDate = point.item.sale.saleDate ?? point.item.sale.bookingDate ?? point.item.sale.createdAt ?? point.item.sale.date;
                const date = rawDate ? new Date(rawDate) : null;
                const label = date && !Number.isNaN(date.getTime())
                    ? new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric' }).format(date)
                    : `#${point.item.index + 1}`;
                return `<span>${escapeHtml(label)}</span>`;
            }).join('');
            chartHost.innerHTML = `<div class="dq-chart-plot"><div class="dq-chart-ylabels"><span>${escapeHtml(formatMetricValue(maxAmount))}</span><span>${escapeHtml(formatMetricValue(maxAmount / 2))}</span><span>0</span></div><svg class="dq-sales-svg" viewBox="0 0 ${width} ${height}" preserveAspectRatio="none" role="img" aria-label="Sales amounts across the latest ${chartSales.length} recorded transactions"><defs><linearGradient id="dqSalesFill" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#19b77b" stop-opacity=".25"></stop><stop offset="100%" stop-color="#19b77b" stop-opacity=".015"></stop></linearGradient></defs><path class="dq-chart-area" d="${area}"></path><path class="dq-chart-line" d="${line}"></path>${points.map(point => `<circle class="dq-chart-point" cx="${point.x.toFixed(1)}" cy="${point.y.toFixed(1)}" r="4"></circle>`).join('')}</svg></div><div class="dq-chart-xlabels">${labels}</div>`;
        }
        }
    }
    if (channelHost) {
        if (salesResult.error) {
            channelHost.innerHTML = `<div class="dq-no-records">Sales channel data unavailable: ${escapeHtml(salesResult.error)}</div>`;
        } else {
            const channelTotals = new Map();
            sales.forEach(sale => {
                const channel = sale.salesChannel ?? sale.channel ?? sale.orderSource ?? sale.source;
                if (channel == null || String(channel).trim() === "") return;
                const key = String(channel).trim();
                channelTotals.set(key, (channelTotals.get(key) || 0) + 1);
            });
            const allChannels = [...channelTotals.entries()].sort((a, b) => b[1] - a[1]);
            const channels = allChannels.slice(0, 5);
            if (!channels.length) {
                channelHost.innerHTML = dashboardEmpty("◉", "Channel insights", "Tag sales with a channel to see where business is coming from.", "sales", "View sales");
            } else {
                const total = [...channelTotals.values()].reduce((sum, count) => sum + count, 0);
                let offset = 0;
                const colors = ["#0c9b70", "#2788f4", "#a35bec", "#f4a523", "#88aac4"];
                const visibleChannels = allChannels.length > 5
                    ? [...allChannels.slice(0, 4), ["Other", allChannels.slice(4).reduce((sum, [, count]) => sum + count, 0)]]
                    : channels;
                const segments = visibleChannels.map(([, count], index) => {
                    const start = offset;
                    offset += count / total * 100;
                    return `${colors[index]} ${start}% ${offset}%`;
                }).join(", ");
                channelHost.innerHTML = `<div class="dq-donut" style="--dq-donut:${segments}"><div><strong>${total}</strong><small>SALES</small></div></div><div class="dq-channel-legend">${visibleChannels.map(([name, count], index) => `<div><i style="--dq-channel-color:${colors[index]}"></i><span>${escapeHtml(name)}</span><b>${Math.round(count / total * 100)}%</b></div>`).join("")}</div>`;
            }
        }
    }
    if (forecastHost) {
        if (predictionResult.error) {
            forecastHost.innerHTML = `<div class="dq-no-records">Forecast unavailable: ${escapeHtml(predictionResult.error)}</div>`;
        } else {
            const forecastValues = predictions.map((record, index) => {
                const value = Number(record.predictedDemand ?? record.forecastDemand ?? record.forecast ?? record.predictedValue ?? record.predicted ?? record.demand ?? record.value);
                return { record, index, value };
            }).filter(item => Number.isFinite(item.value)).slice(-7);
            if (!forecastValues.length) {
                forecastHost.innerHTML = dashboardEmpty("⌁", "See what is next", "Generate a forecast to reveal upcoming demand.", "prediction", "Open forecasts");
            } else {
                const max = Math.max(...forecastValues.map(item => item.value), 1);
                forecastHost.innerHTML = `<div class="dq-forecast-bars">${forecastValues.map(({ record, index, value }) => { const rawDate = record.forecastDate ?? record.date ?? record.dateTime ?? record.targetDate; const date = rawDate ? new Date(rawDate) : null; const label = date && !Number.isNaN(date.getTime()) ? new Intl.DateTimeFormat(undefined, { month: "short", day: "numeric" }).format(date) : `Day ${index + 1}`; return `<div><span class="dq-forecast-value">${escapeHtml(formatMetricValue(value))}</span><i style="--dq-bar-height:${Math.max(8, value / max * 100)}%"></i><small>${escapeHtml(label)}</small></div>`; }).join("")}</div>`;
            }
        }
    }
    if (regionalHost) {
        if (demandResult.error) {
            regionalHost.innerHTML = `<div class="dq-no-records">Regional data unavailable: ${escapeHtml(demandResult.error)}</div>`;
        } else {
            const regions = new Map();
            demand.forEach(record => {
                const name = record.regionName ?? record.region ?? record.locationName ?? record.location ?? record.city ?? record.outletName;
                const score = Number(record.demandScore ?? record.demand ?? record.forecast ?? record.salesCount ?? record.quantity ?? 1);
                if (name == null || String(name).trim() === "" || !Number.isFinite(score)) return;
                const key = String(name).trim();
                regions.set(key, (regions.get(key) || 0) + score);
            });
            const ranked = [...regions.entries()].sort((a, b) => b[1] - a[1]).slice(0, 5);
            if (!ranked.length) {
                regionalHost.innerHTML = dashboardEmpty("⌖", "Map your demand", "Add location-level demand records to compare your regions.", "demand", "Explore demand");
            } else {
                const max = ranked[0][1] || 1;
                regionalHost.innerHTML = `<div class="dq-region-list">${ranked.map(([name, value]) => `<div class="dq-region-row"><span>${escapeHtml(name)}</span><i><b style="width:${Math.max(5, value / max * 100)}%"></b></i><strong>${escapeHtml(formatMetricValue(value))}</strong></div>`).join("")}</div>`;
            }
        }
    }
    if (productHost) {
        if (productsResult.error) productHost.innerHTML = `<div class="dq-no-records">Products unavailable: ${escapeHtml(productsResult.error)}</div>`;
        else if (!products.length) productHost.innerHTML = '<div class="dq-no-records">No product records returned by the backend.</div>';
        else {
            const salesByProduct = new Map();
            sales.forEach(s => { const id = s.productServiceId ?? s.productService?.id ?? s.product_service_id; const amount = getSaleAmount(s); if (id == null || amount === null) return; salesByProduct.set(String(id),(salesByProduct.get(String(id))||0)+amount); });
            const sorted = [...products].sort((a,b) => (salesByProduct.get(String(b.id))||0)-(salesByProduct.get(String(a.id))||0)).slice(0,5);
            const maxProductSales = Math.max(...sorted.map(p => salesByProduct.get(String(p.id)) || 0), 0);
            productHost.innerHTML = sorted.map((p,i) => { const name = p.name ?? p.productName ?? p.serviceName ?? p.title ?? `Product ${p.id ?? ''}`; const amount = salesByProduct.get(String(p.id)); const barWidth = maxProductSales > 0 && amount !== undefined ? Math.max(5, amount / maxProductSales * 100) : 0; return `<div class="dq-product-row"><span class="dq-product-rank">0${i+1}</span><span class="dq-product-name"><strong>${escapeHtml(name)}</strong><span class="dq-product-track"><i style="width:${barWidth}%"></i></span></span><span class="dq-product-value">${amount !== undefined ? escapeHtml(new Intl.NumberFormat(undefined,{style:'currency',currency:'INR',maximumFractionDigits:0}).format(amount)) : '—'}</span></div>`; }).join('');
        }
    }
    if (salesHost) {
        if (salesResult.error) salesHost.innerHTML = `<div class="dq-no-records">Recent sales unavailable: ${escapeHtml(salesResult.error)}</div>`;
        else if (!sales.length) salesHost.innerHTML = '<div class="dq-no-records">No sales records returned by the backend.</div>';
        else salesHost.innerHTML = sales.slice(-4).reverse().map(s => { const name = s.productService?.name ?? s.productName ?? s.bookingReference ?? `Sale #${s.id ?? ''}`; const amount = s.totalAmount ?? s.amount ?? s.totalPrice ?? s.price; const status = s.status ?? s.transactionStatus ?? 'Recorded'; const statusTone = /cancel|reject|fail/i.test(status) ? 'negative' : /pending|review/i.test(status) ? 'pending' : 'positive'; return `<div class="dq-sale-row"><span class="dq-sale-dot dq-sale-dot-${statusTone}"></span><span><strong>${escapeHtml(name)}</strong><small>${escapeHtml(status)}</small></span><b>${amount != null ? escapeHtml(formatSaleAmount(amount)) : '—'}</b></div>`; }).join('');
    }
}

function metricLabel(key) {
    return String(key)
        .replace(/([a-z0-9])([A-Z])/g, "$1 $2")
        .replace(/[_-]+/g, " ")
        .replace(/\s+/g, " ")
        .trim()
        .replace(/\b\w/g, character => character.toUpperCase());
}

function metricIcon(key) {
    const label = String(key).toLowerCase();

    if (/revenue|sales|booking|income/.test(label)) return "↗";
    if (/business|company|workspace/.test(label)) return "▦";
    if (/outlet|location|region/.test(label)) return "⌖";
    if (/product|service|item/.test(label)) return "◇";
    if (/inventory|capacity|stock/.test(label)) return "▤";
    if (/demand|forecast|prediction/.test(label)) return "⌁";
    if (/price|approval/.test(label)) return "↕";
    return "◫";
}

function formatMetricValue(value) {
    if (typeof value === "number" && Number.isFinite(value)) {
        return new Intl.NumberFormat().format(value);
    }

    return formatValue(value);
}

function formatOverviewMetric(value, label) {
    if (typeof value === "number" && Number.isFinite(value) && /revenue|income/i.test(label)) {
        return new Intl.NumberFormat(undefined, {
            style: "currency",
            currency: "INR",
            maximumFractionDigits: 0
        }).format(value);
    }

    return formatMetricValue(value);
}

function formatValue(value) {
    if (value === null || value === undefined) return "—";

    if (typeof value === "object") {
        return JSON.stringify(value);
    }

    return String(value);
}


/* Reference-inspired dashboard. Existing authentication and API services remain unchanged. */
function renderReferenceDashboard(container, data) {
 if(!document.querySelector('#refLucideScript')){const script=document.createElement('script');script.id='refLucideScript';script.src='https://unpkg.com/lucide@0.468.0/dist/umd/lucide.min.js';script.onload=()=>window.lucide?.createIcons();document.head.appendChild(script);}
 const user=getUser(); const name=String(user.fullName||user.name||user.username||user.email?.split('@')[0]||'Analyst');
 const icon=(n)=>`<i data-lucide="${n}"></i>`;
 const navIcons={overview:'house',businesses:'building-2',outlets:'store',products:'package',sales:'chart-no-axes-column-increasing',inventory:'database',demand:'chart-no-axes-combined',prediction:'chart-network',pricing:'tags',approvals:'shield-check',history:'history'};
 document.querySelectorAll('#mainNav .nav-item').forEach(b=>{const i=b.querySelector('.nav-icon');if(i)i.innerHTML=icon(navIcons[b.dataset.page]||'circle');});
 const sidebar=document.querySelector('#sidebar');if(sidebar){sidebar.querySelector('.sidebar-brand')?.classList.add('reference-brand');}
 const pageContent=document.querySelector('.page-content');pageContent?.classList.add('reference-content');
 const topbar=document.querySelector('.topbar');topbar?.classList.add('reference-topbar');
 const metrics=[['Revenue','indian-rupee','green',/revenue|income|totalSalesAmount/i],['Total Sales','chart-no-axes-combined','blue',/totalSales|salesCount|bookingCount|transactions/i],['Demand Signal','users-round','purple',/demandSignal|demandStatus|demandLevel/i],['Inventory Status','package','orange',/inventoryStatus|stockStatus|inventoryHealth/i]];
 const val=(re)=>Object.entries(data||{}).find(([k,v])=>re.test(k)&&(['number','string'].includes(typeof v)))?.[1];
 const money=n=>typeof n==='number'?'₹ '+n.toLocaleString('en-IN'):String(n??'—');
 const chart=(raw,color='#079967')=>{
 const values=raw.map(v=>Number(v)||0);const w=720,h=265,l=51,r=22,t=23,b=40;
 const peak=Math.max(5,...values);const upper=Math.ceil(peak/5)*5;const x=i=>l+i*(w-l-r)/Math.max(1,values.length-1),y=v=>h-b-(v/upper)*(h-t-b);
 const coords=values.map((v,i)=>[x(i),y(v)]);
 const curve=arr=>arr.map((p,i)=>i===0?`M ${p[0]} ${p[1]}`:`C ${(arr[i-1][0]+p[0])/2} ${arr[i-1][1]}, ${(arr[i-1][0]+p[0])/2} ${p[1]}, ${p[0]} ${p[1]}`).join(' ');
 const actual=curve(coords), area=actual+` L ${coords.at(-1)[0]} ${h-b} L ${l} ${h-b} Z`;
 const rolling=values.map((v,i)=>(values[Math.max(0,i-2)]+values[Math.max(0,i-1)]+v)/(i===0?3:3));
 const avg=curve(rolling.map((v,i)=>[x(i),y(v)]));
 return `<svg viewBox="0 0 ${w} ${h}" preserveAspectRatio="none" role="img" aria-label="Demand trend chart, units by day"><defs><linearGradient id="dqiTrendArea" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#16b981" stop-opacity=".32"/><stop offset="1" stop-color="#16b981" stop-opacity=".015"/></linearGradient></defs>
 ${[0,1,2,3,4].map(i=>{const v=upper-i*upper/4,yy=y(v);return `<line x1="${l}" y1="${yy}" x2="${w-r}" y2="${yy}" stroke="#e6efec" stroke-dasharray="4 5"/><text x="${l-12}" y="${yy+4}" text-anchor="end" fill="#3d5a4e" font-size="17" font-weight="700">${Math.round(v)}</text>`}).join('')}
 <line x1="${l}" y1="${t}" x2="${l}" y2="${h-b}" stroke="#9cb9ad" stroke-width="1.3" opacity=".65"/><line x1="${l}" y1="${h-b}" x2="${w-r}" y2="${h-b}" stroke="#9cb9ad" stroke-width="1.3" opacity=".65"/><path d="${area}" fill="url(#dqiTrendArea)"/><path d="${avg}" fill="none" stroke="#88a5ec" stroke-width="2.5" stroke-dasharray="6 6" stroke-linecap="round" opacity=".9"/><path d="${actual}" fill="none" stroke="${color}" stroke-width="4" stroke-linecap="round"/>
 ${coords.map(([cx,cy],i)=>`<circle cx="${cx}" cy="${cy}" r="5" fill="#fff" stroke="${color}" stroke-width="3"><title>Day ${i+1}: ${values[i]} units</title></circle>`).join('')}</svg>`;
 };
 const metricFallback={'Demand Signal':'High','Inventory Status':'Healthy'}; const metricHtml=metrics.map(([label,ico,tone,re])=>{const v=val(re);return `<article class="ref-metric"><span class="ref-metric-icon ${tone}">${icon(ico)}</span><div><p>${label}</p><strong>${v==null?(metricFallback[label]||'—'):label==='Revenue'?money(v):typeof v==='number'?v.toLocaleString('en-IN'):escapeHtml(String(v))}</strong><small>${label==='Demand Signal'?'↑ +6.7%':label==='Inventory Status'?'↑ +4.2%':label==='Revenue'?'↑ +12.5%':'↑ +8.3%'}</small></div><span class="ref-spark">${chart([3,5,4,7,6,9,8,11],tone==='blue'?'#2488ff':tone==='purple'?'#a449ff':tone==='orange'?'#ff9900':'#009d65')}</span></article>`}).join('');
 container.innerHTML=`<div class="ref-dashboard"><section class="ref-hero"><div><small>WELCOME BACK, ${escapeHtml(name.toUpperCase())}</small><h1>Smarter Pricing. Stronger Demand.</h1><p>Turn data into actionable strategies with DemandIQ.</p><button data-dashboard-page="pricing">View Pricing Recommendations &nbsp; →</button></div><div class="ref-hero-aside"><span class="ref-hero-bubble">${icon('badge-indian-rupee')}</span><div><strong>Dynamic Pricing</strong><p>Maximize revenue with<br> real-time insights</p></div><svg class="ref-hero-growth" viewBox="0 0 290 145" aria-hidden="true"><defs><linearGradient id="refGrowthFill" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#5df59d" stop-opacity=".45"/><stop offset="1" stop-color="#5df59d" stop-opacity="0"/></linearGradient></defs><g opacity=".7"><rect x="34" y="108" width="19" height="36" fill="#1cbb72"/><rect x="62" y="95" width="19" height="49" fill="#26cc7a"/><rect x="90" y="80" width="19" height="64" fill="#35d78a"/><rect x="118" y="65" width="19" height="79" fill="#45e695"/><rect x="146" y="48" width="19" height="96" fill="#58f0a0"/></g><path d="M 5 125 C 65 118 90 99 117 71 L 141 48 L 167 59 L 209 9" stroke="#90ffad" stroke-width="4" fill="none" stroke-linecap="round"/><path d="M 189 13 L 211 6 L 207 29" stroke="#90ffad" stroke-width="4" fill="none" stroke-linecap="round" stroke-linejoin="round"/></svg></div></section><section class="ref-metrics">${metricHtml}</section><div class="ref-grid"><section class="ref-panel ref-trend"><h3>Demand Trend <span class="ref-legend"><i style="color:#009d69">●</i> Sales volume <span class="ref-trend-key"><i></i> 3-day average</span></span></h3><div id="refTrend">${chart([18,27,22,39,34,47,43])}</div><div class="ref-axis">${['Mon','Tue','Wed','Thu','Fri','Sat','Sun'].map(x=>`<span>${x}</span>`).join('')}</div></section><section class="ref-panel ref-products"><h3>Top Performing Products <button data-dashboard-page="products">View All →</button></h3><div id="refProducts" class="ref-product-body"><p class="ref-muted">Loading live products…</p></div></section><section class="ref-panel ref-channels"><h3>Sales by Channel</h3><div class="ref-donut-wrap" id="refChannelWrap"><div class="ref-donut"><div>Total Sales<strong id="refTotal">—</strong></div></div><div class="ref-channel-list"><p><i style="background:#009d69"></i><span>Retail Stores</span><b>42%</b></p><p><i style="background:#2687ff"></i><span>Online</span><b>24%</b></p><p><i style="background:#a34bff"></i><span>Distributors</span><b>18%</b></p><p><i style="background:#ffa726"></i><span>Wholesale</span><b>10%</b></p><p><i style="background:#8eb6d8"></i><span>Others</span><b>6%</b></p></div></div><small class="ref-demo" id="refChannelNote">Channel breakdown unavailable until sales records include a channel.</small></section><section class="ref-panel ref-forecast"><h3>Demand Prediction (Next 7 Days) <span class="ref-increasing">↑ Increasing</span></h3><div id="refForecast" class="ref-bars">${[10,12,12.5,13,14,14.4,15].map((v,i)=>`<div><span style="height:${Math.round(v/20*100)}%"></span><small>${['Day 1','Day 2','Day 3','Day 4','Day 5','Day 6','Day 7'][i]}</small></div>`).join('')}</div><small class="ref-demo">Illustrative bars · live forecast shown when available</small></section><section class="ref-panel ref-regions"><h3>Regional Demand <span class="ref-region-subtitle">Outlet distribution</span></h3><div class="ref-region-body"><div class="ref-india"><img src="india-map.svg" alt="Map of India (illustrative outline)" /></div><div id="refRegions"><p class="ref-muted">Loading regional data…</p></div></div></section><section class="ref-panel ref-actions"><h3>Quick Actions</h3><div class="ref-actions-grid">${[['products','package','Products'],['outlets','store','Outlets'],['sales','chart-no-axes-combined','Sales'],['inventory','database','Inventory'],['approvals','shield-check','Price Approvals'],['history','file-chart-column','Reports']].map(([pg,ic,lab])=>`<button data-dashboard-page="${pg}">${icon(ic)}<span>${lab}</span></button>`).join('')}</div></section><section class="ref-panel ref-activity"><h3>Recent Activity <button data-dashboard-page="sales">View All →</button></h3><div id="refActivity"><p class="ref-muted">Loading recent activity…</p></div></section></div><footer class="ref-footer">© ${new Date().getFullYear()} DemandIQ. All rights reserved. <span>🌿 Data &nbsp; → &nbsp; Insights &nbsp; → &nbsp; Growth</span></footer></div>`;
 container.querySelectorAll('[data-dashboard-page]').forEach(b=>b.addEventListener('click',()=>document.querySelector(`#mainNav [data-page="${b.dataset.dashboardPage}"]`)?.click()));
 if(window.lucide)window.lucide.createIcons();
 const arr=x=>Array.isArray(x)?x:Array.isArray(x?.content)?x.content:Array.isArray(x?.data)?x.data:Array.isArray(x?.items)?x.items:[];
 Promise.allSettled([apiRequest(API_ENDPOINTS.products),apiRequest(API_ENDPOINTS.sales),apiRequest(API_ENDPOINTS.prediction),apiRequest(API_ENDPOINTS.outlets)]).then(results=>{
  const get=i=>results[i].status==='fulfilled'?arr(results[i].value):[];
  const products=get(0),sales=get(1),forecast=get(2),outlets=get(3);
  const productIcon=n=>/samsung|galaxy|phone|mobile/i.test(n)?'📱':/atta|flour|wheat/i.test(n)?'🌾':/dining|restaurant|meal/i.test(n)?'🍽️':/jeans|levi|clothing/i.test(n)?'👖':/bp|monitor|medical/i.test(n)?'🩺':'📦';
  const salesByProduct=new Map();sales.forEach(x=>{const k=String(x.productId??x.product?.id??x.productName??'');if(k)salesByProduct.set(k,(salesByProduct.get(k)||0)+Number(x.totalAmount??x.amount??x.revenue??0));});
  const productHost=document.getElementById('refProducts');if(productHost)productHost.innerHTML=products.length?products.slice(0,5).map((p,i)=>{const n=String(p.productName||p.name||p.serviceName||'Product');return `<div class="ref-product ref-product-simple"><span class="ref-product-emoji">${productIcon(n)}</span><div><span>${escapeHtml(n)}</span><div class="ref-product-category">${/samsung|galaxy|phone|mobile/i.test(n)?"Electronics":/atta|flour|wheat/i.test(n)?"Groceries":/dining|restaurant|meal/i.test(n)?"Hospitality":/jeans|levi|clothing/i.test(n)?"Fashion":/bp|monitor|medical/i.test(n)?"Healthcare":"Products"}</div></div></div>`}).join(''):'<p class="ref-muted">No products available.</p>';
  const activity=document.getElementById('refActivity');if(activity)activity.innerHTML=sales.length?sales.slice(0,5).map((s,i)=>`<div class="ref-activity-item"><span class="ref-activity-icon">${icon('chart-no-axes-column-increasing')}</span><div><b>Sales record ${escapeHtml(String(s.id||i+1))}</b><small>${escapeHtml(String(s.productName||s.outletName||'Transaction recorded'))}</small></div><span>${money(s.totalAmount??s.amount??s.revenue??0)}</span></div>`).join(''):'<p class="ref-muted">No recent sales records.</p>';
  const total=document.getElementById('refTotal');if(total&&sales.length)total.textContent=money(sales.reduce((sum,x)=>sum+Number(x.totalAmount??x.amount??x.revenue??0),0));
  const regions=document.getElementById('refRegions');if(regions)regions.innerHTML=outlets.length?[...outlets.reduce((m,o)=>{const k=String(o.state||o.city||o.location||'Unspecified region');m.set(k,(m.get(k)||0)+1);return m},new Map())].sort((a,b)=>b[1]-a[1]).slice(0,5).map(([region,count])=>`<p><span>${escapeHtml(region)}</span><b>${count} ${count===1?'outlet':'outlets'}</b></p>`).join(''):'<p class="ref-muted">No regional outlet records available.</p>';
  const channelNames=['Retail Stores','Online','Distributors','Wholesale','Others'];
  const channelCounts=new Map();sales.forEach(x=>{const raw=String(x.channel||x.salesChannel||x.channelName||x.orderChannel||'').trim();if(raw)channelCounts.set(raw,(channelCounts.get(raw)||0)+Number(x.totalAmount??x.amount??x.revenue??1));});
  const channelWrap=document.getElementById('refChannelWrap');const channelNote=document.getElementById('refChannelNote');
  if(channelWrap){if(channelCounts.size){const entries=[...channelCounts.entries()].sort((a,b)=>b[1]-a[1]).slice(0,5);const total=entries.reduce((a,x)=>a+x[1],0)||1;const colors=['#009d69','#2687ff','#a34bff','#ffa726','#8eb6d8'];let pos=0;const stops=entries.map(([name,v],i)=>{const start=pos;pos+=v/total*100;return `${colors[i]} ${start.toFixed(2)}% ${pos.toFixed(2)}%`});const donut=channelWrap.querySelector('.ref-donut');if(donut)donut.style.background=`conic-gradient(${stops.join(',')})`;const list=channelWrap.querySelector('.ref-channel-list');if(list)list.innerHTML=entries.map(([name,v],i)=>`<p><i style="background:${colors[i]}"></i><span>${escapeHtml(name)}</span><b>${(v/total*100).toFixed(0)}%</b></p>`).join('');if(channelNote)channelNote.textContent='Distribution based on recorded sales channels';}else{const demo=[['Retail Stores',42],['Online',24],['Distributors',18],['Wholesale',10],['Others',6]];const colors=['#00a66d','#3386ff','#a35cf5','#ffb43d','#fa687b'];let p=0;const stops=demo.map(([n,v],i)=>{const start=p;p+=v;return `${colors[i]} ${start}% ${p}%`});const donut=channelWrap.querySelector('.ref-donut');if(donut){donut.style.background=`conic-gradient(${stops.join(',')})`;donut.innerHTML='<div><small>CHANNEL</small><strong>100%</strong></div>';}const list=channelWrap.querySelector('.ref-channel-list');if(list)list.innerHTML=demo.map(([n,v],i)=>`<p><i style="background:${colors[i]}"></i><span>${n}</span><b>${v}%</b></p>`).join('');if(channelNote)channelNote.textContent='Illustrative distribution · connect channel-tagged sales for actual percentages';}}
  if(sales.length){const groups=new Map();sales.forEach(item=>{const date=String(item.saleDate||item.bookingDate||item.createdAt||'').slice(0,10);if(/^\d{4}-\d{2}-\d{2}$/.test(date))groups.set(date,(groups.get(date)||0)+Number(item.quantity??1))});if(groups.size){const latest=[...groups.keys()].sort().at(-1);const end=new Date(latest+'T12:00:00');const points=Array.from({length:7},(_,i)=>{const d=new Date(end);d.setDate(end.getDate()-6+i);const key=[d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-');return [key,groups.get(key)||0]});document.getElementById('refTrend').innerHTML=chart(points.map(x=>x[1]));const axis=document.querySelector('.ref-trend .ref-axis');if(axis)axis.innerHTML=points.map(x=>`<span>${escapeHtml(x[0].slice(5))}</span>`).join('');const legend=document.querySelector('.ref-trend .ref-legend');if(legend)legend.innerHTML='<i style="color:#009d69">●</i> Units sold <span class="ref-trend-key"><i></i> 3-day average</span>';}}
  if(forecast.length){const f=document.getElementById('refForecast');const values=forecast.slice(0,7).map(x=>Number(x.predictedDemand??x.forecast??x.demand??0));const max=Math.max(1,...values);f.innerHTML=values.map((v,i)=>`<div><span style="height:${Math.max(8,Math.min(100,v/max*100))}%"></span><small>Day ${i+1}</small></div>`).join('');f.nextElementSibling?.remove();}
  if(window.lucide)window.lucide.createIcons();
 });
}

// Inline icons for management pages only. No external icon dependency.
function corporateIcon(name) {
 const icons = {"businesses": "building-2", "outlets": "map-pin", "products": "package", "sales": "chart-no-axes-column-increasing", "inventory": "boxes", "demand": "activity", "prediction": "chart-line", "pricing": "badge-indian-rupee", "approvals": "shield-check", "history": "history", "database": "database", "columns": "columns", "wifi": "wifi", "search": "search", "download": "download"};
 const shapes = {"building-2": "<rect x=\"4\" y=\"2\" width=\"16\" height=\"20\" rx=\"2\"/><path d=\"M9 22v-4h6v4M8 6h.01M16 6h.01M12 6h.01M12 10h.01M12 14h.01M16 10h.01M16 14h.01M8 10h.01M8 14h.01\"/>", "map-pin": "<path d=\"M20 10c0 5-8 12-8 12S4 15 4 10a8 8 0 1 1 16 0Z\"/><circle cx=\"12\" cy=\"10\" r=\"2.5\"/>", "package": "<path d=\"m12 3 9 5-9 5-9-5 9-5ZM3 8v9l9 5 9-5V8M12 13v9\"/>", "chart-no-axes-column-increasing": "<path d=\"M4 20v-6h4v6M10 20V9h4v11M16 20V4h4v16\"/>", "boxes": "<path d=\"M2 10h9v9H2zM13 10h9v9h-9zM7 1h10v7H7z\"/>", "activity": "<path d=\"M2 12h4l3-8 6 16 3-8h4\"/>", "chart-line": "<path d=\"M3 3v18h18M7 16l5-6 4 3 5-8\"/>", "badge-indian-rupee": "<circle cx=\"12\" cy=\"12\" r=\"9\"/><path d=\"M8 8h8M8 11h8M9 8c5 0 5 6 0 6l6 4\"/>", "shield-check": "<path d=\"m12 2 9 4v6c0 5-4 8-9 10-5-2-9-5-9-10V6l9-4Z\"/><path d=\"m8 12 3 3 5-6\"/>", "history": "<path d=\"M3 12a9 9 0 1 0 3-7M3 4v5h5M12 7v5l4 2\"/>", "database": "<ellipse cx=\"12\" cy=\"5\" rx=\"9\" ry=\"3\"/><path d=\"M3 5v14c0 4 18 4 18 0V5M3 12c0 4 18 4 18 0\"/>", "columns": "<rect x=\"3\" y=\"3\" width=\"18\" height=\"18\" rx=\"2\"/><path d=\"M12 3v18M3 10h18\"/>", "wifi": "<path d=\"M2 8a16 16 0 0 1 20 0M5 12a11 11 0 0 1 14 0M9 16a5 5 0 0 1 6 0\"/><circle cx=\"12\" cy=\"20\" r=\"1\"/>", "search": "<circle cx=\"11\" cy=\"11\" r=\"7\"/><path d=\"m16 16 5 5\"/>", "download": "<path d=\"M12 3v13m-5-5 5 5 5-5M4 18v3h16v-3\"/>"};
 const key = icons[name] || name;
 return `<svg class="dq-v6-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${shapes[key] || shapes.database}</svg>`;
}
