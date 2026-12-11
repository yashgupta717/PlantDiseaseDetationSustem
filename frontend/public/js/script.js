/* ============================================================
   PlantCare AI — Shared JavaScript
   ============================================================ */

const API_BASE_URL = "http://localhost:8080";

/* ============================================================
   Navbar Injection
   ============================================================ */
const NAV_ITEMS = [
  { label: "Dashboard", href: "index.html" },
  { label: "Chat", href: "chat.html" },
  { label: "Detect Disease", href: "disease.html" },
  { label: "Weather", href: "weather.html" },
  { label: "Crop Guide", href: "crop-guide.html" },
  { label: "Market", href: "market.html" },
];

function getCurrentPage() {
  const path = window.location.pathname.split("/").pop() || "index.html";
  return path;
}

function injectNavbar() {
  const current = getCurrentPage();

  const desktopLinks = NAV_ITEMS.map(
    (item) =>
      `<li><a href="${item.href}" class="navbar-link ${current === item.href ? "active" : ""
      }">${item.label}</a></li>`
  ).join("");

  const mobileLinks = NAV_ITEMS.map(
    (item) =>
      `<a href="${item.href}" class="${current === item.href ? "active" : ""
      }">${item.label}</a>`
  ).join("");

  const html = `
  <nav class="navbar">
    <div class="navbar-container">
      <a href="index.html" class="navbar-logo">
        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="color: var(--primary)">
          <path d="M11 20A7 7 0 0 1 9.8 6.1C15.5 5 17 4.48 19 2c1 2 2 4.18 2 8 0 5.5-4.78 10-10 10Z"/>
          <path d="M2 21c0-3 1.85-5.36 5.08-6"/>
        </svg>
        PlantCare <span>AI</span>
      </a>
      <ul class="navbar-links">${desktopLinks}</ul>
      <div class="navbar-right navbar-right-desktop">
        <a href="profile.html" class="btn btn-ghost btn-sm">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
          Profile
        </a>
        <a href="login.html" class="btn btn-secondary btn-sm" data-logout>Logout</a>
      </div>
      <button class="navbar-hamburger" id="hamburgerBtn" aria-label="Toggle menu">
        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="4" y1="6" x2="20" y2="6"/><line x1="4" y1="12" x2="20" y2="12"/><line x1="4" y1="18" x2="20" y2="18"/></svg>
      </button>
    </div>
    <div class="navbar-mobile" id="navbarMobile">
      ${mobileLinks}
      <div class="navbar-mobile-divider"></div>
      <a href="profile.html">Profile</a>
      <a href="login.html" data-logout>Logout</a>
    </div>
  </nav>`;

  const mount = document.getElementById("navbar");
  if (mount) mount.innerHTML = html;

  document.querySelectorAll("[data-logout]").forEach((el) =>
    el.addEventListener("click", (e) => {
      e.preventDefault();
      handleLogout();
    })
  );

  const hamburger = document.getElementById("hamburgerBtn");
  const mobileMenu = document.getElementById("navbarMobile");
  if (hamburger && mobileMenu) {
    hamburger.addEventListener("click", () => {
      mobileMenu.classList.toggle("open");
    });
  }
}

/* ============================================================
   Footer Injection
   ============================================================ */
function injectFooter() {
  const mount = document.getElementById("footer");
  if (!mount) return;
  const links = NAV_ITEMS.map((item) => `<a href="${item.href}">${item.label}</a>`).join("");
  mount.innerHTML = `
  <footer class="footer">
    <div class="footer-inner">
      <div class="footer-brand">
        <a href="index.html" class="navbar-logo" style="font-size:1.05rem;">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="var(--primary)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 20A7 7 0 0 1 9.8 6.1C15.5 5 17 4.48 19 2c1 2 2 4.18 2 8 0 5.5-4.78 10-10 10Z"/><path d="M2 21c0-3 1.85-5.36 5.08-6"/></svg>
          PlantCare <span>AI</span>
        </a>
        <p style="margin-top:0.65rem; line-height:1.6;">AI-powered intelligence for healthier crops, better decisions, and smarter farming.</p>
      </div>
      <nav class="footer-links" aria-label="Footer navigation">
        ${links}
        <a href="profile.html">Profile</a>
      </nav>
    </div>
    <div class="footer-bottom">&copy; ${new Date().getFullYear()} PlantCare AI. Built for the future of farming.</div>
  </footer>`;
}

/* ============================================================
   API Helpers
   ============================================================ */
async function parseError(res) {
  let text = "";
  try { text = await res.text(); } catch { }
  return text || `Request failed: ${res.status}`;
}

async function request(endpoint, options = {}) {
  let res;
  try {
    res = await fetch(`${API_BASE_URL}${endpoint}`, {
      credentials: "include", // required for the Spring session cookie
      ...options,
    });
  } catch {
    throw new Error("Cannot reach the server. Is the backend running on localhost:8080?");
  }
  if (res.status === 401) {
    handleUnauthorized();
    throw new Error("Unauthorized");
  }
  if (!res.ok) throw new Error(await parseError(res));
  const type = res.headers.get("content-type") || "";
  return type.includes("application/json") ? res.json() : res.text();
}

const apiGet = (endpoint) => request(endpoint);

const apiPost = (endpoint, body, headers) =>
  request(endpoint, {
    method: "POST",
    headers: headers || { "Content-Type": "application/json" },
    body,
  });

const apiPut = (endpoint, body) =>
  request(endpoint, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body,
  });

const apiPostForm = (endpoint, formData) =>
  request(endpoint, { method: "POST", body: formData });

function handleUnauthorized() {
  // Only redirect if not already on login page
  if (getCurrentPage() !== "login.html") {
    window.location.href = "login.html";
  }
}

/* ============================================================
   Weather
   ============================================================ */
async function fetchWeather(city) {
  return apiGet(`/api/weather?city=${encodeURIComponent(city)}`);
}

async function fetchForecast(city, days) {
  return apiGet(
    `/api/weather/forecast?city=${encodeURIComponent(city)}&days=${days}`
  );
}

function getWeatherIcon(condition) {
  if (!condition) return "cloud";
  const c = condition.toLowerCase();
  if (c.includes("clear") || c.includes("sun")) return "sun";
  if (c.includes("rain") || c.includes("drizzle")) return "rain";
  if (c.includes("thunder") || c.includes("storm")) return "storm";
  if (c.includes("snow")) return "snow";
  if (c.includes("fog") || c.includes("mist") || c.includes("haze"))
    return "fog";
  if (c.includes("cloud") || c.includes("overcast")) return "cloud";
  return "cloud";
}

function renderWeatherIcon(type, size) {
  const s = size || 32;
  const icons = {
    sun: `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="#facc15" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/></svg>`,
    rain: `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="#60a5fa" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242"/><path d="M16 14v6"/><path d="M8 14v6"/><path d="M12 16v6"/></svg>`,
    storm: `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="#a78bfa" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242"/><path d="m13 12-3 5h4l-3 5"/></svg>`,
    snow: `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="#e0f2fe" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242"/><path d="M8 19h.01"/><path d="M8 15h.01"/><path d="M12 21h.01"/><path d="M12 17h.01"/><path d="M16 19h.01"/><path d="M16 15h.01"/></svg>`,
    fog: `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="#9fb0a6" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242"/><path d="M3 20h7"/><path d="M12 20h9"/></svg>`,
    cloud: `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="#9fb0a6" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 14.899A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.5 8.242"/></svg>`,
  };
  return icons[type] || icons.cloud;
}

/* ============================================================
   Market
   ============================================================ */
async function fetchMarket() {
  return apiGet(`/api/market`);
}

/* ============================================================
   Chat
   ============================================================ */
async function sendChatMessage(message) {
  const res = await apiPost(`/api/chat`, JSON.stringify({ message }), {
    "Content-Type": "application/json",
  });
  // Backend may return response/message/text
  return res.response || res.message || res.text || res.reply || res.answer || "No response received.";
}

/* ============================================================
   Disease Detection
   ============================================================ */
async function detectDisease(imageFile) {
  const formData = new FormData();
  formData.append("image", imageFile);
  return apiPostForm(`/api/disease/detect`, formData);
}

/* ============================================================
   Prediction Stability
   ============================================================ */
async function analyzePredictionStability(imageFile) {
  const formData = new FormData();
  formData.append("image", imageFile);
  return apiPostForm(`/api/disease/stability`, formData);
}
/* ============================================================
   Login
   ============================================================ */
async function handleLogin(email, password) {
  await apiPost("/api/auth/login", JSON.stringify({ email, password }));
  window.location.href = "index.html";
}

async function handleRegister(name, email, password) {
  await apiPost("/api/auth/register", JSON.stringify({ name, email, password }));
  // log in straight away after a successful registration
  await handleLogin(email, password);
}

async function handleLogout() {
  try { await apiPost("/api/auth/logout", "{}"); } catch { }
  window.location.href = "login.html";
}

async function fetchProfile() {
  return apiGet("/api/user/profile");
}

async function updateProfile(name, email) {
  return apiPut("/api/user/profile", JSON.stringify({ name, email }));
}

/* ============================================================
   UI Helpers
   ============================================================ */
function showElement(id, show) {
  const el = document.getElementById(id);
  if (el) el.classList.toggle("hidden", !show);
}

function setHTML(id, html) {
  const el = document.getElementById(id);
  if (el) el.innerHTML = html;
}

function showError(containerId, message, onRetry) {
  const msg =
    message ||
    "Make sure the Spring Boot backend is running on localhost:8080.";
  const el = document.getElementById(containerId);
  if (!el) return;
  el.innerHTML = `
    <div class="error-state">
      <div class="error-state-icon">
        <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>
      </div>
      <p style="font-weight:600; margin-bottom:0.25rem;">Unable to connect to PlantCare AI</p>
      <p style="color: var(--muted); font-size:0.85rem; margin-bottom:1rem;">${escapeHTML(msg)}</p>
      <button class="btn btn-secondary btn-sm" id="${containerId}-retry">Try Again</button>
    </div>`;
  if (onRetry) {
    const btn = document.getElementById(`${containerId}-retry`);
    if (btn) btn.addEventListener("click", onRetry);
  }
}

function showEmpty(containerId, message, subMessage) {
  const el = document.getElementById(containerId);
  if (!el) return;
  el.innerHTML = `
    <div class="empty-state">
      <div class="empty-state-icon">
        <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 20A7 7 0 0 1 9.8 6.1C15.5 5 17 4.48 19 2c1 2 2 4.18 2 8 0 5.5-4.78 10-10 10Z"/><path d="M2 21c0-3 1.85-5.36 5.08-6"/></svg>
      </div>
      <p style="font-weight:600; margin-bottom:0.25rem;">${message || "No data available"}</p>
      ${subMessage ? `<p style="color: var(--muted); font-size:0.85rem;">${subMessage}</p>` : ""}
    </div>`;
}

function formatFileSize(bytes) {
  if (bytes < 1024) return bytes + " B";
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + " KB";
  return (bytes / (1024 * 1024)).toFixed(2) + " MB";
}

function escapeHTML(str) {
  if (!str) return "";
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

/* ============================================================
   Page Initializer
   ============================================================ */
document.addEventListener("DOMContentLoaded", () => {
  injectNavbar();
  injectFooter();
});
