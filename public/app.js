import { initializeApp } from "https://www.gstatic.com/firebasejs/10.12.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  onAuthStateChanged,
  signOut
} from "https://www.gstatic.com/firebasejs/10.12.0/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  onSnapshot,
  query,
  where,
  runTransaction,
  writeBatch,
  serverTimestamp,
  increment,
  deleteField
} from "https://www.gstatic.com/firebasejs/10.12.0/firebase-firestore.js";

// Register Service Worker
if ("serviceWorker" in navigator) {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  });
}

// Firebase Config (Synced with Android app/google-services.json & firebase_applet_config.xml)
const firebaseConfig = {
  apiKey: "AIzaSyBbHUpi2ywg7NnJ1pEW7CS1_M5dY5Hn96k",
  authDomain: "gen-lang-client-0632132776.firebaseapp.com",
  projectId: "gen-lang-client-0632132776",
  storageBucket: "gen-lang-client-0632132776.firebasestorage.app",
  appId: "1:787860776393:android:e4d0a076000f76b2a33418"
};
const FIRESTORE_DB_ID = "ai-studio-android-sonkontr-cfdf16f6-c95b-486d-91a0-d18f39f58565";
const SHOP_ID = "raks_main";
const DEFAULT_ADMINS = ["gameboxsiyahmaske@gmail.com", "sinasitokerr.is@gmail.com"];
const DEFAULT_APK_URL = "https://son-son.raksberber.workers.dev/raks-berber.apk";
const WEB_APP_VERSION_CODE = 6;
const WEB_APP_VERSION_NAME = "1.5";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app, FIRESTORE_DB_ID);
const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: "select_account" });

// Catalog & Constants
const DEFAULT_SERVICES = [
  { id: "haircut", name: "Saç Kesimi", subtitle: "Yıkama & fön dahil klasik veya modern kesim", durationMinutes: 30, priceTl: 300, active: true, sortOrder: 1 },
  { id: "beard_cut", name: "Sakal Kesimi", subtitle: "Şekillendirme, sıcak havlu & ustura", durationMinutes: 20, priceTl: 180, active: true, sortOrder: 2 },
  { id: "hair_beard", name: "Saç Sakal Kesimi", subtitle: "Saç kesimi, sakal tasarımı ve bakım", durationMinutes: 45, priceTl: 450, active: true, sortOrder: 3 },
  { id: "skin_care", name: "Cilt Bakımı", subtitle: "Maske, buhar ve yüz bakımı", durationMinutes: 25, priceTl: 250, active: true, sortOrder: 4 },
  { id: "kids_cut", name: "Çocuk Tıraşı", subtitle: "Özenli çocuk saç kesimi", durationMinutes: 25, priceTl: 220, active: true, sortOrder: 5 }
];

const DEFAULT_STAFF = [
  { id: "recep_usta", name: "Recep Usta (Yönetici)", role: "Kurucu Usta Berber", workingHours: "09:00 - 23:00", active: true },
  { id: "personel_2", name: "Personel 2", role: "Fade & Sakal Uzmanı", workingHours: "10:00 - 22:00", active: true }
];

const DEFAULT_REVIEWS = [
  { authorName: "Murat S.", rating: 5, comment: "Recep Usta tam istediğim gibi kesti, salon tertemiz ve çalışanlar çok ilgili." },
  { authorName: "Kaan D.", rating: 5, comment: "Randevu sistemi kusursuz işliyor, hiç sıra beklemeden tıraşımı oldum. Tavsiye ederim." },
  { authorName: "Emre T.", rating: 5, comment: "Komple bakım paketi mükemmel. Sıcak havlu ve sakal tıraşı çok başarılı." }
];

const HAIR_STYLES = ["Fade", "Klasik Kesim", "Buzz Cut", "Undercut", "Uzun / Katlı", "Özel"];
const BEARD_STYLES = ["Ustura tıraşı", "Kirli sakal", "Şekillendirme", "Sadece Bıyık", "Yok"];
const TIME_SLOTS = [
  "09:00", "09:30", "10:00", "10:30", "11:00", "11:30",
  "12:00", "12:30", "13:00", "13:30", "14:00", "14:30",
  "15:00", "15:30", "16:00", "16:30", "17:00", "17:30",
  "18:00", "18:30", "19:00", "19:30", "20:00", "20:30",
  "21:00", "21:30", "22:00", "22:30"
];

// Application State
const state = {
  user: null,
  userProfile: null,
  services: [...DEFAULT_SERVICES],
  staff: [...DEFAULT_STAFF],
  reviews: [...DEFAULT_REVIEWS],
  appointments: [],
  blocks: [],
  settings: {
    shopId: SHOP_ID,
    shopOpen: true,
    showPrices: true,
    announcement: "",
    shopAddress: "Merkez Mah. Atatürk Cad. No: 24",
    openTime: "09:00",
    closeTime: "23:00",
    workingDays: "Her Gün",
    loyaltyEnabled: true,
    loyaltyPointsPerVisit: 10,
    loyaltyTargetPoints: 50,
    loyaltyRewardTitle: "Ücretsiz Saç veya Cilt Bakımı",
    loyaltyRewardNote: "Hedef puana ulaşınca randevu özetinde ödülünüzü kullanabilirsiniz.",
    downloadPageUrl: "https://son-son.raksberber.workers.dev",
    apkDownloadUrl: DEFAULT_APK_URL,
    iosDownloadUrl: "https://son-son.raksberber.workers.dev?ios=1",
    latestVersionCode: WEB_APP_VERSION_CODE,
    latestVersionName: WEB_APP_VERSION_NAME,
    updateNotes: "Doğrudan APK indirme, Web App üzerinden otomatik sürüm kontrolü ve Web App ile tam çift yönlü canlı senkronizasyon.",
    adminEmails: [...DEFAULT_ADMINS]
  },
  activeTab: "home", // home | booking | appointments | panel | reviews | profile
  bookingStep: 1, // 1: service/style, 2: staff/date/slot, 3: summary, 4: success
  draft: {
    serviceId: "haircut",
    hairStyle: "Fade",
    beardStyle: "Ustura tıraşı",
    staffId: "",
    dateIso: "",
    timeSlot: "",
    customerName: "",
    customerPhone: "",
    note: "",
    redeemReward: false,
    submitting: false,
    lastBooked: null
  },
  apptFilter: "BOOKED", // BOOKED | MINE | ALL | CANCELLED
  apptSearch: "",
  panelSubTab: "analytics", // analytics | services | staff | settings | blocks
  analyticsPeriod: "TODAY", // TODAY | DAY | MONTH | ALL
  analyticsDayIso: "",
  analyticsMonthPrefix: "",
  analyticsStaffFilter: "",
  expandedBarberIds: {},
  expandedReportDays: {},
  revenueExpanded: false,
  modalBarberFilter: "MONTH",
  ledgerOpen: false,
  ledgerTab: "calendar", // calendar | monthly | barbers
  ledgerMonth: "",
  ledgerSelectedDate: "",
  ledgerStaffFilter: "",
  ledgerShowAllHours: false,
  ledgerForcedStaffId: "",
  ledgerExpandedMonthlyDay: "",
  ledgerExpandedBarberId: "",
  blockManageStaffId: "",
  blockManageDateIso: "",
  qrMode: "webapp",
  qrInstance: null,
  privateUnsubs: [],
  mirrorCheckedOnAdminLogin: false,
  publicMirrorData: null,
  liveManifest: null,
  lastManifestCheckMs: 0
};

// Utilities
function esc(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function todayIso() {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

function upcomingDays(count = 7) {
  const trDays = ["Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi"];
  const list = [];
  for (let i = 0; i < count; i++) {
    const d = new Date();
    d.setDate(d.getDate() + i);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, "0");
    const day = String(d.getDate()).padStart(2, "0");
    const iso = `${y}-${m}-${day}`;
    const label = i === 0 ? "Bugün" : i === 1 ? "Yarın" : trDays[d.getDay()];
    list.push({ iso, label, short: `${day}.${m} ${label}` });
  }
  return list;
}

function recentAndUpcomingDays(past = 14, future = 7) {
  const list = [];
  for (let i = -past; i <= future; i++) {
    const d = new Date();
    d.setDate(d.getDate() + i);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, "0");
    const day = String(d.getDate()).padStart(2, "0");
    list.push(`${y}-${m}-${day}`);
  }
  return list.reverse();
}

function slotToEpochMillis(dateIso, timeSlot) {
  const [y, m, d] = dateIso.split("-").map(Number);
  const [hh, mm] = timeSlot.split(":").map(Number);
  return new Date(y, m - 1, d, hh, mm, 0, 0).getTime();
}

function isSlotInPast(dateIso, timeSlot) {
  return slotToEpochMillis(dateIso, timeSlot) < Date.now() - 5 * 60_000;
}

function isWithinHoursRange(slot, openTime, closeTime) {
  const open = (openTime || "09:00").trim();
  const close = (closeTime || "23:00").trim();
  if (!/^\d{2}:\d{2}$/.test(open) || !/^\d{2}:\d{2}$/.test(close)) return true;
  return slot >= open && slot < close;
}

function shiftMonthPrefix(ym, delta) {
  const parts = String(ym || todayIso().slice(0, 7)).split("-").map(Number);
  const d = new Date(parts[0] || new Date().getFullYear(), (parts[1] || 1) - 1 + delta, 1);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}`;
}

function shiftIsoDay(iso, delta) {
  const [y, m, d] = String(iso || todayIso()).split("-").map(Number);
  const dt = new Date(y, (m || 1) - 1, (d || 1) + delta);
  return `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, "0")}-${String(dt.getDate()).padStart(2, "0")}`;
}

function buildMonthGridCells(ym) {
  const [y, m] = String(ym || todayIso().slice(0, 7)).split("-").map(Number);
  const first = new Date(y, (m || 1) - 1, 1);
  const lead = (first.getDay() + 6) % 7; // Monday-first
  const daysInMonth = new Date(y, m || 1, 0).getDate();
  const cells = [];
  for (let i = 0; i < lead; i++) cells.push(null);
  for (let day = 1; day <= daysInMonth; day++) {
    cells.push(`${y}-${String(m).padStart(2, "0")}-${String(day).padStart(2, "0")}`);
  }
  while (cells.length % 7 !== 0) cells.push(null);
  return cells;
}

const TR_MONTHS = ["Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"];
const TR_WEEKDAYS = ["Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi"];

function formatMonthYearTr(ym) {
  const [y, m] = String(ym || todayIso().slice(0, 7)).split("-").map(Number);
  return `${TR_MONTHS[(m || 1) - 1] || ""} ${y || ""}`.trim();
}

function formatDayHeaderTr(iso) {
  const today = todayIso();
  const yesterday = shiftIsoDay(today, -1);
  const tomorrow = shiftIsoDay(today, 1);
  const [y, m, d] = String(iso || today).split("-").map(Number);
  const dt = new Date(y, (m || 1) - 1, d || 1);
  const base = `${d} ${TR_MONTHS[(m || 1) - 1] || ""} ${TR_WEEKDAYS[dt.getDay()] || ""}`;
  if (iso === today) return `Bugün · ${base}`;
  if (iso === yesterday) return `Dün · ${base}`;
  if (iso === tomorrow) return `Yarın · ${base}`;
  return base;
}

function getShopVisibleSlots() {
  const open = (state.settings.openTime || "09:00").trim();
  const close = (state.settings.closeTime || "23:00").trim();
  const filtered = TIME_SLOTS.filter(s => isWithinHoursRange(s, open, close));
  return filtered.length ? filtered : TIME_SLOTS;
}

function getBaseUrl() {
  if (window.location.origin && window.location.origin !== "null") {
    return (window.location.origin + window.location.pathname.replace(/\/index\.html$/, "")).replace(/\/$/, "");
  }
  return "https://son-son.raksberber.workers.dev";
}

function getWebUrl() {
  const custom = (state.settings.downloadPageUrl || "").trim();
  if (custom.startsWith("http") && !custom.toLowerCase().includes("raksberber.com")) return custom;
  return getBaseUrl();
}

function getIosUrl() {
  const custom = (state.settings.iosDownloadUrl || "").trim();
  if (custom.startsWith("http") && !custom.toLowerCase().includes("raksberber.com")) return custom;
  return `${getBaseUrl()}?ios=1`;
}

function getDefaultApkUrl() {
  if (window.location.origin && window.location.origin !== "null" && window.location.protocol.startsWith("http")) {
    return `${getBaseUrl()}/raks-berber.apk`;
  }
  return DEFAULT_APK_URL;
}

function resolveDirectApkUrl(raw) {
  const cleaned = String(raw || "").trim();
  const fallback = getDefaultApkUrl();
  if (!cleaned) return fallback;
  const noSlash = cleaned.replace(/\/+$/, "");
  const lower = noSlash.toLowerCase();
  if (
    lower.includes("github.com/gameboxsiyahmaske-lang/son-kontrol-") ||
    lower.endsWith("/releases/latest") ||
    lower.endsWith("/releases")
  ) {
    return fallback;
  }
  return cleaned;
}

function getApkUrl() {
  const manifestUrl = (state.liveManifest?.apkUrl || "").trim();
  const custom = (state.settings.apkDownloadUrl || "").trim();
  if (custom.startsWith("http")) return resolveDirectApkUrl(custom);
  if (manifestUrl.startsWith("http")) return resolveDirectApkUrl(manifestUrl);
  return getDefaultApkUrl();
}

function showToast(msg, icon = "✓") {
  const toast = document.getElementById("toast");
  document.getElementById("toast-icon").textContent = icon;
  document.getElementById("toast-text").textContent = msg;
  toast.classList.add("show");
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => toast.classList.remove("show"), 3200);
}

function getUserEmailLower() {
  return (state.user?.email || "").trim().toLowerCase();
}

function getUserRole() {
  if (!state.user) return "GUEST";
  const email = getUserEmailLower();
  const admins = (state.settings.adminEmails && state.settings.adminEmails.length)
    ? state.settings.adminEmails.map(e => e.trim().toLowerCase()).filter(Boolean)
    : DEFAULT_ADMINS;
  if (email && admins.includes(email)) return "ADMIN";
  if (email && state.staff.some(s => (s.email || "").trim().toLowerCase() === email)) return "STAFF";
  return "CUSTOMER";
}

function getCurrentStaffRecord() {
  const email = getUserEmailLower();
  if (!email) return null;
  return state.staff.find(s => (s.email || "").trim().toLowerCase() === email) || null;
}

function canCancelAppointment(appt) {
  if (!appt || appt.status !== "CONFIRMED") return false;
  const role = getUserRole();
  const isOwner = state.user && appt.userId === state.user.uid;
  const staffRec = getCurrentStaffRecord();
  const isAssigned = role === "ADMIN" || (staffRec && appt.staffId === staffRec.id);
  if (isAssigned) return true;
  if (!isOwner) return false;
  return appt.startEpochMillis - Date.now() > 60 * 60 * 1000;
}

function generateId(prefix) {
  const rand = crypto.randomUUID ? crypto.randomUUID().replace(/-/g, "") : Math.random().toString(36).slice(2) + Date.now().toString(36);
  return `${prefix}_${rand.slice(0, 14)}`;
}

// Initialize draft defaults
state.draft.dateIso = todayIso();
state.analyticsDayIso = todayIso();
state.analyticsMonthPrefix = todayIso().slice(0, 7);
state.blockManageDateIso = todayIso();

// Mirror non-PII public storefront doc whenever Admin updates settings/services/staff
async function syncPublicShopMirror() {
  if (!state.user || getUserRole() !== "ADMIN") return;
  try {
    const [settingsSnap, servicesSnap, staffSnap, reviewsSnap] = await Promise.all([
      getDoc(doc(db, "shop_settings", SHOP_ID)),
      getDocs(query(collection(db, "services"), where("shopId", "==", SHOP_ID))),
      getDocs(query(collection(db, "staff"), where("shopId", "==", SHOP_ID))),
      getDocs(query(collection(db, "reviews"), where("shopId", "==", SHOP_ID)))
    ]);

    const sData = settingsSnap.exists() ? settingsSnap.data() : state.settings;
    const activeServices = servicesSnap.docs
      .map(d => ({ id: d.id, ...d.data() }))
      .filter(s => s.active !== false)
      .sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0))
      .map(s => ({
        id: s.id,
        name: s.name || "",
        subtitle: s.subtitle || "",
        durationMinutes: Number(s.durationMinutes || 30),
        priceTl: Number(s.priceTl || 0),
        sortOrder: Number(s.sortOrder || 0)
      }));

    const activeStaff = staffSnap.docs
      .map(d => ({ id: d.id, ...d.data() }))
      .filter(s => s.active !== false)
      .slice(0, 12)
      .map(s => {
        const obj = {
          id: s.id,
          name: s.name || "",
          role: s.role || "Usta Berber",
          workingHours: s.workingHours || "09:00 - 23:00"
        };
        if (s.photoBase64) obj.photoBase64 = s.photoBase64;
        return obj;
      });

    const recentReviews = reviewsSnap.docs
      .map(d => d.data())
      .sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0))
      .slice(0, 8)
      .map(r => {
        const obj = {
          authorName: r.authorName || "Raks Misafiri",
          rating: Number(r.rating || 5),
          comment: r.comment || ""
        };
        if (r.staffName) obj.staffName = r.staffName;
        if (r.serviceName) obj.serviceName = r.serviceName;
        return obj;
      });

    await setDoc(doc(db, "public_shop", SHOP_ID), {
      shopId: SHOP_ID,
      shopOpen: sData.shopOpen !== false,
      showPrices: sData.showPrices !== false,
      announcement: sData.announcement || "",
      shopAddress: sData.shopAddress || "Merkez Mah. Atatürk Cad. No: 24",
      openTime: sData.openTime || "09:00",
      closeTime: sData.closeTime || "23:00",
      workingDays: sData.workingDays || "Her Gün",
      downloadPageUrl: sData.downloadPageUrl || "",
      apkDownloadUrl: resolveDirectApkUrl(sData.apkDownloadUrl),
      iosDownloadUrl: sData.iosDownloadUrl || "",
      latestVersionCode: Math.max(WEB_APP_VERSION_CODE, Number(sData.latestVersionCode || WEB_APP_VERSION_CODE)),
      latestVersionName: sData.latestVersionName || WEB_APP_VERSION_NAME,
      updateNotes: sData.updateNotes || "",
      services: activeServices,
      staff: activeStaff,
      reviews: recentReviews,
      updatedByUid: state.user.uid,
      updatedAt: serverTimestamp()
    });
  } catch (e) {
    console.warn("Mirror sync skipped:", e?.message || e);
  }
}

// Public Storefront Live Listener (Works before Sign-In!)
function applyPublicMirrorData(data) {
  if (!data) return;
  state.settings = {
    ...state.settings,
    shopOpen: data.shopOpen !== false,
    showPrices: data.showPrices !== false,
    announcement: data.announcement || "",
    shopAddress: data.shopAddress || state.settings.shopAddress,
    openTime: data.openTime || "09:00",
    closeTime: data.closeTime || "23:00",
    workingDays: data.workingDays || "Her Gün",
    downloadPageUrl: data.downloadPageUrl || state.settings.downloadPageUrl,
    apkDownloadUrl: resolveDirectApkUrl(data.apkDownloadUrl || state.settings.apkDownloadUrl),
    iosDownloadUrl: data.iosDownloadUrl || state.settings.iosDownloadUrl,
    latestVersionCode: Math.max(WEB_APP_VERSION_CODE, Number(data.latestVersionCode || WEB_APP_VERSION_CODE)),
    latestVersionName: data.latestVersionName || state.settings.latestVersionName || WEB_APP_VERSION_NAME,
    updateNotes: data.updateNotes || state.settings.updateNotes
  };
  if (Array.isArray(data.services) && data.services.length > 0) {
    state.services = data.services.map(s => ({ ...s, active: true }));
  }
  if (Array.isArray(data.staff) && data.staff.length > 0) {
    state.staff = data.staff.map(s => ({ ...s, active: true }));
  }
  if (Array.isArray(data.reviews) && data.reviews.length > 0) {
    state.reviews = data.reviews;
  }
}

function startPublicMirrorListener() {
  onSnapshot(doc(db, "public_shop", SHOP_ID), (snap) => {
    if (!snap.exists()) return;
    state.publicMirrorData = snap.data();
    if (state.user) return;
    applyPublicMirrorData(state.publicMirrorData);
    renderAll();
  }, () => {});
}

// Authenticated Private Listeners (1:1 with Android RaksFirestoreRepository)
function stopPrivateListeners() {
  state.privateUnsubs.forEach(u => { try { u(); } catch (_) {} });
  state.privateUnsubs = [];
}

async function ensureUserProfileInitialized(user) {
  try {
    const ref = doc(db, "users", user.uid);
    const snap = await getDoc(ref);
    if (!snap.exists()) {
      const displayName = (user.displayName || "").trim().slice(0, 80);
      await setDoc(ref, {
        userId: user.uid,
        fullName: displayName,
        preferredHairStyle: "Fade",
        preferredBeardStyle: "Ustura tıraşı",
        visitCount: 0,
        loyaltyPoints: 0,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    }
  } catch (e) {
    console.warn("ensureUserProfileInitialized:", e?.message);
  }
}

function startPrivateListeners(user) {
  stopPrivateListeners();
  ensureUserProfileInitialized(user);

  const uProfile = onSnapshot(doc(db, "users", user.uid), (snap) => {
    if (snap.exists()) {
      state.userProfile = { id: snap.id, ...snap.data() };
      if (!state.draft.customerName) {
        state.draft.customerName = state.userProfile.fullName || user.displayName || "";
      }
      if (!state.draft.customerPhone && state.userProfile.phone) {
        state.draft.customerPhone = state.userProfile.phone;
      }
      if (!state.draft.staffId && state.userProfile.favoriteStaffId) {
        state.draft.staffId = state.userProfile.favoriteStaffId;
      }
    }
    renderAll();
  });

  const uSettings = onSnapshot(doc(db, "shop_settings", SHOP_ID), (snap) => {
    if (snap.exists()) {
      state.settings = { ...state.settings, ...snap.data() };
    }
    if (!state.mirrorCheckedOnAdminLogin && getUserRole() === "ADMIN") {
      state.mirrorCheckedOnAdminLogin = true;
      syncPublicShopMirror();
    }
    renderAll();
  });

  const uServices = onSnapshot(query(collection(db, "services"), where("shopId", "==", SHOP_ID)), (snap) => {
    if (!snap.empty) {
      state.services = snap.docs
        .map(d => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0));
      const active = state.services.filter(s => s.active !== false);
      if (active.length && !active.some(s => s.id === state.draft.serviceId)) {
        state.draft.serviceId = active[0].id;
      }
    }
    renderAll();
  });

  const uStaff = onSnapshot(query(collection(db, "staff"), where("shopId", "==", SHOP_ID)), (snap) => {
    if (!snap.empty) {
      state.staff = snap.docs
        .map(d => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (a.createdAt?.toMillis?.() || 0) - (b.createdAt?.toMillis?.() || 0));
      const active = state.staff.filter(s => s.active !== false);
      if (active.length && (!state.draft.staffId || !active.some(s => s.id === state.draft.staffId))) {
        state.draft.staffId = active[0].id;
      }
    }
    renderAll();
  });

  const uAppointments = onSnapshot(query(collection(db, "appointments"), where("shopId", "==", SHOP_ID)), (snap) => {
    state.appointments = snap.docs
      .map(d => ({ id: d.id, ...d.data() }))
      .sort((a, b) => Number(a.startEpochMillis || 0) - Number(b.startEpochMillis || 0));
    renderAll();
  });

  const uBlocks = onSnapshot(query(collection(db, "barber_blocks"), where("shopId", "==", SHOP_ID)), (snap) => {
    state.blocks = snap.docs.map(d => ({ id: d.id, ...d.data() }));
    renderAll();
  });

  const uReviews = onSnapshot(query(collection(db, "reviews"), where("shopId", "==", SHOP_ID)), (snap) => {
    state.reviews = snap.docs
      .map(d => ({ id: d.id, ...d.data() }))
      .sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));
    renderAll();
  });

  state.privateUnsubs.push(uProfile, uSettings, uServices, uStaff, uAppointments, uBlocks, uReviews);
}

// Auth Handlers
async function handleGoogleSignIn() {
  try {
    await signInWithPopup(auth, googleProvider);
    showToast("Google ile giriş başarılı!");
  } catch (err) {
    console.warn("Google sign-in error:", err);
    if (err?.code === "auth/popup-blocked" || err?.code === "auth/operation-not-supported-in-this-environment") {
      try {
        await signInWithRedirect(auth, googleProvider);
        return;
      } catch (e2) {
        showToast("Giriş başlatılamadı: " + (e2?.message || ""), "⚠");
        return;
      }
    }
    if (err?.code === "auth/unauthorized-domain") {
      showToast(`Firebase Console -> Authorized Domains listesine '${location.hostname}' eklenmeli.`, "⚠");
      return;
    }
    if (err?.code === "auth/popup-closed-by-user" || err?.code === "auth/cancelled-popup-request") {
      return;
    }
    showToast(err?.message || "Google ile giriş başarısız.", "⚠");
  }
}

async function handleSignOut() {
  try {
    stopPrivateListeners();
    await signOut(auth);
    state.user = null;
    state.userProfile = null;
    state.appointments = [];
    state.blocks = [];
    state.activeTab = "home";
    state.mirrorCheckedOnAdminLogin = false;
    if (state.publicMirrorData) applyPublicMirrorData(state.publicMirrorData);
    showToast("Çıkış yapıldı.");
    renderAll();
  } catch (e) {
    showToast("Çıkış yapılırken hata oluştu.", "⚠");
  }
}

// Render Global Header & Public Storefront
function renderHeaderAndChrome() {
  const s = state.settings;
  const annEl = document.getElementById("announcement-bar");
  if (s.announcement && s.announcement.trim()) {
    annEl.textContent = s.announcement.trim();
    annEl.style.display = "block";
    document.body.classList.add("announcement-active");
  } else {
    annEl.style.display = "none";
    document.body.classList.remove("announcement-active");
  }

  const statusEl = document.getElementById("shop-status-badge");
  if (s.shopOpen !== false) {
    statusEl.className = "badge badge-open";
    statusEl.textContent = "● AÇIK";
  } else {
    statusEl.className = "badge badge-closed";
    statusEl.textContent = "● KAPALI";
  }

  const role = getUserRole();
  const roleSub = document.getElementById("header-role-sub");
  const authBtn = document.getElementById("btn-header-auth");
  if (state.user) {
    roleSub.textContent = role === "ADMIN" ? "👑 Yönetici Paneli" : role === "STAFF" ? "✂️ Personel Paneli" : "Müşteri Hesabı";
    authBtn.textContent = "Çıkış";
    authBtn.className = "btn btn-secondary btn-sm";
    authBtn.onclick = handleSignOut;
  } else {
    roleSub.textContent = "Online Randevu & VIP Bakım";
    authBtn.textContent = "Google ile Giriş Yap";
    authBtn.className = "btn btn-gold btn-sm";
    authBtn.onclick = handleGoogleSignIn;
  }

  const publicShell = document.getElementById("public-shell");
  const appShell = document.getElementById("app-shell");
  const publicBar = document.getElementById("public-mobile-bar");
  const appBar = document.getElementById("app-bottom-nav");

  if (state.user) {
    publicShell.classList.add("hidden");
    publicBar.classList.add("hidden");
    appShell.classList.remove("hidden");
    appBar.classList.remove("hidden");
  } else {
    publicShell.classList.remove("hidden");
    publicBar.classList.remove("hidden");
    appShell.classList.add("hidden");
    appBar.classList.add("hidden");
  }
}

function renderPublicStorefront() {
  const s = state.settings;
  const showPrices = s.showPrices !== false;
  const activeServices = state.services.filter(x => x.active !== false);
  const activeStaff = state.staff.filter(x => x.active !== false);

  const address = s.shopAddress || "Merkez Mah. Atatürk Cad. No: 24";
  document.getElementById("shop-address-text").textContent = address;
  document.getElementById("hero-address-subtitle").textContent =
    `${address} adresinde özenli saç kesimi, sakal tıraşı ve komple bakım ayrıcalığı.`;
  document.getElementById("shop-hours-text").textContent =
    `${s.workingDays || "Her Gün"} · ${s.openTime || "09:00"} - ${s.closeTime || "23:00"}`;
  document.getElementById("btn-maps-link").href =
    `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(address)}`;

  const mf = state.liveManifest;
  const settingsCode = Number(s.latestVersionCode || 0);
  const mfCode = Number(mf?.versionCode || 0);
  const verName = (mf && mfCode >= settingsCode)
    ? (mf.versionName || WEB_APP_VERSION_NAME)
    : (s.latestVersionName || WEB_APP_VERSION_NAME);
  const apkNotes = (mf && mfCode >= settingsCode && mf.releaseNotes) ? mf.releaseNotes : s.updateNotes;
  document.getElementById("card-apk-badge").textContent = `v${verName} · APK`;
  document.getElementById("card-apk-title").textContent = `Android APK Doğrudan İndir (v${verName})`;
  if (apkNotes) document.getElementById("card-apk-notes").textContent = apkNotes;
  const dlLink = document.getElementById("apk-download-link");
  dlLink.href = getApkUrl();
  dlLink.setAttribute("download", "raks-berber.apk");
  dlLink.textContent = `APK Dosyasını İndir (v${verName}) ⬇️`;
  document.getElementById("ios-direct-link-text").textContent = getIosUrl();

  const priceNote = document.getElementById("service-price-note");
  priceNote.textContent = showPrices ? "Nakit / Canlı Tarife" : "Fiyatlar salonda belirlenir";

  document.getElementById("services-grid").innerHTML = activeServices.map(svc => `
    <div class="service-card" onclick="window.raksApp?.openWhatsAppBookingWithService('${esc(svc.id)}')">
      <div>
        <div class="service-head">
          <span class="service-name">${esc(svc.name)}</span>
          ${showPrices ? `<span class="service-price">${Number(svc.priceTl || 0)} ₺</span>` : ""}
        </div>
        <p class="service-sub">${esc(svc.subtitle || "")}</p>
      </div>
      <div class="service-foot">
        <span>⏱ ${Number(svc.durationMinutes || 30)} dk</span>
        <span style="color: var(--gold-bright); font-weight: 700;">Seç & Randevu Al →</span>
      </div>
    </div>
  `).join("");

  document.getElementById("staff-grid").innerHTML = activeStaff.map(stf => {
    const photoHtml = stf.photoBase64
      ? `<img src="data:image/jpeg;base64,${esc(stf.photoBase64)}" class="staff-avatar" alt="${esc(stf.name)}" />`
      : `<div class="staff-avatar">${esc((stf.name || "R").charAt(0))}</div>`;
    return `
      <div class="staff-card" onclick="window.raksApp?.openWhatsAppBookingWithStaff('${esc(stf.id)}')">
        ${photoHtml}
        <div class="staff-info">
          <h4>${esc(stf.name)}</h4>
          <p>${esc(stf.role || "Usta Berber")}</p>
          <div class="staff-hours">${esc(stf.workingHours || "09:00 - 23:00")}</div>
        </div>
      </div>
    `;
  }).join("");

  const reviewsToRender = state.reviews.length ? state.reviews : DEFAULT_REVIEWS;
  document.getElementById("reviews-list").innerHTML = reviewsToRender.slice(0, 6).map(r => `
    <div class="review-card">
      <div class="review-head">
        <span class="review-author">${esc(r.authorName || "Raks Misafiri")}</span>
        <span class="review-stars">${"★".repeat(Math.max(1, Math.min(5, Number(r.rating || 5))))}</span>
      </div>
      <p class="review-comment">${esc(r.comment || "")}</p>
    </div>
  `).join("");
}

// Bottom Nav for Authenticated App Shell (Matches Android NavigationBar 1:1)
function renderBottomNav() {
  if (!state.user) return;
  const role = getUserRole();
  const panelLabel = role === "ADMIN" ? "Yönetim" : role === "STAFF" ? "Personel" : "Yorumlar";
  const panelIcon = role === "ADMIN" ? "👑" : role === "STAFF" ? "✂️" : "★";
  const panelTab = role === "CUSTOMER" ? "reviews" : "panel";

  const tabs = [
    { id: "home", icon: "🏠", label: "Ana Sayfa" },
    { id: "booking", icon: "📅", label: "Randevu Al" },
    { id: "appointments", icon: "📋", label: "Randevular" },
    { id: panelTab, icon: panelIcon, label: panelLabel },
    { id: "profile", icon: "👤", label: "Profil" }
  ];

  document.getElementById("app-bottom-nav").innerHTML = tabs.map(t => `
    <button class="nav-tab ${state.activeTab === t.id ? "active" : ""}" onclick="window.raksApp.goTab('${t.id}')">
      <span class="nav-ico">${t.icon}</span>
      <span>${t.label}</span>
    </button>
  `).join("");
}

// Authenticated App Views
function renderAuthenticatedApp() {
  if (!state.user) return;
  const shell = document.getElementById("app-shell");
  const role = getUserRole();

  if (state.activeTab === "home") {
    shell.innerHTML = renderAppHome(role);
  } else if (state.activeTab === "booking") {
    shell.innerHTML = renderAppBooking();
  } else if (state.activeTab === "appointments") {
    shell.innerHTML = renderAppAppointments(role);
  } else if (state.activeTab === "panel") {
    shell.innerHTML = role === "ADMIN" ? renderAdminPanel() : role === "STAFF" ? renderStaffPanel() : renderAppReviews();
  } else if (state.activeTab === "reviews") {
    shell.innerHTML = renderAppReviews();
  } else if (state.activeTab === "profile") {
    shell.innerHTML = renderAppProfile(role);
  }
}

function renderAppHome(role) {
  const s = state.settings;
  const showPrices = s.showPrices !== false;
  const activeServices = state.services.filter(x => x.active !== false);
  const activeStaff = state.staff.filter(x => x.active !== false);
  const profile = state.userProfile || {};
  const displayName = profile.fullName || state.user.displayName || "Değerli Misafir";

  const roleBadge = role === "ADMIN" ? "👑 YÖNETİCİ PANELİ" : role === "STAFF" ? "✂️ PERSONEL PANELİ" : "MÜŞTERİ HESABI";

  const upcomingMine = state.appointments.find(a =>
    a.userId === state.user.uid &&
    a.bookingSource !== "MANUAL" &&
    a.status === "CONFIRMED" &&
    Number(a.startEpochMillis || 0) >= Date.now() - 15 * 60_000
  );

  const loyaltyEnabled = s.loyaltyEnabled !== false;
  const loyaltyPts = Number(profile.loyaltyPoints || 0);
  const targetPts = Math.max(1, Number(s.loyaltyTargetPoints || 50));
  const pct = Math.min(100, Math.round((loyaltyPts / targetPts) * 100));

  return `
    <section class="hero" style="padding: 24px 20px;">
      <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px;">
        <span class="badge badge-gold">${roleBadge}</span>
        <span class="badge ${s.shopOpen !== false ? "badge-open" : "badge-closed"}">${s.shopOpen !== false ? "● SALON AÇIK" : "● SALON KAPALI"}</span>
      </div>
      <h1 style="font-size: 28px; margin-top: 12px;">Hoş geldin,<br/><span style="color:var(--gold-bright);">${esc(displayName)}</span></h1>
      <p style="margin-bottom: 14px;">${esc(s.shopAddress || "Merkez Mah. Atatürk Cad. No: 24")} · ${esc(s.openTime || "09:00")} – ${esc(s.closeTime || "23:00")}</p>
      <div class="hero-btns">
        <button class="btn btn-gold" onclick="window.raksApp.startNewBooking()">✂️ Yeni Randevu Al</button>
        ${role !== "CUSTOMER" ? `<button class="btn btn-outline-gold" onclick="window.raksApp.goTab('panel')">${role === "ADMIN" ? "👑 Yönetici Paneli" : "✂️ Personel Paneli"}</button>` : ""}
        <button class="btn btn-secondary" onclick="window.raksApp.goTab('reviews')">★ Yorumlar (${state.reviews.length})</button>
      </div>
    </section>

    ${upcomingMine ? `
      <div class="raks-card highlight">
        <div style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:8px; margin-bottom:8px;">
          <span class="badge badge-open">Yaklaşan Randevunuz</span>
          <strong style="color:var(--gold-bright);">${esc(upcomingMine.dateIso)} · ${esc(upcomingMine.timeSlot)}</strong>
        </div>
        <h3 style="color:#fff; font-size:16px; margin-bottom:4px;">${esc(upcomingMine.serviceName)}</h3>
        <p style="color:var(--text-muted); font-size:13px; margin-bottom:10px;">Berber: ${esc(upcomingMine.staffName)} ${showPrices ? `· ${Number(upcomingMine.priceTl || 0)} ₺ Nakit` : ""}</p>
        <div style="display:flex; gap:8px; flex-wrap:wrap;">
          ${canCancelAppointment(upcomingMine) ? `<button class="btn btn-danger btn-sm" onclick="window.raksApp.cancelAppointment('${esc(upcomingMine.id)}')">İptal Et</button>` : `<span style="font-size:11.5px; color:var(--text-muted);">1 saatten az kaldığı için iptal edilemez</span>`}
          <button class="btn btn-secondary btn-sm" onclick="window.raksApp.goTab('appointments')">Tüm Randevular →</button>
        </div>
      </div>
    ` : ""}

    ${loyaltyEnabled && role === "CUSTOMER" ? `
      <div class="raks-card">
        <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:8px;">
          <strong style="color:var(--gold-bright);">🎁 Sadakat Puanı</strong>
          <span class="badge badge-gold">${loyaltyPts} / ${targetPts} Puan</span>
        </div>
        <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
        <p style="font-size:12px; color:var(--text-muted); margin-top:8px;">
          ${loyaltyPts >= targetPts ? `🎉 Tebrikler! "${esc(s.loyaltyRewardTitle || "Ücretsiz Hizmet")}" ödülünüz hazır.` : `Ödül ("${esc(s.loyaltyRewardTitle || "Ücretsiz Hizmet")}") için ${targetPts - loyaltyPts} puan kaldı.`}
        </p>
      </div>
    ` : ""}

    <div class="section-title">
      <h2>Hizmetlerimiz</h2>
      <span>${showPrices ? "Canlı Tarife (Nakit)" : "Fiyatlar Salonda"}</span>
    </div>
    <div class="grid">
      ${activeServices.map(svc => `
        <div class="service-card" onclick="window.raksApp.pickServiceAndBook('${esc(svc.id)}')">
          <div>
            <div class="service-head">
              <span class="service-name">${esc(svc.name)}</span>
              ${showPrices ? `<span class="service-price">${Number(svc.priceTl || 0)} ₺</span>` : ""}
            </div>
            <p class="service-sub">${esc(svc.subtitle || "")}</p>
          </div>
          <div class="service-foot">
            <span>⏱ ${Number(svc.durationMinutes || 30)} dk</span>
            <span style="color:var(--gold-bright); font-weight:700;">Randevu Al →</span>
          </div>
        </div>
      `).join("")}
    </div>

    <div class="section-title">
      <h2>Usta Kadromuz</h2>
      <span>${activeStaff.length} Aktif Berber</span>
    </div>
    <div class="staff-grid">
      ${activeStaff.map(stf => `
        <div class="staff-card" onclick="window.raksApp.pickStaffAndBook('${esc(stf.id)}')">
          ${stf.photoBase64 ? `<img src="data:image/jpeg;base64,${esc(stf.photoBase64)}" class="staff-avatar" alt="${esc(stf.name)}" />` : `<div class="staff-avatar">${esc((stf.name || "R").charAt(0))}</div>`}
          <div class="staff-info">
            <h4>${esc(stf.name)}</h4>
            <p>${esc(stf.role || "Usta Berber")}</p>
            <div class="staff-hours">${esc(stf.workingHours || "09:00 - 23:00")}</div>
          </div>
        </div>
      `).join("")}
    </div>
  `;
}

// 3-Step Booking Flow (1:1 with Android BookingScreen -> DateTimeScreen -> SummaryScreen -> SuccessScreen)
function renderAppBooking() {
  const showPrices = state.settings.showPrices !== false;
  const activeServices = state.services.filter(x => x.active !== false);
  const activeStaff = state.staff.filter(x => x.active !== false);
  const d = state.draft;
  const selectedService = activeServices.find(s => s.id === d.serviceId) || activeServices[0] || DEFAULT_SERVICES[0];
  const selectedStaff = activeStaff.find(s => s.id === d.staffId) || activeStaff[0];

  if (state.bookingStep === 4 && d.lastBooked) {
    const b = d.lastBooked;
    return `
      <div class="raks-card highlight" style="text-align:center; padding: 28px 20px;">
        <div style="font-size: 46px; margin-bottom: 8px;">✅</div>
        <h2 style="font-family:'Playfair Display',serif; color:var(--gold-bright); font-size:26px; margin-bottom:8px;">Randevunuz Alındı!</h2>
        <p style="color:var(--text-muted); font-size:14px; margin-bottom:16px;">Tüm cihazlarda anlık olarak takvime işlendi.</p>
        <div class="contact-card" style="text-align:left; margin-top:0; margin-bottom:18px;">
          <div class="contact-row"><span>Müşteri</span><strong>${esc(b.customerName)}</strong></div>
          <div class="contact-row"><span>Hizmet</span><strong>${esc(b.serviceName)}</strong></div>
          <div class="contact-row"><span>Berber</span><strong>${esc(b.staffName)}</strong></div>
          <div class="contact-row"><span>Tarih & Saat</span><strong>${esc(b.dateIso)} · ${esc(b.timeSlot)}</strong></div>
          ${showPrices ? `<div class="contact-row"><span>Ücret (Nakit)</span><strong>${b.loyaltyRewardUsed ? "Ücretsiz (Ödül)" : `${b.priceTl} ₺`}</strong></div>` : ""}
        </div>
        <div style="display:flex; gap:10px; flex-wrap:wrap;">
          <button class="btn btn-gold" style="flex:1;" onclick="window.raksApp.goTab('appointments')">Randevularımı Gör</button>
          <button class="btn btn-secondary" style="flex:1;" onclick="window.raksApp.startNewBooking()">Yeni Randevu</button>
        </div>
      </div>
    `;
  }

  if (state.bookingStep === 1) {
    return `
      <div class="section-title" style="margin-top:0;">
        <h2>1. Hizmet & Stil Seçimi</h2>
        <span>Adım 1 / 3</span>
      </div>
      <div class="grid" style="margin-bottom:16px;">
        ${activeServices.map(svc => `
          <div class="service-card ${svc.id === selectedService.id ? "selected" : ""}" onclick="window.raksApp.setDraftField('serviceId','${esc(svc.id)}')">
            <div class="service-head">
              <span class="service-name">${esc(svc.name)}</span>
              ${showPrices ? `<span class="service-price">${Number(svc.priceTl || 0)} ₺</span>` : ""}
            </div>
            <p class="service-sub">${esc(svc.subtitle || "")}</p>
            <div class="service-foot"><span>⏱ ${Number(svc.durationMinutes || 30)} dk</span><span>${svc.id === selectedService.id ? "✓ Seçili" : "Seç"}</span></div>
          </div>
        `).join("")}
      </div>

      <div class="raks-card">
        <div class="form-group">
          <label>Saç Stili</label>
          <div class="chip-row">
            ${HAIR_STYLES.map(st => `<button type="button" class="chip ${d.hairStyle === st ? "active" : ""}" onclick="window.raksApp.setDraftField('hairStyle','${esc(st)}')">${esc(st)}</button>`).join("")}
          </div>
        </div>
        <div class="form-group" style="margin-bottom:0;">
          <label>Sakal Stili</label>
          <div class="chip-row">
            ${BEARD_STYLES.map(st => `<button type="button" class="chip ${d.beardStyle === st ? "active" : ""}" onclick="window.raksApp.setDraftField('beardStyle','${esc(st)}')">${esc(st)}</button>`).join("")}
          </div>
        </div>
      </div>

      <button class="btn btn-gold" style="width:100%;" onclick="window.raksApp.setBookingStep(2)">Devam: Berber & Saat Seç →</button>
    `;
  }

  if (state.bookingStep === 2) {
    const days = upcomingDays(7);
    const staffId = selectedStaff?.id || "";
    const dateIso = d.dateIso || todayIso();

    const occupiedMap = {};
    state.appointments
      .filter(a => a.dateIso === dateIso && a.staffId === staffId && a.status === "CONFIRMED")
      .forEach(a => { occupiedMap[a.timeSlot] = a; });

    const blockedMap = {};
    state.blocks
      .filter(b => b.dateIso === dateIso && b.staffId === staffId)
      .forEach(b => { blockedMap[b.timeSlot] = b; });

    const validSlots = TIME_SLOTS.filter(slot => isWithinHoursRange(slot, state.settings.openTime, state.settings.closeTime));

    return `
      <div class="section-title" style="margin-top:0;">
        <h2>2. Berber, Gün & Saat</h2>
        <span>Adım 2 / 3</span>
      </div>

      <div class="raks-card">
        <label style="font-size:12px; color:var(--text-muted); font-weight:700; display:block; margin-bottom:8px;">Usta Seçin</label>
        <div class="staff-grid">
          ${activeStaff.map(stf => `
            <div class="staff-card ${stf.id === staffId ? "selected" : ""}" onclick="window.raksApp.selectBookingStaff('${esc(stf.id)}')">
              ${stf.photoBase64 ? `<img src="data:image/jpeg;base64,${esc(stf.photoBase64)}" class="staff-avatar" alt="${esc(stf.name)}" />` : `<div class="staff-avatar">${esc((stf.name || "R").charAt(0))}</div>`}
              <div class="staff-info">
                <h4>${esc(stf.name)}</h4>
                <p>${esc(stf.role || "Usta")}</p>
                <div class="staff-hours">${esc(stf.workingHours || "09:00 - 23:00")}</div>
              </div>
            </div>
          `).join("")}
        </div>
      </div>

      <div class="raks-card">
        <label style="font-size:12px; color:var(--text-muted); font-weight:700; display:block; margin-bottom:8px;">Gün Seçin</label>
        <div class="chip-row" style="margin-bottom:14px;">
          ${days.map(day => `<button type="button" class="chip ${day.iso === dateIso ? "active" : ""}" onclick="window.raksApp.selectBookingDate('${day.iso}')">${esc(day.short)}</button>`).join("")}
        </div>

        <label style="font-size:12px; color:var(--text-muted); font-weight:700; display:block; margin-bottom:6px;">Canlı Saatler (Tüm Cihazlarla Senkronize)</label>
        <div class="slots-grid">
          ${validSlots.map(slot => {
            const occ = occupiedMap[slot];
            const blk = blockedMap[slot];
            const past = isSlotInPast(dateIso, slot);
            if (occ) {
              return `<div class="slot-pill occupied">${slot}<small>Dolu</small></div>`;
            }
            if (blk) {
              return `<div class="slot-pill blocked">${slot}<small>${esc((blk.reason || "Mola").slice(0, 10))}</small></div>`;
            }
            if (past) {
              return `<div class="slot-pill occupied" style="opacity:0.4;">${slot}<small>Geçti</small></div>`;
            }
            return `<div class="slot-pill ${d.timeSlot === slot ? "active" : ""}" onclick="window.raksApp.setDraftField('timeSlot','${slot}')">${slot}<small>Müsait</small></div>`;
          }).join("")}
        </div>
      </div>

      <div style="display:flex; gap:10px;">
        <button class="btn btn-secondary" style="flex:1;" onclick="window.raksApp.setBookingStep(1)">← Geri</button>
        <button class="btn btn-gold" style="flex:2;" ${!d.timeSlot ? "disabled" : ""} onclick="window.raksApp.setBookingStep(3)">Özet & Onayla →</button>
      </div>
    `;
  }

  // Step 3: Summary
  const profile = state.userProfile || {};
  const loyaltyPts = Number(profile.loyaltyPoints || 0);
  const targetPts = Math.max(1, Number(state.settings.loyaltyTargetPoints || 50));
  const rewardEligible = state.settings.loyaltyEnabled !== false && loyaltyPts >= targetPts;
  const finalPrice = d.redeemReward && rewardEligible ? 0 : Number(selectedService.priceTl || 0);

  return `
    <div class="section-title" style="margin-top:0;">
      <h2>3. Randevu Özeti</h2>
      <span>Adım 3 / 3</span>
    </div>

    <div class="raks-card highlight">
      <div class="contact-row"><span>Hizmet</span><strong>${esc(selectedService.name)} (${Number(selectedService.durationMinutes || 30)} dk)</strong></div>
      <div class="contact-row"><span>Saç / Sakal</span><strong>${esc(d.hairStyle)} · ${esc(d.beardStyle)}</strong></div>
      <div class="contact-row"><span>Berber</span><strong>${esc(selectedStaff?.name || "")}</strong></div>
      <div class="contact-row"><span>Tarih & Saat</span><strong>${esc(d.dateIso)} · ${esc(d.timeSlot)}</strong></div>
      ${showPrices ? `<div class="contact-row"><span>Ücret (Dükkanda Nakit)</span><strong style="color:var(--gold-bright);">${finalPrice === 0 && d.redeemReward ? "0 ₺ (Sadakat Ödülü)" : `${finalPrice} ₺`}</strong></div>` : ""}
    </div>

    ${rewardEligible ? `
      <div class="raks-card">
        <div class="switch-row">
          <div>
            <strong style="color:var(--gold-bright);">🎁 Sadakat Ödülünü Kullan (${targetPts} Puan)</strong>
            <p style="font-size:12px; color:var(--text-muted);">${esc(state.settings.loyaltyRewardTitle || "Ücretsiz Hizmet")}</p>
          </div>
          <input type="checkbox" ${d.redeemReward ? "checked" : ""} onchange="window.raksApp.setDraftField('redeemReward', this.checked)" style="width:22px; height:22px; accent-color:var(--gold);" />
        </div>
      </div>
    ` : ""}

    <div class="raks-card">
      <div class="form-group">
        <label>Ad Soyad *</label>
        <input id="summary-name" class="form-control" value="${esc(d.customerName)}" oninput="window.raksApp.draftInput('customerName', this.value)" placeholder="Örn: Ahmet Yılmaz" />
      </div>
      <div class="form-group">
        <label>Telefon Numarası</label>
        <input id="summary-phone" class="form-control" value="${esc(d.customerPhone)}" oninput="window.raksApp.draftInput('customerPhone', this.value)" placeholder="05xx xxx xx xx" />
      </div>
      <div class="form-group" style="margin-bottom:0;">
        <label>Not (İsteğe Bağlı)</label>
        <input id="summary-note" class="form-control" value="${esc(d.note)}" oninput="window.raksApp.draftInput('note', this.value)" placeholder="Örn: Yanlar kısa olsun" />
      </div>
    </div>

    <div class="raks-card" style="padding:12px 14px; font-size:12px; color:var(--text-muted);">
      💵 Online ödeme yok. Ücreti dükkanda nakit ödersiniz. Randevuya 1 saatten fazla varsa dilediğiniz zaman iptal edebilirsiniz.
    </div>

    <div style="display:flex; gap:10px;">
      <button class="btn btn-secondary" style="flex:1;" onclick="window.raksApp.setBookingStep(2)">← Saat Değiştir</button>
      <button class="btn btn-gold" style="flex:2;" ${d.submitting ? "disabled" : ""} onclick="window.raksApp.confirmOnlineBooking()">
        ${d.submitting ? "Kaydediliyor..." : "Randevuyu Onayla ✓"}
      </button>
    </div>
  `;
}

async function confirmOnlineBooking() {
  if (!state.user || state.draft.submitting) return;
  if (state.settings.shopOpen === false) {
    showToast("Salon şu an yeni randevuya kapalı.", "⚠");
    return;
  }
  const d = state.draft;
  const cleanName = (d.customerName || "").trim();
  if (cleanName.length < 3) {
    showToast("Lütfen en az 3 harfli Ad Soyad yazın.", "⚠");
    return;
  }
  const activeServices = state.services.filter(x => x.active !== false);
  const activeStaff = state.staff.filter(x => x.active !== false);
  const svc = activeServices.find(s => s.id === d.serviceId) || activeServices[0];
  const stf = activeStaff.find(s => s.id === d.staffId) || activeStaff[0];
  if (!svc || !stf || !d.dateIso || !d.timeSlot) {
    showToast("Lütfen hizmet, berber, gün ve saat seçin.", "⚠");
    return;
  }

  state.draft.submitting = true;
  renderAuthenticatedApp();

  try {
    const uid = state.user.uid;
    const apptId = generateId("appt");
    const lockId = `${stf.id}_${d.dateIso}_${d.timeSlot.replace(":", "")}`;
    const apptRef = doc(db, "appointments", apptId);
    const lockRef = doc(db, "slot_locks", lockId);
    const blockRef = doc(db, "barber_blocks", `blk_${lockId}`);
    const userRef = doc(db, "users", uid);

    const startEpochMillis = slotToEpochMillis(d.dateIso, d.timeSlot);
    const loyaltyEnabled = state.settings.loyaltyEnabled !== false;
    const targetPts = Math.max(1, Number(state.settings.loyaltyTargetPoints || 50));
    const perVisitPts = Math.max(1, Number(state.settings.loyaltyPointsPerVisit || 10));

    let rewardUsed = false;
    let pointsSpent = 0;
    let pointsAwarded = 0;

    await runTransaction(db, async (tx) => {
      const blockSnap = await tx.get(blockRef);
      const lockSnap = await tx.get(lockRef);
      const userSnap = await tx.get(userRef);

      if (blockSnap.exists()) {
        throw new Error("Bu saat berber tarafından mola/kapalı olarak işaretlenmiş.");
      }

      if (lockSnap.exists() && lockSnap.data()?.status === "CONFIRMED") {
        throw new Error("Bu saat az önce başka bir müşteri tarafından alındı. Lütfen başka saat seçin.");
      }

      const currentPoints = Number(userSnap.exists() ? (userSnap.data().loyaltyPoints || 0) : 0);
      if (loyaltyEnabled && d.redeemReward && currentPoints >= targetPts) {
        rewardUsed = true;
        pointsSpent = targetPts;
      } else if (loyaltyEnabled) {
        pointsAwarded = perVisitPts;
      }

      const apptPayload = {
        shopId: SHOP_ID,
        userId: uid,
        customerName: cleanName.slice(0, 80),
        serviceId: svc.id,
        serviceName: svc.name,
        priceTl: rewardUsed ? 0 : Number(svc.priceTl || 0),
        durationMinutes: Number(svc.durationMinutes || 30),
        hairStyle: d.hairStyle || "Fade",
        beardStyle: d.beardStyle || "—",
        staffId: stf.id,
        staffName: stf.name,
        dateIso: d.dateIso,
        timeSlot: d.timeSlot,
        startEpochMillis,
        loyaltyPointsAwarded: pointsAwarded,
        loyaltyPointsSpent: pointsSpent,
        loyaltyRewardUsed: rewardUsed,
        bookingSource: "APP",
        createdByUid: uid,
        status: "CONFIRMED",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      };
      if ((d.customerPhone || "").trim()) apptPayload.customerPhone = d.customerPhone.trim().slice(0, 30);
      if ((d.note || "").trim()) apptPayload.note = d.note.trim().slice(0, 250);
      if (rewardUsed) apptPayload.loyaltyRewardTitle = (state.settings.loyaltyRewardTitle || "Ücretsiz Hizmet").slice(0, 100);

      tx.set(apptRef, apptPayload);

      if (lockSnap.exists()) {
        tx.update(lockRef, {
          userId: uid,
          appointmentId: apptId,
          customerName: cleanName.slice(0, 80),
          status: "CONFIRMED",
          updatedAt: serverTimestamp()
        });
      } else {
        tx.set(lockRef, {
          shopId: SHOP_ID,
          userId: uid,
          appointmentId: apptId,
          customerName: cleanName.slice(0, 80),
          staffId: stf.id,
          dateIso: d.dateIso,
          timeSlot: d.timeSlot,
          status: "CONFIRMED",
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
      }

      const netDelta = pointsAwarded - pointsSpent;
      if (userSnap.exists()) {
        const nextPts = Math.max(0, Math.min(1_000_000, currentPoints + netDelta));
        const userUpdate = {
          fullName: cleanName.slice(0, 80),
          preferredHairStyle: d.hairStyle || "Fade",
          preferredBeardStyle: !d.beardStyle || d.beardStyle === "—" ? "Ustura tıraşı" : d.beardStyle,
          favoriteStaffId: stf.id,
          visitCount: increment(1),
          loyaltyPoints: nextPts,
          updatedAt: serverTimestamp()
        };
        if ((d.customerPhone || "").trim()) userUpdate.phone = d.customerPhone.trim().slice(0, 30);
        tx.update(userRef, userUpdate);
      } else {
        const userCreate = {
          userId: uid,
          fullName: cleanName.slice(0, 80),
          preferredHairStyle: d.hairStyle || "Fade",
          preferredBeardStyle: d.beardStyle || "Ustura tıraşı",
          favoriteStaffId: stf.id,
          visitCount: 1,
          loyaltyPoints: Math.max(0, netDelta),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        };
        if ((d.customerPhone || "").trim()) userCreate.phone = d.customerPhone.trim().slice(0, 30);
        tx.set(userRef, userCreate);
      }
    });

    state.draft.lastBooked = {
      customerName: cleanName,
      serviceName: svc.name,
      staffName: stf.name,
      dateIso: d.dateIso,
      timeSlot: d.timeSlot,
      priceTl: rewardUsed ? 0 : Number(svc.priceTl || 0),
      loyaltyRewardUsed: rewardUsed
    };
    state.draft.timeSlot = "";
    state.draft.note = "";
    state.draft.redeemReward = false;
    state.bookingStep = 4;
    showToast("Randevunuz başarıyla oluşturuldu!");
  } catch (e) {
    console.error("Booking error:", e);
    showToast(e?.message || "Randevu oluşturulamadı.", "⚠");
  } finally {
    state.draft.submitting = false;
    renderAll();
  }
}

// Appointments List & Management
function renderAppointmentsListHtml(role) {
  const showPrices = state.settings.showPrices !== false;
  const staffRec = getCurrentStaffRecord();
  const filter = state.apptFilter;
  const q = state.apptSearch.trim().toLowerCase();

  const roleScoped = state.appointments.filter(a => {
    if (role === "ADMIN") return true;
    if (role === "STAFF") {
      if (filter === "ALL") return true;
      return (staffRec && a.staffId === staffRec.id) || a.userId === state.user.uid;
    }
    return a.userId === state.user.uid;
  });

  const byStatus = roleScoped.filter(a => {
    if (filter === "BOOKED") return a.status === "CONFIRMED";
    if (filter === "MINE") return a.userId === state.user.uid && a.bookingSource !== "MANUAL";
    if (filter === "CANCELLED") return a.status === "CANCELLED";
    return true;
  });

  const filtered = q
    ? byStatus.filter(a =>
        (a.customerName || "").toLowerCase().includes(q) ||
        (a.staffName || "").toLowerCase().includes(q) ||
        (a.serviceName || "").toLowerCase().includes(q)
      )
    : byStatus;

  const statusLabels = {
    CONFIRMED: { text: "Onaylı", cls: "badge-open" },
    COMPLETED: { text: "Tamamlandı", cls: "badge-gold" },
    NO_SHOW: { text: "Gelmedi", cls: "badge-closed" },
    CANCELLED: { text: "İptal", cls: "badge-closed" }
  };

  if (filtered.length === 0) {
    return `<div class="raks-card" style="text-align:center; color:var(--text-muted);">Kayıt bulunamadı.</div>`;
  }

  return filtered.map(a => {
    const st = statusLabels[a.status] || statusLabels.CONFIRMED;
    const isMine = a.userId === state.user.uid;
    const isStaffAssigned = role === "ADMIN" || (staffRec && a.staffId === staffRec.id);
    const showDetail = role !== "CUSTOMER" || isMine;

    return `
      <div class="appt-card">
        <div class="appt-top">
          <div>
            <strong style="color:#fff; font-size:15px;">${esc(a.customerName)}</strong>
            <div style="font-size:12.5px; color:var(--gold-bright); font-weight:700;">${esc(a.dateIso)} · ${esc(a.timeSlot)} · ${esc(a.staffName)}</div>
          </div>
          <span class="badge ${st.cls}">${st.text}</span>
        </div>
        ${showDetail ? `
          <p style="font-size:13px; color:var(--text-muted); margin-bottom:8px;">
            ${esc(a.serviceName)} (${Number(a.durationMinutes || 30)} dk)
            ${showPrices ? `· ${a.loyaltyRewardUsed ? "Ücretsiz Ödül" : `${Number(a.priceTl || 0)} ₺`}` : ""}
            ${a.bookingSource === "MANUAL" ? " · 📞 Manuel" : ""}
          </p>
        ` : `<p style="font-size:12px; color:var(--text-muted);">Dolu saat (${esc(a.staffName)})</p>`}
        <div style="display:flex; gap:8px; flex-wrap:wrap;">
          ${isStaffAssigned && a.status === "CONFIRMED" ? `
            <button class="btn btn-success btn-sm" onclick="window.raksApp.updateApptStatus('${esc(a.id)}','COMPLETED')">✓ Tamamlandı</button>
            <button class="btn btn-secondary btn-sm" onclick="window.raksApp.updateApptStatus('${esc(a.id)}','NO_SHOW')">Gelmedi</button>
          ` : ""}
          ${canCancelAppointment(a) ? `
            <button class="btn btn-danger btn-sm" onclick="window.raksApp.cancelAppointment('${esc(a.id)}')">İptal Et</button>
          ` : ""}
        </div>
      </div>
    `;
  }).join("");
}

function renderAppAppointments(role) {
  const filter = state.apptFilter;
  const filters = [
    { id: "BOOKED", label: "Dolu Randevular" },
    { id: "MINE", label: "Benim Randevularım" },
    { id: "ALL", label: "Tümü" },
    { id: "CANCELLED", label: "İptal Edilenler" }
  ];

  return `
    <div class="section-title" style="margin-top:0;">
      <h2>Randevular</h2>
      ${role !== "CUSTOMER" ? `<button class="btn btn-gold btn-sm" onclick="window.raksApp.openManualBookingModal()">+ Manuel Müşteri</button>` : ""}
    </div>

    <div class="chip-row" style="margin-bottom:10px;">
      ${filters.map(f => `<button class="chip ${filter === f.id ? "active" : ""}" onclick="window.raksApp.setApptFilter('${f.id}')">${f.label}</button>`).join("")}
    </div>

    <div class="form-group">
      <input id="appt-search-input" class="form-control" value="${esc(state.apptSearch)}" oninput="window.raksApp.setApptSearch(this.value)" placeholder="🔍 Müşteri, berber veya hizmet ara..." />
    </div>

    <div id="appointments-list-wrap">
      ${renderAppointmentsListHtml(role)}
    </div>
  `;
}

async function cancelAppointmentById(apptId) {
  const appt = state.appointments.find(a => a.id === apptId);
  if (!appt || !state.user) return;
  const uid = state.user.uid;
  const role = getUserRole();
  const staffRec = getCurrentStaffRecord();
  const isAssigned = role === "ADMIN" || (staffRec && appt.staffId === staffRec.id);
  if (!isAssigned && appt.userId !== uid) {
    showToast("Sadece kendi randevunuzu iptal edebilirsiniz.", "⚠");
    return;
  }
  if (!canCancelAppointment(appt)) {
    showToast("Randevuya 1 saatten az kaldığı için iptal edilemez.", "⚠");
    return;
  }

  try {
    const apptRef = doc(db, "appointments", apptId);
    const lockId = `${appt.staffId}_${appt.dateIso}_${appt.timeSlot.replace(":", "")}`;
    const lockRef = doc(db, "slot_locks", lockId);
    const isSelfBooking = appt.userId === uid && appt.bookingSource !== "MANUAL";
    const userRef = doc(db, "users", uid);
    const settingsRef = doc(db, "shop_settings", SHOP_ID);

    await runTransaction(db, async (tx) => {
      const apptSnap = await tx.get(apptRef);
      const lockSnap = await tx.get(lockRef);
      const userSnap = isSelfBooking ? await tx.get(userRef) : null;
      const settingsSnap = isSelfBooking ? await tx.get(settingsRef) : null;

      if (!apptSnap.exists()) throw new Error("Randevu bulunamadı.");
      if (apptSnap.data()?.status === "CANCELLED") {
        throw new Error("Bu randevu zaten iptal edilmiş.");
      }

      tx.update(apptRef, { status: "CANCELLED", updatedAt: serverTimestamp() });

      if (lockSnap.exists() && lockSnap.data()?.appointmentId === apptId && lockSnap.data()?.status === "CONFIRMED") {
        tx.update(lockRef, { status: "CANCELLED", updatedAt: serverTimestamp() });
      }

      if (isSelfBooking && userSnap && userSnap.exists()) {
        const aData = apptSnap.data() || {};
        const awarded = Math.max(0, Number(aData.loyaltyPointsAwarded || 0));
        const rewardUsed = Boolean(aData.loyaltyRewardUsed);
        const recordedSpent = Math.max(0, Number(aData.loyaltyPointsSpent || 0));
        const targetPts = Math.max(1, Number(settingsSnap?.exists() ? (settingsSnap.data().loyaltyTargetPoints || 50) : 50));
        const refundPoints = recordedSpent > 0 ? recordedSpent : (rewardUsed ? targetPts : 0);

        const uData = userSnap.data() || {};
        const currentPoints = Math.max(0, Number(uData.loyaltyPoints || 0));
        const nextPoints = Math.max(0, Math.min(1_000_000, currentPoints - awarded + refundPoints));
        const currentVisits = Math.max(0, Number(uData.visitCount || 0));
        const nextVisits = Math.max(0, currentVisits - 1);

        tx.update(userRef, {
          loyaltyPoints: nextPoints,
          visitCount: nextVisits,
          updatedAt: serverTimestamp()
        });
      }
    });
    showToast("Randevu iptal edildi ve puanlar güncellendi.");
  } catch (e) {
    showToast(e?.message || "İptal işlemi başarısız.", "⚠");
  }
}

async function updateApptStatus(apptId, newStatus) {
  const appt = state.appointments.find(a => a.id === apptId);
  if (!appt || !state.user) return;
  try {
    const apptRef = doc(db, "appointments", apptId);
    const lockId = `${appt.staffId}_${appt.dateIso}_${appt.timeSlot.replace(":", "")}`;
    const lockRef = doc(db, "slot_locks", lockId);

    await runTransaction(db, async (tx) => {
      const apptSnap = await tx.get(apptRef);
      const lockSnap = await tx.get(lockRef);
      if (!apptSnap.exists()) throw new Error("Randevu bulunamadı.");

      tx.update(apptRef, { status: newStatus, updatedAt: serverTimestamp() });
      if (lockSnap.exists() && lockSnap.data()?.appointmentId === apptId) {
        tx.update(lockRef, { status: newStatus, updatedAt: serverTimestamp() });
      }
    });
    showToast(newStatus === "CANCELLED" ? "Randevu iptal edildi." : "Randevu durumu güncellendi.");
  } catch (e) {
    showToast(e?.message || "Güncelleme başarısız.", "⚠");
  }
}

// Staff Panel (1:1 with Android StaffScreen + StaffPerformanceReportSection)
function renderStaffPanel() {
  const myStaff = getCurrentStaffRecord();
  if (!myStaff) {
    return `<div class="raks-card">Personel kaydınız bulunamadı. Yöneticiye Gmail adresinizi ekletin.</div>`;
  }
  return `
    <div class="section-title" style="margin-top:0;">
      <h2>✂️ Personel Paneli</h2>
      <span class="badge badge-gold">${esc(myStaff.name)}</span>
    </div>
    <div class="subtab-bar">
      <button class="chip ${state.panelSubTab === "analytics" ? "active" : ""}" onclick="window.raksApp.setPanelSubTab('analytics')">Tıraş Defterim & Ciro</button>
      <button class="chip ${state.panelSubTab === "blocks" ? "active" : ""}" onclick="window.raksApp.setPanelSubTab('blocks')">Mesai & Mola / İzin</button>
      <button class="chip ${state.panelSubTab === "reviews" ? "active" : ""}" onclick="window.raksApp.setPanelSubTab('reviews')">Yorumlar</button>
    </div>
    ${state.panelSubTab === "blocks" ? renderStaffOwnSettingsAndBlocks(myStaff) : state.panelSubTab === "reviews" ? renderAppReviews() : renderPerformanceReport(myStaff.id)}
  `;
}

function renderStaffOwnSettingsAndBlocks(myStaff) {
  state.blockManageStaffId = myStaff.id;
  return `
    <div class="raks-card">
      <h3 style="color:var(--gold-bright); font-size:16px; margin-bottom:10px;">Profil & Mesai Saatim</h3>
      <div style="display:flex; align-items:center; gap:12px; margin-bottom:12px;">
        ${myStaff.photoBase64 ? `<img src="data:image/jpeg;base64,${esc(myStaff.photoBase64)}" class="staff-avatar" />` : `<div class="staff-avatar">${esc(myStaff.name.charAt(0))}</div>`}
        <div>
          <label class="btn btn-outline-gold btn-sm" style="cursor:pointer;">
            📷 Fotoğraf Değiştir
            <input type="file" accept="image/*" style="display:none;" onchange="window.raksApp.uploadStaffPhoto('${esc(myStaff.id)}', this.files[0])" />
          </label>
        </div>
      </div>
      <div class="form-group">
        <label>Çalışma Saatlerim</label>
        <div style="display:flex; gap:8px;">
          <input id="own-working-hours" class="form-control" value="${esc(myStaff.workingHours || "09:00 - 23:00")}" />
          <button class="btn btn-gold" onclick="window.raksApp.saveStaffHours('${esc(myStaff.id)}', document.getElementById('own-working-hours').value)">Kaydet</button>
        </div>
      </div>
    </div>
    ${renderBreakBlocksManager(myStaff.id)}
  `;
}

// Admin Panel (1:1 with Android StaffScreen + AdminAnalyticsSection + AdminBusinessSections)
function renderAdminPanel() {
  return `
    <div class="section-title" style="margin-top:0;">
      <h2>👑 Yönetici Paneli</h2>
      <span class="badge badge-gold">Tam Yetkili</span>
    </div>
    <div class="subtab-bar">
      <button class="chip ${state.panelSubTab === "analytics" ? "active" : ""}" onclick="window.raksApp.setPanelSubTab('analytics')">Ciro & Rapor</button>
      <button class="chip ${state.panelSubTab === "services" ? "active" : ""}" onclick="window.raksApp.setPanelSubTab('services')">Hizmet & Fiyatlar</button>
      <button class="chip ${state.panelSubTab === "staff" ? "active" : ""}" onclick="window.raksApp.setPanelSubTab('staff')">Personel</button>
      <button class="chip ${state.panelSubTab === "blocks" ? "active" : ""}" onclick="window.raksApp.setPanelSubTab('blocks')">Mola / İzin</button>
      <button class="chip ${state.panelSubTab === "settings" ? "active" : ""}" onclick="window.raksApp.setPanelSubTab('settings')">Dükkan & Ayarlar</button>
    </div>
    ${
      state.panelSubTab === "services" ? renderAdminServices() :
      state.panelSubTab === "staff" ? renderAdminStaff() :
      state.panelSubTab === "blocks" ? renderAdminBlocks() :
      state.panelSubTab === "settings" ? renderAdminSettings() :
      renderPerformanceReport(null)
    }
  `;
}

function isAdminBarberRecord(staffObj, staffName) {
  const admins = (state.settings.adminEmails && state.settings.adminEmails.length)
    ? state.settings.adminEmails.map(e => String(e || "").trim().toLowerCase()).filter(Boolean)
    : DEFAULT_ADMINS;
  const email = String(staffObj?.email || "").trim().toLowerCase();
  return Boolean(
    staffObj?.isOwnerAdmin ||
    (email && admins.includes(email)) ||
    String(staffName || "").toLowerCase().includes("yönetici")
  );
}

function buildBarberSummaries(period, selectedDayIso, selectedMonthPrefix) {
  const today = todayIso();
  const currentMonth = today.slice(0, 7);
  const allActive = state.appointments.filter(a => a.status === "CONFIRMED" || a.status === "COMPLETED");

  const rosterMap = new Map();
  state.staff.forEach(s => {
    rosterMap.set(s.id, { staffId: s.id, staffName: s.name, isAdmin: isAdminBarberRecord(s, s.name) });
  });
  allActive.forEach(a => {
    if (a.staffId && !rosterMap.has(a.staffId)) {
      rosterMap.set(a.staffId, {
        staffId: a.staffId,
        staffName: a.staffName || "Berber",
        isAdmin: isAdminBarberRecord(null, a.staffName)
      });
    }
  });

  return Array.from(rosterMap.values()).map(meta => {
    const allForBarber = allActive.filter(a => a.staffId === meta.staffId);
    const todayAppts = allForBarber.filter(a => a.dateIso === today);
    const monthAppts = allForBarber.filter(a => (a.dateIso || "").startsWith(currentMonth));
    const periodAppts = allForBarber.filter(a => {
      if (period === "TODAY") return a.dateIso === today;
      if (period === "DAY") return a.dateIso === selectedDayIso;
      if (period === "MONTH") return (a.dateIso || "").startsWith(selectedMonthPrefix);
      return true;
    });
    const sumRev = list => list.filter(a => !a.loyaltyRewardUsed).reduce((sum, a) => sum + Number(a.priceTl || 0), 0);
    return {
      ...meta,
      todayAppts,
      monthAppts,
      periodAppts,
      allAppts: allForBarber,
      todayCount: todayAppts.length,
      monthCount: monthAppts.length,
      periodCount: periodAppts.length,
      periodDone: periodAppts.filter(a => a.status === "COMPLETED").length,
      periodManual: periodAppts.filter(a => a.bookingSource === "MANUAL").length,
      todayRevenue: sumRev(todayAppts),
      monthRevenue: sumRev(monthAppts),
      periodRevenue: sumRev(periodAppts),
      allRevenue: sumRev(allForBarber)
    };
  });
}

function renderApptDetailRowHtml(a, showPrices, showBarberName, modalTarget = "") {
  const isDone = a.status === "COMPLETED";
  const isManual = a.bookingSource === "MANUAL";
  const subParts = [];
  if (showBarberName) subParts.push(esc(a.staffName));
  subParts.push(esc(a.serviceName));
  if (showPrices) {
    subParts.push(a.loyaltyRewardUsed ? "Ücretsiz Ödül" : `${Number(a.priceTl || 0)} ₺`);
  } else if (a.loyaltyRewardUsed) {
    subParts.push("Ücretsiz Ödül");
  }
  if (a.customerPhone) subParts.push(esc(a.customerPhone));

  return `
    <div style="display:flex; justify-content:space-between; align-items:center; gap:8px; padding:8px 0; border-bottom:1px solid rgba(255,255,255,0.05);">
      <div style="flex:1; min-width:0;">
        <div style="display:flex; align-items:center; gap:6px; flex-wrap:wrap;">
          <strong style="color:#fff; font-size:13.5px;">${esc(a.timeSlot)} · ${esc(a.customerName)}</strong>
          <span class="badge ${isManual ? "badge-gold" : "badge-open"}" style="font-size:10px; padding:2px 6px;">${isManual ? "Manuel" : "Uyg."}</span>
        </div>
        <div style="font-size:12px; color:var(--text-muted); margin-top:2px;">${subParts.join(" · ")}</div>
      </div>
      <div>
        ${isDone
          ? `<span class="badge badge-open" style="font-size:10.5px;">Tamamlandı</span>`
          : `<button class="btn btn-success btn-sm" onclick="window.raksApp.updateApptStatus('${esc(a.id)}','COMPLETED'${modalTarget ? `,'${esc(modalTarget)}'` : ""})">✓ Bitir</button>`
        }
      </div>
    </div>
  `;
}

function renderPerformanceReport(forcedStaffId) {
  const showPrices = state.settings.showPrices !== false;
  const today = todayIso();
  const currentMonth = today.slice(0, 7);
  const activeOrDone = state.appointments.filter(a => {
    if (a.status !== "CONFIRMED" && a.status !== "COMPLETED") return false;
    return !forcedStaffId || a.staffId === forcedStaffId;
  });
  const todayAppts = activeOrDone.filter(a => a.dateIso === today).sort((x, y) => String(x.timeSlot).localeCompare(String(y.timeSlot)));
  const monthAppts = activeOrDone.filter(a => (a.dateIso || "").startsWith(currentMonth));
  const todayRev = todayAppts.filter(a => !a.loyaltyRewardUsed).reduce((s, a) => s + Number(a.priceTl || 0), 0);
  const monthRev = monthAppts.filter(a => !a.loyaltyRewardUsed).reduce((s, a) => s + Number(a.priceTl || 0), 0);
  const barberSummaries = !forcedStaffId ? buildBarberSummaries("MONTH", today, currentMonth) : [];

  return `
    <div class="raks-card">
      <button class="btn btn-gold" style="width:100%; margin-bottom:12px;" onclick="window.raksApp.openManualBookingModal('${esc(forcedStaffId || "")}','${today}','')">
        + Manuel / Telefon Müşterisi Ekle
      </button>

      <div class="kpi-grid">
        <div class="kpi-box"><div class="kpi-val">${todayAppts.length} kişi</div><div class="kpi-lbl">Bugün Toplam</div></div>
        <div class="kpi-box"><div class="kpi-val" style="color:var(--success);">${monthAppts.length} kişi</div><div class="kpi-lbl">Bu Ay Toplam</div></div>
        ${showPrices ? `<div class="kpi-box"><div class="kpi-val">${todayRev} ₺</div><div class="kpi-lbl">Bugün Ciro</div></div>` : ""}
      </div>

      ${showPrices ? `
        <div class="raks-card highlight" style="padding:11px 14px; margin-bottom:12px;">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <strong style="color:#fff; font-size:13.5px;">💰 ${esc(formatMonthYearTr(currentMonth))} Cirosu</strong>
            <strong style="color:var(--gold-bright); font-size:17px;">${monthRev} ₺</strong>
          </div>
        </div>
      ` : ""}

      <button class="btn btn-gold" style="width:100%; justify-content:space-between; padding:14px 16px; margin-bottom:8px;" onclick="window.raksApp.openFullLedgerModal('calendar','${esc(forcedStaffId || "")}','${today}','')">
        <span style="text-align:left;">
          <strong style="display:block; font-size:14.5px;">📅 Tam Pencere Takvim & Tıraş Defteri</strong>
          <small style="font-weight:500; opacity:0.85;">Gün seç, saat saat müşteri & berber listesini gör</small>
        </span>
        <span style="font-size:18px;">↗</span>
      </button>

      <div style="display:flex; gap:8px; margin-bottom:12px;">
        <button class="btn btn-secondary" style="flex:1;" onclick="window.raksApp.openFullLedgerModal('monthly','${esc(forcedStaffId || "")}','${today}','')">
          📆 Aylık Rapor
        </button>
        ${!forcedStaffId ? `
          <button class="btn btn-secondary" style="flex:1;" onclick="window.raksApp.openFullLedgerModal('barbers','','${today}','')">
            ✂️ Berberler (Yönetici)
          </button>
        ` : ""}
      </div>

      ${!forcedStaffId && barberSummaries.length ? `
        <div style="border-top:1px solid rgba(255,255,255,0.07); padding-top:10px;">
          <div style="font-size:12px; font-weight:700; color:var(--text-muted); margin-bottom:8px;">
            Bugün Kadro Özeti (Takvimde açmak için dokunun)
          </div>
          ${barberSummaries.map(b => `
            <div onclick="window.raksApp.openFullLedgerModal('calendar','','${today}','${esc(b.staffId)}')" style="display:flex; justify-content:space-between; align-items:center; padding:9px 11px; margin-bottom:6px; border-radius:10px; background:var(--card-alt); border:1px solid var(--border); cursor:pointer;">
              <strong style="color:#fff; font-size:13px;">${b.isAdmin ? "👑 " : ""}${esc(b.staffName)}</strong>
              <span style="color:var(--gold-bright); font-size:12px; font-weight:700;">
                Bugün: ${b.todayCount}${showPrices ? ` (${b.todayRevenue} ₺)` : ""} · Ay: ${b.monthCount} ›
              </span>
            </div>
          `).join("")}
        </div>
      ` : forcedStaffId && todayAppts.length ? `
        <div style="border-top:1px solid rgba(255,255,255,0.07); padding-top:10px;">
          <div style="font-size:12px; font-weight:700; color:var(--gold-bright); margin-bottom:6px;">Bugünün Tıraşları (${todayAppts.length} kişi)</div>
          ${todayAppts.slice(0, 4).map(a => renderApptDetailRowHtml(a, showPrices, false)).join("")}
        </div>
      ` : ""}
    </div>
  `;
}

function openFullLedgerModal(tab = "calendar", forcedStaffId = "", dateIso = "", staffFilter = "") {
  const today = todayIso();
  state.ledgerForcedStaffId = forcedStaffId || "";
  state.ledgerTab = (state.ledgerForcedStaffId && tab === "barbers") ? "calendar" : (tab || "calendar");
  const targetDate = dateIso || state.ledgerSelectedDate || today;
  state.ledgerSelectedDate = targetDate;
  state.ledgerMonth = targetDate.slice(0, 7);
  state.ledgerStaffFilter = state.ledgerForcedStaffId || staffFilter || "";
  state.ledgerOpen = true;
  document.getElementById("ledger-modal").style.display = "flex";
  renderFullLedgerModal();
}

function closeFullLedgerModal() {
  state.ledgerOpen = false;
  document.getElementById("ledger-modal").style.display = "none";
}

function renderLedgerSlotApptCard(a, showPrices, showBarberName) {
  const isDone = a.status === "COMPLETED";
  const isManual = a.bookingSource === "MANUAL";
  const parts = [];
  if (showBarberName) parts.push(esc(a.staffName || "Berber"));
  parts.push(esc(a.serviceName || "Hizmet"));
  if (showPrices) {
    parts.push(a.loyaltyRewardUsed ? "Ücretsiz Ödül" : `${Number(a.priceTl || 0)} ₺`);
  } else if (a.loyaltyRewardUsed) {
    parts.push("Ücretsiz Ödül");
  }
  return `
    <div class="slot-ledger-row ${isDone ? "done" : "confirmed"}">
      <div class="slot-time-pill">${esc(a.timeSlot)}</div>
      <div style="flex:1; min-width:0;">
        <div style="display:flex; align-items:center; gap:6px; flex-wrap:wrap;">
          <strong style="color:#fff; font-size:13.5px;">${esc(a.customerName)}</strong>
          <span class="badge ${isManual ? "badge-gold" : "badge-open"}" style="font-size:10px; padding:2px 6px;">${isManual ? "Manuel" : "Uyg."}</span>
        </div>
        <div style="font-size:12px; color:var(--text-muted); margin-top:2px;">${parts.join(" · ")}</div>
        ${a.customerPhone ? `<div style="font-size:11px; color:var(--text-muted); opacity:0.85;">Tel: ${esc(a.customerPhone)}</div>` : ""}
      </div>
      <div>
        ${isDone
          ? `<span class="badge badge-open" style="font-size:10.5px;">Tamamlandı</span>`
          : `<button class="btn btn-success btn-sm" onclick="window.raksApp.updateApptStatus('${esc(a.id)}','COMPLETED','ledger')">✓ Bitir</button>`
        }
      </div>
    </div>
  `;
}

function renderFullLedgerModal() {
  const el = document.getElementById("ledger-modal-body");
  if (!el || !state.ledgerOpen) return;

  const showPrices = state.settings.showPrices !== false;
  const forcedId = state.ledgerForcedStaffId || "";
  const today = todayIso();
  const visibleMonth = state.ledgerMonth || today.slice(0, 7);
  const selectedDate = state.ledgerSelectedDate || today;
  const activeStaffFilter = forcedId || state.ledgerStaffFilter || "";

  const allActiveOrDone = state.appointments.filter(a => a.status === "CONFIRMED" || a.status === "COMPLETED");
  const barberSummaries = buildBarberSummaries("MONTH", selectedDate, visibleMonth);

  const tabs = forcedId
    ? [["calendar", "📅 Takvim & Saatler"], ["monthly", "📆 Aylık Rapor"]]
    : [["calendar", "📅 Takvim & Saatler"], ["monthly", "📆 Aylık Rapor"], ["barbers", "✂️ Berberler"]];

  let bodyHtml = "";

  if (state.ledgerTab === "calendar") {
    const scoped = activeStaffFilter ? allActiveOrDone.filter(a => a.staffId === activeStaffFilter) : allActiveOrDone;
    const monthCounts = {};
    scoped.filter(a => (a.dateIso || "").startsWith(visibleMonth)).forEach(a => {
      monthCounts[a.dateIso] = (monthCounts[a.dateIso] || 0) + 1;
    });
    const gridCells = buildMonthGridCells(visibleMonth);
    const todayTotal = scoped.filter(a => a.dateIso === today).length;
    const todayRev = scoped.filter(a => a.dateIso === today && !a.loyaltyRewardUsed).reduce((s, a) => s + Number(a.priceTl || 0), 0);
    const dayAppts = scoped.filter(a => a.dateIso === selectedDate).sort((x, y) => String(x.timeSlot).localeCompare(String(y.timeSlot)));
    const dayDone = dayAppts.filter(a => a.status === "COMPLETED").length;
    const dayRev = dayAppts.filter(a => !a.loyaltyRewardUsed).reduce((s, a) => s + Number(a.priceTl || 0), 0);
    const yesterday = shiftIsoDay(today, -1);
    const tomorrow = shiftIsoDay(today, 1);

    const baseSlots = getShopVisibleSlots();
    const timelineSlots = Array.from(new Set([...baseSlots, ...dayAppts.map(a => a.timeSlot)])).sort();
    const visibleTimeline = state.ledgerShowAllHours
      ? timelineSlots
      : timelineSlots.filter(slot => dayAppts.some(a => a.timeSlot === slot));

    bodyHtml = `
      ${!forcedId && barberSummaries.length ? `
        <div class="chip-row" style="margin-bottom:10px;">
          <button class="chip ${!activeStaffFilter ? "active" : ""}" onclick="window.raksApp.setLedgerStaffFilter('')">Tüm Kadro</button>
          ${barberSummaries.map(b => `<button class="chip ${activeStaffFilter === b.staffId ? "active" : ""}" onclick="window.raksApp.setLedgerStaffFilter('${activeStaffFilter === b.staffId ? "" : esc(b.staffId)}')">${b.isAdmin ? "👑 " : ""}${esc(b.staffName)}</button>`).join("")}
        </div>
      ` : ""}

      <div class="raks-card" style="padding:14px;">
        <div style="display:flex; align-items:center; justify-content:space-between; margin-bottom:8px;">
          <button class="btn btn-secondary btn-sm" onclick="window.raksApp.shiftLedgerMonth(-1)">◀</button>
          <div style="text-align:center;">
            <strong style="color:#fff; font-size:16px;">${esc(formatMonthYearTr(visibleMonth))}</strong>
            ${visibleMonth !== today.slice(0, 7) ? `<div><button class="btn btn-sm" style="background:none; color:var(--gold-bright); padding:2px 6px;" onclick="window.raksApp.selectLedgerDate('${today}', true)">Bu Aya Dön</button></div>` : ""}
          </div>
          <button class="btn btn-secondary btn-sm" onclick="window.raksApp.shiftLedgerMonth(1)">▶</button>
        </div>

        <div style="display:flex; gap:6px; margin-bottom:10px;">
          <button class="chip ${selectedDate === yesterday ? "active" : ""}" style="flex:1;" onclick="window.raksApp.selectLedgerDate('${yesterday}', true)">Dün</button>
          <button class="chip ${selectedDate === today ? "active" : ""}" style="flex:1;" onclick="window.raksApp.selectLedgerDate('${today}', true)">Bugün (${todayTotal})</button>
          <button class="chip ${selectedDate === tomorrow ? "active" : ""}" style="flex:1;" onclick="window.raksApp.selectLedgerDate('${tomorrow}', true)">Yarın</button>
        </div>

        <div class="cal-weekdays">
          ${["Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"].map(w => `<div class="cal-wd">${w}</div>`).join("")}
        </div>
        <div class="cal-grid">
          ${gridCells.map(cellIso => {
            if (!cellIso) return `<div style="height:50px;"></div>`;
            const dayNum = Number(cellIso.slice(-2));
            const cnt = monthCounts[cellIso] || 0;
            const cls = [
              "cal-cell",
              cnt > 0 ? "has-data" : "",
              cellIso === today ? "today" : "",
              cellIso === selectedDate ? "active" : ""
            ].filter(Boolean).join(" ");
            return `
              <button type="button" class="${cls}" onclick="window.raksApp.selectLedgerDate('${cellIso}', false)">
                <span class="cal-day-num">${dayNum}</span>
                ${cnt > 0 ? `<span class="cal-badge">${cnt}</span>` : ""}
              </button>
            `;
          }).join("")}
        </div>
      </div>

      <div class="raks-card" style="padding:14px;">
        <div style="display:flex; justify-content:space-between; align-items:center; gap:8px; margin-bottom:10px;">
          <div>
            <strong style="color:#fff; font-size:15px;">${esc(formatDayHeaderTr(selectedDate))}</strong>
            <div style="font-size:12px; color:var(--gold-bright); margin-top:2px;">
              ${showPrices
                ? `Seçili Gün: ${dayAppts.length} Tıraş · ${dayRev} ₺  |  Bugün: ${todayTotal} kişi · ${todayRev} ₺`
                : `Seçili Gün: ${dayAppts.length} Tıraş (${dayDone} bitti)  |  Bugün: ${todayTotal} kişi`}
            </div>
          </div>
          <button class="btn btn-outline-gold btn-sm" onclick="window.raksApp.openManualBookingModal('${esc(activeStaffFilter)}','${selectedDate}','')">+ Ekle</button>
        </div>

        <div class="chip-row" style="margin-bottom:10px;">
          <button class="chip ${!state.ledgerShowAllHours ? "active" : ""}" style="flex:1;" onclick="window.raksApp.toggleLedgerAllHours(false)">Dolu Saatler (${dayAppts.length})</button>
          <button class="chip ${state.ledgerShowAllHours ? "active" : ""}" style="flex:1;" onclick="window.raksApp.toggleLedgerAllHours(true)">Tüm Saatler (${timelineSlots.length})</button>
        </div>

        ${visibleTimeline.length === 0 ? `
          <div style="text-align:center; padding:18px 8px; color:var(--text-muted); font-size:13px;">
            Bu gün için kayıtlı tıraş bulunmuyor. Boş saate müşteri eklemek için <strong>"Tüm Saatler"</strong> sekmesine geçebilirsiniz.
          </div>
        ` : visibleTimeline.map(slot => {
          const slotAppts = dayAppts.filter(a => a.timeSlot === slot);
          if (!slotAppts.length) {
            return `
              <div class="slot-ledger-empty" onclick="window.raksApp.openManualBookingModal('${esc(activeStaffFilter)}','${selectedDate}','${slot}')">
                <div style="display:flex; align-items:center; gap:10px;">
                  <strong style="color:var(--text-muted); font-size:13px;">${slot}</strong>
                  <span style="color:var(--text-muted); font-size:12.5px; opacity:0.75;">Boş Saat</span>
                </div>
                <span style="color:var(--gold-bright); font-size:12px; font-weight:700;">+ Müşteri Ekle</span>
              </div>
            `;
          }
          return slotAppts.map(a => renderLedgerSlotApptCard(a, showPrices, !forcedId)).join("");
        }).join("")}
      </div>
    `;
  } else if (state.ledgerTab === "monthly") {
    const scopedAll = activeStaffFilter ? state.appointments.filter(a => a.staffId === activeStaffFilter) : state.appointments;
    const monthAll = scopedAll.filter(a => (a.dateIso || "").startsWith(visibleMonth));
    const monthActive = monthAll.filter(a => a.status === "CONFIRMED" || a.status === "COMPLETED");
    const todayTotal = allActiveOrDone.filter(a => a.dateIso === today && (!activeStaffFilter || a.staffId === activeStaffFilter)).length;
    const monthDone = monthActive.filter(a => a.status === "COMPLETED").length;
    const monthCancel = monthAll.filter(a => a.status === "CANCELLED" || a.status === "NO_SHOW").length;
    const monthMan = monthActive.filter(a => a.bookingSource === "MANUAL").length;
    const monthApp = monthActive.length - monthMan;
    const monthRev = monthActive.filter(a => !a.loyaltyRewardUsed).reduce((s, a) => s + Number(a.priceTl || 0), 0);
    const monthDoneRev = monthActive.filter(a => !a.loyaltyRewardUsed && a.status === "COMPLETED").reduce((s, a) => s + Number(a.priceTl || 0), 0);
    const monthPendRev = Math.max(0, monthRev - monthDoneRev);

    const dayMap = new Map();
    monthActive.forEach(a => {
      if (!dayMap.has(a.dateIso)) dayMap.set(a.dateIso, []);
      dayMap.get(a.dateIso).push(a);
    });
    const dayGroups = Array.from(dayMap.entries()).sort((x, y) => y[0].localeCompare(x[0]));

    bodyHtml = `
      ${!forcedId && barberSummaries.length ? `
        <div class="chip-row" style="margin-bottom:10px;">
          <button class="chip ${!activeStaffFilter ? "active" : ""}" onclick="window.raksApp.setLedgerStaffFilter('')">Tüm Kadro</button>
          ${barberSummaries.map(b => `<button class="chip ${activeStaffFilter === b.staffId ? "active" : ""}" onclick="window.raksApp.setLedgerStaffFilter('${activeStaffFilter === b.staffId ? "" : esc(b.staffId)}')">${b.isAdmin ? "👑 " : ""}${esc(b.staffName)}</button>`).join("")}
        </div>
      ` : ""}

      <div class="raks-card" style="padding:14px;">
        <div style="display:flex; align-items:center; justify-content:space-between; margin-bottom:12px;">
          <button class="btn btn-secondary btn-sm" onclick="window.raksApp.shiftLedgerMonth(-1)">◀</button>
          <strong style="color:#fff; font-size:16px;">${esc(formatMonthYearTr(visibleMonth))} Özeti</strong>
          <button class="btn btn-secondary btn-sm" onclick="window.raksApp.shiftLedgerMonth(1)">▶</button>
        </div>

        <div class="kpi-grid">
          <div class="kpi-box"><div class="kpi-val">${todayTotal}</div><div class="kpi-lbl">Bugün Toplam</div></div>
          <div class="kpi-box"><div class="kpi-val">${monthActive.length}</div><div class="kpi-lbl">Bu Ay Toplam</div></div>
          <div class="kpi-box"><div class="kpi-val" style="color:var(--success);">${monthDone}</div><div class="kpi-lbl">Tamamlanan</div></div>
          <div class="kpi-box"><div class="kpi-val">${monthApp} / ${monthMan}</div><div class="kpi-lbl">Uyg. / Manuel</div></div>
          <div class="kpi-box"><div class="kpi-val" style="color:var(--danger);">${monthCancel}</div><div class="kpi-lbl">İptal / Gelmedi</div></div>
        </div>

        ${showPrices ? `
          <div class="raks-card highlight" style="padding:12px; margin-bottom:0;">
            <div style="display:flex; justify-content:space-between; align-items:center;">
              <strong style="color:#fff; font-size:14px;">💰 Aylık Toplam Ciro</strong>
              <strong style="color:var(--gold-bright); font-size:18px;">${monthRev} ₺</strong>
            </div>
            <div style="font-size:12px; color:var(--text-muted); margin-top:4px;">
              Tamamlanan: <strong style="color:var(--success);">${monthDoneRev} ₺</strong> · Onaylı Bekleyen: <strong style="color:var(--gold-bright);">${monthPendRev} ₺</strong>
            </div>
          </div>
        ` : ""}
      </div>

      <div class="raks-card" style="padding:14px;">
        <h4 style="color:var(--gold-bright); font-size:15px; margin-bottom:10px;">Günlük Döküm (${dayGroups.length} aktif gün)</h4>
        ${dayGroups.length === 0 ? `<p style="color:var(--text-muted); font-size:13px;">Bu ay için kayıtlı tıraş yok.</p>` : dayGroups.map(([dIso, list]) => {
          const isOpen = state.ledgerExpandedMonthlyDay === dIso || (state.ledgerExpandedMonthlyDay === "" && dIso === today);
          const dRev = list.filter(a => !a.loyaltyRewardUsed).reduce((s, a) => s + Number(a.priceTl || 0), 0);
          const counts = {};
          list.forEach(a => { counts[a.staffName || "Berber"] = (counts[a.staffName || "Berber"] || 0) + 1; });
          const barberLine = Object.entries(counts).map(([k, v]) => `${k}: ${v}`).join(" · ");

          return `
            <div class="accordion-box">
              <div class="accordion-summary" onclick="window.raksApp.toggleLedgerMonthlyDay('${esc(dIso)}')">
                <div style="flex:1; min-width:0;">
                  <strong style="color:#fff; font-size:13.5px;">${dIso === today ? "Bugün" : esc(dIso)} · ${list.length} Kişi ${showPrices ? `· ${dRev} ₺` : ""}</strong>
                  <div style="font-size:11.5px; color:var(--gold-bright); margin-top:2px;">${esc(barberLine)}</div>
                </div>
                <div style="display:flex; align-items:center; gap:6px;">
                  <button class="btn btn-outline-gold btn-sm" onclick="event.stopPropagation(); window.raksApp.openDayFromMonthly('${esc(dIso)}')">Takvim ›</button>
                  <span style="color:var(--gold-bright);">${isOpen ? "▲" : "▼"}</span>
                </div>
              </div>
              ${isOpen ? `
                <div class="accordion-body" style="padding-top:8px;">
                  ${list.slice().sort((x, y) => String(x.timeSlot).localeCompare(String(y.timeSlot))).map(a => renderLedgerSlotApptCard(a, showPrices, !forcedId)).join("")}
                </div>
              ` : ""}
            </div>
          `;
        }).join("")}
      </div>
    `;
  } else {
    const maxMonth = Math.max(1, ...barberSummaries.map(b => b.monthCount));
    bodyHtml = `
      <div style="font-size:13px; font-weight:700; color:var(--gold-bright); margin-bottom:10px;">
        Kadro Performansı (Yönetici Dahil · ${esc(formatMonthYearTr(visibleMonth))})
      </div>
      ${barberSummaries.map(b => {
        const isOpen = state.ledgerExpandedBarberId === b.staffId || (!state.ledgerExpandedBarberId && barberSummaries[0]?.staffId === b.staffId);
        const pct = Math.round((b.monthCount / maxMonth) * 100);
        const dayMap = new Map();
        b.periodAppts.forEach(a => {
          if (!dayMap.has(a.dateIso)) dayMap.set(a.dateIso, []);
          dayMap.get(a.dateIso).push(a);
        });
        const days = Array.from(dayMap.entries()).sort((x, y) => y[0].localeCompare(x[0]));

        return `
          <div class="raks-card" style="padding:14px;">
            <div style="display:flex; justify-content:space-between; align-items:center; cursor:pointer;" onclick="window.raksApp.toggleLedgerBarber('${esc(b.staffId)}')">
              <div>
                <div style="display:flex; align-items:center; gap:6px; flex-wrap:wrap;">
                  <strong style="color:#fff; font-size:15px;">${esc(b.staffName)}</strong>
                  ${b.isAdmin ? `<span class="badge badge-gold" style="font-size:10px;">👑 Yönetici</span>` : ""}
                </div>
                <div style="font-size:12px; color:var(--gold-bright); margin-top:2px;">
                  Seçili Ay: ${b.periodCount} kişi (${b.periodDone} bitti)${showPrices ? ` · ${b.periodRevenue} ₺` : ""}
                </div>
              </div>
              <span style="color:var(--gold-bright);">${isOpen ? "▲" : "▼"}</span>
            </div>

            <div style="display:flex; gap:6px; flex-wrap:wrap; margin:8px 0;">
              <span class="badge badge-open" style="font-size:10.5px;">Bugün: ${b.todayCount}${showPrices ? ` (${b.todayRevenue} ₺)` : ""}</span>
              <span class="badge badge-gold" style="font-size:10.5px;">Tüm Zamanlar: ${b.allAppts.length}${showPrices ? ` (${b.allRevenue} ₺)` : ""}</span>
            </div>

            <div class="progress-track" style="margin-bottom:8px;">
              <div class="progress-fill" style="width:${pct}%;"></div>
            </div>

            <button class="btn btn-outline-gold btn-sm" style="width:100%;" onclick="window.raksApp.filterBarberInCalendar('${esc(b.staffId)}')">
              📅 Takvim & Saatlik Defterde Gör
            </button>

            ${isOpen ? `
              <div style="margin-top:10px; border-top:1px solid var(--border); padding-top:8px;">
                ${days.length === 0 ? `<p style="font-size:12.5px; color:var(--text-muted);">Bu ay için kayıtlı tıraş yok.</p>` : days.map(([dIso, list]) => {
                  const dRev = list.filter(a => !a.loyaltyRewardUsed).reduce((s, a) => s + Number(a.priceTl || 0), 0);
                  return `
                    <div style="margin-bottom:8px;">
                      <div style="font-size:12px; font-weight:700; color:var(--gold-bright); margin-bottom:4px;">
                        ${dIso === today ? "Bugün" : esc(dIso)} · ${list.length} kişi${showPrices ? ` · ${dRev} ₺` : ""}
                      </div>
                      ${list.slice().sort((x, y) => String(x.timeSlot).localeCompare(String(y.timeSlot))).map(a => renderLedgerSlotApptCard(a, showPrices, false)).join("")}
                    </div>
                  `;
                }).join("")}
              </div>
            ` : ""}
          </div>
        `;
      }).join("")}
    `;
  }

  el.innerHTML = `
    <div class="ledger-header">
      <div style="display:flex; justify-content:space-between; align-items:center; gap:8px; margin-bottom:10px;">
        <div style="flex:1; min-width:0;">
          <h3 style="color:#fff; font-size:16.5px; font-family:'Playfair Display',serif; margin:0;">
            ${forcedId ? "Performansım & Tıraş Defterim" : showPrices ? "Dükkan Performans, Tıraş Defteri & Ciro" : "Dükkan Performans & Tıraş Defteri"}
          </h3>
          <div style="font-size:11.5px; color:var(--gold-bright);">
            ${showPrices ? "Saat saat müşteri takibi, fiyatlar ve aylık raporlar" : "Saat saat müşteri & berber tıraş takibi (Fiyatlar gizli)"}
          </div>
        </div>
        <div style="display:flex; align-items:center; gap:6px;">
          <button class="btn btn-gold btn-sm" onclick="window.raksApp.openManualBookingModal('${esc(activeStaffFilter)}','${selectedDate}','')">+ Ekle</button>
          <button class="close-btn" onclick="window.raksApp.closeFullLedgerModal()">&times;</button>
        </div>
      </div>
      <div style="display:flex; gap:6px;">
        ${tabs.map(([id, label]) => `
          <button class="chip ${state.ledgerTab === id ? "active" : ""}" style="flex:1; text-align:center;" onclick="window.raksApp.setLedgerTab('${id}')">${label}</button>
        `).join("")}
      </div>
    </div>
    <div class="ledger-body">${bodyHtml}</div>
  `;
}

function renderAdminServices() {
  const showPrices = state.settings.showPrices !== false;
  return `
    <div class="raks-card">
      <div class="switch-row">
        <div>
          <strong style="color:#fff;">Ana Sayfada Fiyatları Göster</strong>
          <p style="font-size:12px; color:var(--text-muted);">Kapalıysa hem mobil uygulamada hem web app ana sayfasında TL fiyatları gizlenir.</p>
        </div>
        <input type="checkbox" ${showPrices ? "checked" : ""} onchange="window.raksApp.toggleShowPrices(this.checked)" style="width:24px; height:24px; accent-color:var(--gold);" />
      </div>
    </div>

    <div class="raks-card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:12px;">
        <h3 style="color:var(--gold-bright); font-size:16px;">Hizmet & Fiyat Tarifesi</h3>
        <button class="btn btn-gold btn-sm" onclick="window.raksApp.openServiceModal()">+ Yeni Hizmet</button>
      </div>
      ${state.services.map(svc => `
        <div class="appt-card" style="margin-bottom:8px;">
          <div class="appt-top">
            <div>
              <strong style="color:#fff;">${esc(svc.name)}</strong>
              <div style="font-size:12px; color:var(--text-muted);">${esc(svc.subtitle || "")}</div>
              <div style="font-size:12px; color:var(--gold-bright); margin-top:4px;">⏱ ${Number(svc.durationMinutes || 30)} dk · 💵 ${Number(svc.priceTl || 0)} ₺ · ${svc.active !== false ? "Aktif" : "Pasif"}</div>
            </div>
            <div style="display:flex; gap:6px;">
              <button class="btn btn-secondary btn-sm" onclick="window.raksApp.openServiceModal('${esc(svc.id)}')">Düzenle</button>
              <button class="btn btn-danger btn-sm" onclick="window.raksApp.deleteServiceById('${esc(svc.id)}')">Sil</button>
            </div>
          </div>
        </div>
      `).join("")}
    </div>
  `;
}

function renderAdminStaff() {
  return `
    <div class="raks-card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:12px;">
        <h3 style="color:var(--gold-bright); font-size:16px;">Personel Kadrosu</h3>
        <button class="btn btn-gold btn-sm" onclick="window.raksApp.openStaffModal()">+ Personel Ekle</button>
      </div>
      ${state.staff.map(stf => `
        <div class="appt-card" style="margin-bottom:10px;">
          <div style="display:flex; align-items:center; gap:12px; margin-bottom:10px;">
            ${stf.photoBase64 ? `<img src="data:image/jpeg;base64,${esc(stf.photoBase64)}" class="staff-avatar" />` : `<div class="staff-avatar">${esc(stf.name.charAt(0))}</div>`}
            <div style="flex:1;">
              <strong style="color:#fff;">${esc(stf.name)} ${stf.isOwnerAdmin ? "👑" : ""}</strong>
              <div style="font-size:12px; color:var(--text-muted);">${esc(stf.role || "")} · ${esc(stf.workingHours || "")}</div>
              <div style="font-size:11.5px; color:var(--gold);">${stf.email ? esc(stf.email) : "Gmail atanmamış"} · ${stf.active !== false ? "Aktif" : "Pasif"}</div>
            </div>
          </div>
          <div style="display:flex; gap:6px; flex-wrap:wrap;">
            <label class="btn btn-outline-gold btn-sm" style="cursor:pointer;">
              📷 Foto
              <input type="file" accept="image/*" style="display:none;" onchange="window.raksApp.uploadStaffPhoto('${esc(stf.id)}', this.files[0])" />
            </label>
            <button class="btn btn-secondary btn-sm" onclick="window.raksApp.openStaffModal('${esc(stf.id)}')">Düzenle</button>
            <button class="btn btn-secondary btn-sm" onclick="window.raksApp.toggleStaffActiveById('${esc(stf.id)}')">${stf.active !== false ? "Pasife Al" : "Aktifleştir"}</button>
            <button class="btn btn-danger btn-sm" onclick="window.raksApp.removeStaffById('${esc(stf.id)}')">Çıkar</button>
          </div>
        </div>
      `).join("")}
    </div>
  `;
}

function renderAdminBlocks() {
  if (!state.blockManageStaffId && state.staff.length) {
    state.blockManageStaffId = state.staff[0].id;
  }
  return `
    <div class="raks-card">
      <label style="font-size:12px; color:var(--text-muted); font-weight:700; display:block; margin-bottom:6px;">Personel Seç</label>
      <div class="chip-row">
        ${state.staff.map(s => `<button class="chip ${state.blockManageStaffId === s.id ? "active" : ""}" onclick="window.raksApp.setBlockManageStaff('${esc(s.id)}')">${esc(s.name)}</button>`).join("")}
      </div>
    </div>
    ${state.blockManageStaffId ? renderBreakBlocksManager(state.blockManageStaffId) : ""}
  `;
}

function renderBreakBlocksManager(staffId) {
  const days = upcomingDays(7);
  const dateIso = state.blockManageDateIso || todayIso();
  const blocksForDay = {};
  state.blocks
    .filter(b => b.staffId === staffId && b.dateIso === dateIso)
    .forEach(b => { blocksForDay[b.timeSlot] = b; });

  return `
    <div class="raks-card">
      <h3 style="color:var(--gold-bright); font-size:16px; margin-bottom:10px;">Mola & İzin Saatleri</h3>
      <div class="chip-row" style="margin-bottom:12px;">
        ${days.map(d => `<button class="chip ${d.iso === dateIso ? "active" : ""}" onclick="window.raksApp.setBlockManageDate('${d.iso}')">${esc(d.short)}</button>`).join("")}
      </div>
      <div style="display:flex; gap:8px; margin-bottom:12px; flex-wrap:wrap;">
        <button class="btn btn-danger btn-sm" onclick="window.raksApp.blockFullDay('${esc(staffId)}','${dateIso}')">Tüm Günü İzinli Kapat</button>
        <button class="btn btn-success btn-sm" onclick="window.raksApp.unblockFullDay('${esc(staffId)}','${dateIso}')">Tüm Günü Aç</button>
      </div>
      <div class="slots-grid">
        ${TIME_SLOTS.map(slot => {
          const blk = blocksForDay[slot];
          return `
            <div class="slot-pill ${blk ? "blocked" : ""}" onclick="window.raksApp.toggleSlotBreak('${esc(staffId)}','${dateIso}','${slot}')">
              ${slot}<small>${blk ? "Kapalı" : "Açık"}</small>
            </div>
          `;
        }).join("")}
      </div>
    </div>
  `;
}

function renderAdminSettings() {
  const s = state.settings;
  const admins = (s.adminEmails && s.adminEmails.length ? s.adminEmails : DEFAULT_ADMINS);
  return `
    <div class="raks-card">
      <h3 style="color:var(--gold-bright); font-size:16px; margin-bottom:10px;">Dükkan & Çalışma Ayarları</h3>
      <div class="switch-row" style="margin-bottom:12px;">
        <div><strong>Salon Online Randevuya Açık</strong></div>
        <input id="set-shop-open" type="checkbox" ${s.shopOpen !== false ? "checked" : ""} style="width:22px; height:22px; accent-color:var(--gold);" />
      </div>
      <div class="switch-row" style="margin-bottom:12px;">
        <div><strong>Fiyatları Ana Ekranda Göster</strong></div>
        <input id="set-show-prices" type="checkbox" ${s.showPrices !== false ? "checked" : ""} style="width:22px; height:22px; accent-color:var(--gold);" />
      </div>
      <div class="form-group"><label>Duyuru Bannerı (Boş bırakılırsa gizlenir)</label><input id="set-announcement" class="form-control" value="${esc(s.announcement || "")}" /></div>
      <div class="form-group"><label>Adres</label><input id="set-address" class="form-control" value="${esc(s.shopAddress || "")}" /></div>
      <div style="display:flex; gap:10px;">
        <div class="form-group" style="flex:1;"><label>Açılış</label><input id="set-open" class="form-control" value="${esc(s.openTime || "09:00")}" /></div>
        <div class="form-group" style="flex:1;"><label>Kapanış</label><input id="set-close" class="form-control" value="${esc(s.closeTime || "23:00")}" /></div>
      </div>
      <div class="form-group"><label>Çalışma Günleri</label><input id="set-days" class="form-control" value="${esc(s.workingDays || "Her Gün")}" /></div>
      <button class="btn btn-gold" style="width:100%;" onclick="window.raksApp.saveAdminShopSettings()">Dükkan Ayarlarını Kaydet</button>
    </div>

    <div class="raks-card">
      <h3 style="color:var(--gold-bright); font-size:16px; margin-bottom:10px;">Sadakat & Ödül Ayarları</h3>
      <div class="switch-row" style="margin-bottom:10px;">
        <div><strong>Sadakat Puanı Aktif</strong></div>
        <input id="set-loyalty-on" type="checkbox" ${s.loyaltyEnabled !== false ? "checked" : ""} style="width:22px; height:22px; accent-color:var(--gold);" />
      </div>
      <div style="display:flex; gap:10px;">
        <div class="form-group" style="flex:1;"><label>Randevu Başına Puan</label><input id="set-loy-per" type="number" class="form-control" value="${Number(s.loyaltyPointsPerVisit || 10)}" /></div>
        <div class="form-group" style="flex:1;"><label>Ödül Hedef Puan</label><input id="set-loy-target" type="number" class="form-control" value="${Number(s.loyaltyTargetPoints || 50)}" /></div>
      </div>
      <div class="form-group"><label>Ödül Başlığı</label><input id="set-loy-title" class="form-control" value="${esc(s.loyaltyRewardTitle || "")}" /></div>
      <button class="btn btn-outline-gold" style="width:100%;" onclick="window.raksApp.saveAdminLoyalty()">Sadakat Ayarlarını Kaydet</button>
    </div>

    <div class="raks-card">
      <h3 style="color:var(--gold-bright); font-size:16px; margin-bottom:10px;">Yönetici Gmail Listesi</h3>
      ${admins.map(em => `
        <div class="contact-row">
          <span>${esc(em)}</span>
          ${admins.length > 1 ? `<button class="btn btn-danger btn-sm" onclick="window.raksApp.removeAdminEmail('${esc(em)}')">Kaldır</button>` : `<span class="badge badge-gold">Ana Yönetici</span>`}
        </div>
      `).join("")}
      <div style="display:flex; gap:8px; margin-top:10px;">
        <input id="new-admin-email" class="form-control" placeholder="yeni@gmail.com" />
        <button class="btn btn-gold" onclick="window.raksApp.addAdminEmail(document.getElementById('new-admin-email').value)">Ekle</button>
      </div>
    </div>
  `;
}

// Reviews Screen
function renderAppReviews() {
  const role = getUserRole();
  return `
    <div class="section-title" style="margin-top:0;">
      <h2>Müşteri Yorumları</h2>
      <a href="https://share.google/rGoFyVa5z8Xfqah2l" target="_blank" rel="noopener" class="btn btn-outline-gold btn-sm">Google'da Puanla ★</a>
    </div>

    <div class="raks-card">
      <h3 style="color:var(--gold-bright); font-size:16px; margin-bottom:10px;">Yorum Bırak</h3>
      <div class="form-group">
        <label>Puanınız</label>
        <select id="rev-rating" class="form-control">
          <option value="5">★★★★★ (5 - Mükemmel)</option>
          <option value="4">★★★★☆ (4 - Çok İyi)</option>
          <option value="3">★★★☆☆ (3 - İyi)</option>
          <option value="2">★★☆☆☆ (2 - Geliştirilmeli)</option>
          <option value="1">★☆☆☆☆ (1 - Kötü)</option>
        </select>
      </div>
      <div class="form-group">
        <label>Yorumunuz</label>
        <textarea id="rev-comment" class="form-control" rows="2" placeholder="Deneyiminizi paylaşın..."></textarea>
      </div>
      <button class="btn btn-gold" style="width:100%;" onclick="window.raksApp.submitNewReview()">Yorumu Gönder</button>
    </div>

    ${state.reviews.map(r => `
      <div class="review-card">
        <div class="review-head">
          <span class="review-author">${esc(r.authorName || "Misafir")}</span>
          <div>
            <span class="review-stars">${"★".repeat(Math.max(1, Math.min(5, Number(r.rating || 5))))}</span>
            ${(role === "ADMIN" || (r.userId && r.userId === state.user?.uid)) ? `<button class="btn btn-danger btn-sm" style="margin-left:8px; padding:3px 8px;" onclick="window.raksApp.deleteReviewById('${esc(r.id)}')">Sil</button>` : ""}
          </div>
        </div>
        <p class="review-comment">${esc(r.comment || "")}</p>
      </div>
    `).join("")}
  `;
}

// Profile Screen
function renderAppProfile(role) {
  const p = state.userProfile || {};
  const roleLabel = role === "ADMIN" ? "👑 Yönetici Hesabı · Tam Yetkili" : role === "STAFF" ? "✂️ Personel Hesabı" : `Müşteri · ${Number(p.visitCount || 0)} Ziyaret`;
  return `
    <div class="section-title" style="margin-top:0;">
      <h2>Profilim</h2>
      <span class="badge badge-gold">${roleLabel}</span>
    </div>

    <div class="raks-card">
      <div style="margin-bottom:12px;">
        <strong style="font-size:17px; color:#fff;">${esc(p.fullName || state.user.displayName || "Kullanıcı")}</strong>
        <div style="font-size:12.5px; color:var(--text-muted);">${esc(state.user.email || "")}</div>
      </div>

      <div class="form-group"><label>Ad Soyad</label><input id="prof-name" class="form-control" value="${esc(p.fullName || state.user.displayName || "")}" /></div>
      <div class="form-group"><label>Telefon</label><input id="prof-phone" class="form-control" value="${esc(p.phone || "")}" placeholder="05xx xxx xx xx" /></div>
      <div class="form-group">
        <label>Tercih Edilen Saç Stili</label>
        <select id="prof-hair" class="form-control">
          ${HAIR_STYLES.map(s => `<option value="${esc(s)}" ${(p.preferredHairStyle || "Fade") === s ? "selected" : ""}>${esc(s)}</option>`).join("")}
        </select>
      </div>
      <div class="form-group">
        <label>Tercih Edilen Sakal Stili</label>
        <select id="prof-beard" class="form-control">
          ${BEARD_STYLES.map(s => `<option value="${esc(s)}" ${(p.preferredBeardStyle || "Ustura tıraşı") === s ? "selected" : ""}>${esc(s)}</option>`).join("")}
        </select>
      </div>
      <button class="btn btn-gold" style="width:100%;" onclick="window.raksApp.saveUserProfile()">Bilgilerimi Kaydet</button>
    </div>

    <div class="raks-card">
      <div style="display:flex; flex-direction:column; gap:8px;">
        <button class="btn btn-secondary" onclick="window.raksApp.goTab('reviews')">★ Müşteri Yorumları & Puanla</button>
        <button class="btn btn-outline-gold" onclick="window.raksApp.triggerApkDownload()">🤖 Güncel Android APK İndir (v${esc(state.liveManifest?.versionName || state.settings.latestVersionName || WEB_APP_VERSION_NAME)})</button>
        <button class="btn btn-secondary" onclick="window.raksApp.openQrModal('webapp')">📱 Uygulama İndirme & QR Paylaş</button>
        <button class="btn btn-secondary" onclick="window.raksApp.openIosInstallModal()">🍏 iPhone Ana Ekrana Ekle Rehberi</button>
        <button class="btn btn-danger" onclick="window.raksApp.handleSignOut()">Çıkış Yap</button>
      </div>
    </div>
  `;
}

// Dynamic Modals (Manual Booking, Service Add/Edit, Staff Add/Edit)
function openDynamicModal(html) {
  document.getElementById("dynamic-modal-body").innerHTML = html;
  document.getElementById("dynamic-modal").style.display = "flex";
}
function closeDynamicModal() {
  document.getElementById("dynamic-modal").style.display = "none";
}

function buildManualSlotOptionsHtml(staffId, dateIso, prefSlot = "") {
  const occupied = new Map();
  state.appointments
    .filter(a => a.staffId === staffId && a.dateIso === dateIso && a.status === "CONFIRMED")
    .forEach(a => occupied.set(a.timeSlot, a.customerName || "Müşteri"));
  const blocked = new Map();
  state.blocks
    .filter(b => b.staffId === staffId && b.dateIso === dateIso)
    .forEach(b => blocked.set(b.timeSlot, b.reason || "Mola"));

  let firstFreeSelected = false;
  return TIME_SLOTS.map(t => {
    const occName = occupied.get(t);
    const blkReason = blocked.get(t);
    if (occName) {
      return `<option value="${t}" ${prefSlot === t ? "selected" : ""}>${t} — Dolu (${esc(occName)})</option>`;
    }
    if (blkReason) {
      return `<option value="${t}" ${prefSlot === t ? "selected" : ""}>${t} — Mola/Kapalı</option>`;
    }
    const sel = prefSlot ? (prefSlot === t ? "selected" : "") : (!firstFreeSelected ? "selected" : "");
    if (!prefSlot && !firstFreeSelected) firstFreeSelected = true;
    return `<option value="${t}" ${sel}>${t} — Müsait</option>`;
  }).join("");
}

function refreshManualBookingSlots() {
  const staffEl = document.getElementById("man-staff");
  const dateEl = document.getElementById("man-date");
  const slotEl = document.getElementById("man-slot");
  if (!staffEl || !dateEl || !slotEl) return;
  slotEl.innerHTML = buildManualSlotOptionsHtml(staffEl.value, dateEl.value);
}

function openManualBookingModal(prefStaffId = "", prefDateIso = "", prefTimeSlot = "") {
  const activeServices = state.services.filter(x => x.active !== false);
  const activeStaff = state.staff.filter(x => x.active !== false);
  const baseDays = upcomingDays(7);
  const staffSel = prefStaffId || getCurrentStaffRecord()?.id || activeStaff[0]?.id || "";
  const defaultDate = prefDateIso || baseDays[0]?.iso || todayIso();
  const days = baseDays.some(d => d.iso === defaultDate)
    ? baseDays
    : [{ iso: defaultDate, short: formatDayHeaderTr(defaultDate) }, ...baseDays];
  const isPastDay = defaultDate < todayIso();

  openDynamicModal(`
    <div class="modal-head"><h3>Manuel / Telefon Müşterisi</h3><button class="close-btn" onclick="window.raksApp.closeDynamicModal()">&times;</button></div>
    <div class="form-group"><label>Müşteri Ad Soyad *</label><input id="man-name" class="form-control" placeholder="Örn: Mehmet Demir" /></div>
    <div class="form-group"><label>Telefon</label><input id="man-phone" class="form-control" placeholder="05xx xxx xx xx" /></div>
    <div class="form-group"><label>Hizmet</label><select id="man-svc" class="form-control">${activeServices.map(s => `<option value="${esc(s.id)}">${esc(s.name)}${state.settings.showPrices !== false ? ` (${s.priceTl} ₺)` : ""}</option>`).join("")}</select></div>
    <div class="form-group"><label>Berber</label><select id="man-staff" class="form-control" onchange="window.raksApp.refreshManualBookingSlots()">${activeStaff.map(s => `<option value="${esc(s.id)}" ${s.id === staffSel ? "selected" : ""}>${esc(s.name)}</option>`).join("")}</select></div>
    <div style="display:flex; gap:8px;">
      <div class="form-group" style="flex:1;"><label>Gün</label><select id="man-date" class="form-control" onchange="window.raksApp.refreshManualBookingSlots()">${days.map(d => `<option value="${d.iso}" ${d.iso === defaultDate ? "selected" : ""}>${esc(d.short)}</option>`).join("")}</select></div>
      <div class="form-group" style="flex:1;"><label>Saat</label><select id="man-slot" class="form-control">${buildManualSlotOptionsHtml(staffSel, defaultDate, prefTimeSlot)}</select></div>
    </div>
    <div class="form-group"><label>Durum</label><select id="man-status" class="form-control"><option value="CONFIRMED" ${!isPastDay ? "selected" : ""}>Onaylı (İleri Randevu)</option><option value="COMPLETED" ${isPastDay ? "selected" : ""}>Tamamlandı (Tıraş Oldu)</option></select></div>
    <button class="btn btn-gold" style="width:100%;" onclick="window.raksApp.submitManualBooking()">Kaydet</button>
  `);
}

async function submitManualBooking() {
  if (!state.user) return;
  const name = document.getElementById("man-name").value.trim();
  if (name.length < 3) { showToast("En az 3 harfli ad soyad yazın.", "⚠"); return; }
  const phone = document.getElementById("man-phone").value.trim();
  const svcId = document.getElementById("man-svc").value;
  const stfId = document.getElementById("man-staff").value;
  const dateIso = document.getElementById("man-date").value;
  const timeSlot = document.getElementById("man-slot").value;
  const targetStatus = document.getElementById("man-status").value;

  const svc = state.services.find(s => s.id === svcId);
  const stf = state.staff.find(s => s.id === stfId);
  if (!svc || !stf) return;

  try {
    const uid = state.user.uid;
    const apptId = generateId("appt");
    const lockId = `${stf.id}_${dateIso}_${timeSlot.replace(":", "")}`;
    const apptRef = doc(db, "appointments", apptId);
    const lockRef = doc(db, "slot_locks", lockId);
    const blockRef = doc(db, "barber_blocks", `blk_${lockId}`);

    await runTransaction(db, async (tx) => {
      const blockSnap = await tx.get(blockRef);
      const lockSnap = await tx.get(lockRef);
      if (targetStatus === "CONFIRMED" && blockSnap.exists()) {
        throw new Error("Bu saat izin/mola olarak kapatılmış.");
      }
      if (targetStatus === "CONFIRMED" && lockSnap.exists() && lockSnap.data()?.status === "CONFIRMED") {
        throw new Error("Bu saat zaten dolu.");
      }
      const payload = {
        shopId: SHOP_ID,
        userId: uid,
        customerName: name.slice(0, 80),
        serviceId: svc.id,
        serviceName: svc.name,
        priceTl: Number(svc.priceTl || 0),
        durationMinutes: Number(svc.durationMinutes || 30),
        hairStyle: "Standart",
        beardStyle: "Standart",
        staffId: stf.id,
        staffName: stf.name,
        dateIso,
        timeSlot,
        startEpochMillis: slotToEpochMillis(dateIso, timeSlot),
        loyaltyPointsAwarded: 0,
        loyaltyPointsSpent: 0,
        loyaltyRewardUsed: false,
        bookingSource: "MANUAL",
        createdByUid: uid,
        status: targetStatus,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      };
      if (phone) payload.customerPhone = phone.slice(0, 30);
      tx.set(apptRef, payload);

      if (targetStatus === "CONFIRMED") {
        if (lockSnap.exists()) {
          tx.update(lockRef, { userId: uid, appointmentId: apptId, customerName: name.slice(0, 80), status: "CONFIRMED", updatedAt: serverTimestamp() });
        } else {
          tx.set(lockRef, { shopId: SHOP_ID, userId: uid, appointmentId: apptId, customerName: name.slice(0, 80), staffId: stf.id, dateIso, timeSlot, status: "CONFIRMED", createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
        }
      }
    });
    closeDynamicModal();
    showToast("Manuel müşteri kaydedildi.");
  } catch (e) {
    showToast(e?.message || "Kayıt başarısız.", "⚠");
  }
}

function openServiceModal(serviceId = "") {
  const existing = serviceId ? state.services.find(s => s.id === serviceId) : null;
  openDynamicModal(`
    <div class="modal-head"><h3>${existing ? "Hizmeti Düzenle" : "Yeni Hizmet Ekle"}</h3><button class="close-btn" onclick="window.raksApp.closeDynamicModal()">&times;</button></div>
    <div class="form-group"><label>Hizmet Adı *</label><input id="svc-name" class="form-control" value="${esc(existing?.name || "")}" /></div>
    <div class="form-group"><label>Açıklama</label><input id="svc-sub" class="form-control" value="${esc(existing?.subtitle || "")}" /></div>
    <div style="display:flex; gap:8px;">
      <div class="form-group" style="flex:1;"><label>Süre (dk)</label><input id="svc-dur" type="number" class="form-control" value="${Number(existing?.durationMinutes || 30)}" /></div>
      <div class="form-group" style="flex:1;"><label>Ücret (₺)</label><input id="svc-price" type="number" class="form-control" value="${Number(existing?.priceTl || 300)}" /></div>
    </div>
    ${existing ? `<div class="switch-row" style="margin-bottom:10px;"><span>Aktif</span><input id="svc-active" type="checkbox" ${existing.active !== false ? "checked" : ""} style="width:20px; height:20px; accent-color:var(--gold);" /></div>` : ""}
    <button class="btn btn-gold" style="width:100%;" onclick="window.raksApp.saveServiceModal('${esc(serviceId)}')">Kaydet</button>
  `);
}

async function saveServiceModal(serviceId) {
  const name = document.getElementById("svc-name").value.trim();
  if (name.length < 2) { showToast("Hizmet adı en az 2 karakter olmalı.", "⚠"); return; }
  const subtitle = document.getElementById("svc-sub").value.trim().slice(0, 120);
  const durationMinutes = Math.max(5, Math.min(240, parseInt(document.getElementById("svc-dur").value || "30", 10)));
  const priceTl = Math.max(0, Math.min(50000, parseInt(document.getElementById("svc-price").value || "0", 10)));

  try {
    if (serviceId) {
      const active = document.getElementById("svc-active").checked;
      await updateDoc(doc(db, "services", serviceId), {
        name: name.slice(0, 60),
        subtitle,
        durationMinutes,
        priceTl,
        active,
        updatedAt: serverTimestamp()
      });
    } else {
      const newId = generateId("srv");
      await setDoc(doc(db, "services", newId), {
        shopId: SHOP_ID,
        name: name.slice(0, 60),
        subtitle,
        durationMinutes,
        priceTl,
        active: true,
        sortOrder: state.services.length + 1,
        createdByUid: state.user.uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    }
    await syncPublicShopMirror();
    closeDynamicModal();
    showToast("Hizmet ve fiyat güncellendi!");
  } catch (e) {
    showToast(e?.message || "Hizmet kaydedilemedi.", "⚠");
  }
}

async function deleteServiceById(serviceId) {
  if (state.services.length <= 1) { showToast("En az 1 hizmet kalmalıdır.", "⚠"); return; }
  try {
    await deleteDoc(doc(db, "services", serviceId));
    await syncPublicShopMirror();
    showToast("Hizmet silindi.");
  } catch (e) {
    showToast(e?.message || "Silinemedi.", "⚠");
  }
}

function openStaffModal(staffId = "") {
  const existing = staffId ? state.staff.find(s => s.id === staffId) : null;
  openDynamicModal(`
    <div class="modal-head"><h3>${existing ? "Personel Düzenle" : "Yeni Personel Ekle"}</h3><button class="close-btn" onclick="window.raksApp.closeDynamicModal()">&times;</button></div>
    <div class="form-group"><label>Ad Soyad *</label><input id="stf-name" class="form-control" value="${esc(existing?.name || "")}" /></div>
    <div class="form-group"><label>Ünvan / Uzmanlık</label><input id="stf-role" class="form-control" value="${esc(existing?.role || "Usta Berber")}" /></div>
    <div class="form-group"><label>Çalışma Saatleri</label><input id="stf-hours" class="form-control" value="${esc(existing?.workingHours || "09:00 - 23:00")}" /></div>
    <div class="form-group"><label>Gmail Adresi (Personel Girişi İçin)</label><input id="stf-email" class="form-control" value="${esc(existing?.email || "")}" placeholder="berber@gmail.com" /></div>
    <div class="switch-row" style="margin-bottom:12px;"><span>Yönetici Yetkisi Ver</span><input id="stf-admin" type="checkbox" ${existing?.isOwnerAdmin ? "checked" : ""} style="width:20px; height:20px; accent-color:var(--gold);" /></div>
    <button class="btn btn-gold" style="width:100%;" onclick="window.raksApp.saveStaffModal('${esc(staffId)}')">Kaydet</button>
  `);
}

async function saveStaffModal(staffId) {
  const name = document.getElementById("stf-name").value.trim().slice(0, 60);
  if (!name) { showToast("Personel adı boş olamaz.", "⚠"); return; }
  const role = document.getElementById("stf-role").value.trim().slice(0, 60) || "Usta Berber";
  const workingHours = document.getElementById("stf-hours").value.trim().slice(0, 40) || "09:00 - 23:00";
  const email = document.getElementById("stf-email").value.trim().toLowerCase().slice(0, 100);
  const isOwnerAdmin = document.getElementById("stf-admin").checked && Boolean(email);

  try {
    if (staffId) {
      const updates = { name, role, workingHours, isOwnerAdmin, updatedAt: serverTimestamp() };
      updates.email = email || deleteField();
      await updateDoc(doc(db, "staff", staffId), updates);
    } else {
      const newId = generateId("stf");
      const payload = {
        shopId: SHOP_ID,
        name,
        role,
        workingHours,
        isOwnerAdmin,
        active: true,
        createdByUid: state.user.uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      };
      if (email) payload.email = email;
      await setDoc(doc(db, "staff", newId), payload);
    }
    if (isOwnerAdmin && email) {
      const admins = Array.from(new Set([...(state.settings.adminEmails || DEFAULT_ADMINS), email]));
      await updateDoc(doc(db, "shop_settings", SHOP_ID), { adminEmails: admins, updatedByUid: state.user.uid, updatedAt: serverTimestamp() });
    }
    await syncPublicShopMirror();
    closeDynamicModal();
    showToast("Personel kaydedildi.");
  } catch (e) {
    showToast(e?.message || "Personel kaydedilemedi.", "⚠");
  }
}

async function uploadStaffPhoto(staffId, file) {
  if (!file) return;
  try {
    const img = await new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => {
        const i = new Image();
        i.onload = () => resolve(i);
        i.onerror = reject;
        i.src = reader.result;
      };
      reader.onerror = reject;
      reader.readAsDataURL(file);
    });

    const maxDim = 256;
    const scale = Math.min(maxDim / img.width, maxDim / img.height, 1);
    const canvas = document.createElement("canvas");
    canvas.width = Math.max(1, Math.round(img.width * scale));
    canvas.height = Math.max(1, Math.round(img.height * scale));
    canvas.getContext("2d").drawImage(img, 0, 0, canvas.width, canvas.height);
    const base64 = canvas.toDataURL("image/jpeg", 0.75).split(",")[1];

    await updateDoc(doc(db, "staff", staffId), { photoBase64: base64, updatedAt: serverTimestamp() });
    await syncPublicShopMirror();
    showToast("Personel fotoğrafı güncellendi!");
  } catch (e) {
    showToast("Fotoğraf yüklenemedi.", "⚠");
  }
}

async function saveStaffHours(staffId, hours) {
  try {
    await updateDoc(doc(db, "staff", staffId), { workingHours: (hours || "09:00 - 23:00").trim().slice(0, 40), updatedAt: serverTimestamp() });
    await syncPublicShopMirror();
    showToast("Çalışma saatleri güncellendi.");
  } catch (e) {
    showToast(e?.message || "Saat güncellenemedi.", "⚠");
  }
}

async function toggleStaffActiveById(staffId) {
  const stf = state.staff.find(s => s.id === staffId);
  if (!stf) return;
  if (stf.active !== false && state.staff.filter(s => s.active !== false).length <= 1) {
    showToast("En az 1 aktif personel kalmalı.", "⚠");
    return;
  }
  await updateDoc(doc(db, "staff", staffId), { active: !(stf.active !== false), updatedAt: serverTimestamp() });
  await syncPublicShopMirror();
  showToast("Personel durumu güncellendi.");
}

async function removeStaffById(staffId) {
  if (state.staff.length <= 1) { showToast("Son personel çıkarılamaz.", "⚠"); return; }
  await deleteDoc(doc(db, "staff", staffId));
  await syncPublicShopMirror();
  showToast("Personel çıkarıldı.");
}

async function toggleSlotBreak(staffId, dateIso, timeSlot) {
  const stf = state.staff.find(s => s.id === staffId);
  if (!stf || !state.user) return;
  const existing = state.blocks.find(b => b.staffId === staffId && b.dateIso === dateIso && b.timeSlot === timeSlot);
  try {
    if (existing) {
      await deleteDoc(doc(db, "barber_blocks", existing.id));
      showToast(`${timeSlot} açıldı.`);
    } else {
      const id = `blk_${staffId}_${dateIso}_${timeSlot.replace(":", "")}`;
      await setDoc(doc(db, "barber_blocks", id), {
        shopId: SHOP_ID,
        staffId,
        staffName: stf.name,
        dateIso,
        timeSlot,
        reason: "Mola / Kapalı",
        isFullDay: false,
        createdByUid: state.user.uid,
        createdAt: serverTimestamp()
      });
      showToast(`${timeSlot} molaya kapatıldı.`);
    }
  } catch (e) {
    showToast(e?.message || "İşlem başarısız.", "⚠");
  }
}

async function blockFullDay(staffId, dateIso) {
  const stf = state.staff.find(s => s.id === staffId);
  if (!stf || !state.user) return;
  try {
    const existingSet = new Set(
      state.blocks
        .filter(b => b.staffId === staffId && b.dateIso === dateIso)
        .map(b => b.timeSlot)
    );
    const missingSlots = TIME_SLOTS.filter(slot => !existingSet.has(slot));
    if (missingSlots.length === 0) {
      showToast(`${dateIso} zaten tam gün kapalı.`);
      return;
    }
    const batch = writeBatch(db);
    missingSlots.forEach(slot => {
      const id = `blk_${staffId}_${dateIso}_${slot.replace(":", "")}`;
      batch.set(doc(db, "barber_blocks", id), {
        shopId: SHOP_ID,
        staffId,
        staffName: stf.name,
        dateIso,
        timeSlot: slot,
        reason: "Tam Gün İzinli",
        isFullDay: true,
        createdByUid: state.user.uid,
        createdAt: serverTimestamp()
      });
    });
    await batch.commit();
    showToast(`${dateIso} tam gün kapatıldı.`);
  } catch (e) {
    showToast(e?.message || "İşlem başarısız.", "⚠");
  }
}

async function unblockFullDay(staffId, dateIso) {
  try {
    const batch = writeBatch(db);
    state.blocks.filter(b => b.staffId === staffId && b.dateIso === dateIso).forEach(b => {
      batch.delete(doc(db, "barber_blocks", b.id));
    });
    await batch.commit();
    showToast(`${dateIso} blokları açıldı.`);
  } catch (e) {
    showToast(e?.message || "İşlem başarısız.", "⚠");
  }
}

// Shop Settings Savers (Admin)
async function saveSettingsPatch(patch, toastMsg) {
  try {
    const ref = doc(db, "shop_settings", SHOP_ID);
    const snap = await getDoc(ref);
    if (snap.exists()) {
      await updateDoc(ref, { ...patch, updatedByUid: state.user.uid, updatedAt: serverTimestamp() });
    } else {
      await setDoc(ref, {
        shopId: SHOP_ID,
        announcement: "",
        shopOpen: true,
        showPrices: true,
        openTime: "09:00",
        closeTime: "23:00",
        workingDays: "Her Gün",
        adminEmails: DEFAULT_ADMINS,
        ...patch,
        updatedByUid: state.user.uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    }
    await syncPublicShopMirror();
    showToast(toastMsg);
  } catch (e) {
    showToast(e?.message || "Ayarlar kaydedilemedi.", "⚠");
  }
}

async function toggleShowPrices(val) {
  await saveSettingsPatch({ showPrices: Boolean(val) }, val ? "Fiyatlar açıldı ve senkronize edildi." : "Fiyatlar gizlendi ve senkronize edildi.");
}

async function saveAdminShopSettings() {
  await saveSettingsPatch({
    shopOpen: document.getElementById("set-shop-open").checked,
    showPrices: document.getElementById("set-show-prices").checked,
    announcement: document.getElementById("set-announcement").value.trim().slice(0, 200),
    shopAddress: document.getElementById("set-address").value.trim().slice(0, 200) || "Merkez Mah. Atatürk Cad. No: 24",
    openTime: document.getElementById("set-open").value.trim().slice(0, 10) || "09:00",
    closeTime: document.getElementById("set-close").value.trim().slice(0, 10) || "23:00",
    workingDays: document.getElementById("set-days").value.trim().slice(0, 50) || "Her Gün"
  }, "Dükkan ayarları kaydedildi!");
}

async function saveAdminLoyalty() {
  await saveSettingsPatch({
    loyaltyEnabled: document.getElementById("set-loyalty-on").checked,
    loyaltyPointsPerVisit: Math.max(1, parseInt(document.getElementById("set-loy-per").value || "10", 10)),
    loyaltyTargetPoints: Math.max(1, parseInt(document.getElementById("set-loy-target").value || "50", 10)),
    loyaltyRewardTitle: document.getElementById("set-loy-title").value.trim().slice(0, 100) || "Ücretsiz Saç veya Cilt Bakımı"
  }, "Sadakat ayarları kaydedildi!");
}

async function addAdminEmail(raw) {
  const email = (raw || "").trim().toLowerCase();
  if (!email.includes("@")) { showToast("Geçerli bir Gmail adresi yazın.", "⚠"); return; }
  const next = Array.from(new Set([...(state.settings.adminEmails || DEFAULT_ADMINS), email]));
  await saveSettingsPatch({ adminEmails: next }, "Yönetici eklendi.");
}

async function removeAdminEmail(email) {
  const cur = state.settings.adminEmails || DEFAULT_ADMINS;
  const next = cur.filter(e => e.toLowerCase() !== email.toLowerCase());
  if (!next.length) { showToast("En az 1 yönetici kalmalıdır.", "⚠"); return; }
  await saveSettingsPatch({ adminEmails: next }, "Yönetici kaldırıldı.");
}

// Reviews & Profile Savers
async function submitNewReview() {
  if (!state.user) return;
  const comment = document.getElementById("rev-comment").value.trim().slice(0, 500);
  if (comment.length < 3) { showToast("Lütfen en az 3 karakterlik yorum yazın.", "⚠"); return; }
  const rating = parseInt(document.getElementById("rev-rating").value || "5", 10);
  const authorName = (state.userProfile?.fullName || state.user.displayName || "Raks Misafiri").slice(0, 80);
  try {
    const id = generateId("rev");
    await setDoc(doc(db, "reviews", id), {
      shopId: SHOP_ID,
      userId: state.user.uid,
      authorName: authorName.length >= 2 ? authorName : "Raks Misafiri",
      rating,
      comment,
      redirectedToGoogle: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    if (getUserRole() === "ADMIN") await syncPublicShopMirror();
    document.getElementById("rev-comment").value = "";
    showToast("Yorumunuz paylaşıldı!");
  } catch (e) {
    showToast(e?.message || "Yorum gönderilemedi.", "⚠");
  }
}

async function deleteReviewById(id) {
  try {
    await deleteDoc(doc(db, "reviews", id));
    if (getUserRole() === "ADMIN") await syncPublicShopMirror();
    showToast("Yorum silindi.");
  } catch (e) {
    showToast(e?.message || "Silinemedi.", "⚠");
  }
}

async function saveUserProfile() {
  if (!state.user) return;
  const fullName = document.getElementById("prof-name").value.trim().slice(0, 80);
  const phone = document.getElementById("prof-phone").value.trim().slice(0, 30);
  const preferredHairStyle = document.getElementById("prof-hair").value;
  const preferredBeardStyle = document.getElementById("prof-beard").value;

  try {
    const ref = doc(db, "users", state.user.uid);
    const snap = await getDoc(ref);
    const payload = { fullName, preferredHairStyle, preferredBeardStyle, updatedAt: serverTimestamp() };
    if (phone) payload.phone = phone;
    if (snap.exists()) {
      await updateDoc(ref, payload);
    } else {
      await setDoc(ref, { userId: state.user.uid, visitCount: 0, loyaltyPoints: 0, createdAt: serverTimestamp(), ...payload });
    }
    showToast("Profiliniz kaydedildi!");
  } catch (e) {
    showToast(e?.message || "Profil kaydedilemedi.", "⚠");
  }
}

// Public Quick WhatsApp Modal & QR / iOS Modals
function populateWhatsAppModal() {
  const showPrices = state.settings.showPrices !== false;
  const activeServices = state.services.filter(x => x.active !== false);
  const activeStaff = state.staff.filter(x => x.active !== false);

  document.getElementById("modal-service-select").innerHTML = activeServices.map(s =>
    `<option value="${esc(s.id)}">${esc(s.name)} (${Number(s.durationMinutes || 30)} dk${showPrices ? ` - ${Number(s.priceTl || 0)} ₺` : ""})</option>`
  ).join("");

  document.getElementById("modal-staff-select").innerHTML = activeStaff.map(s =>
    `<option value="${esc(s.id)}">${esc(s.name)} (${esc(s.role || "Berber")})</option>`
  ).join("");

  document.getElementById("modal-date-select").innerHTML = upcomingDays(7).map(d =>
    `<option value="${d.iso}">${d.iso} (${esc(d.label)})</option>`
  ).join("");

  const grid = document.getElementById("modal-slots-grid");
  grid.innerHTML = TIME_SLOTS.map((slot, i) => `
    <div class="slot-pill ${i === 2 ? "active" : ""}" onclick="window.raksApp.selectQuickSlot('${slot}', this)">${slot}</div>
  `).join("");
  document.getElementById("modal-selected-slot").value = TIME_SLOTS[2];
}

function getQrUrlForMode(mode = state.qrMode) {
  if (mode === "ios") return getIosUrl();
  if (mode === "apk") return getApkUrl();
  return getWebUrl();
}

function renderActiveQr() {
  const url = getQrUrlForMode(state.qrMode);
  const box = document.getElementById("qr-code-box");
  box.innerHTML = "";
  document.getElementById("qr-target-url-text").textContent = url;
  if (typeof window.QRCode !== "undefined") {
    state.qrInstance = new window.QRCode(box, {
      text: url,
      width: 204,
      height: 204,
      colorDark: "#120F0A",
      colorLight: "#FFFFFF",
      correctLevel: window.QRCode.CorrectLevel.H
    });
  }
}

function renderAll() {
  renderHeaderAndChrome();
  if (!state.user) {
    renderPublicStorefront();
  } else {
    renderBottomNav();
    renderAuthenticatedApp();
  }
  if (state.ledgerOpen) {
    renderFullLedgerModal();
  }
}

// Public API for inline HTML event handlers
window.raksApp = {
  handleGoogleSignIn,
  handleSignOut,
  goTab(tab) {
    if (!state.user && tab !== "home") {
      handleGoogleSignIn();
      return;
    }
    state.activeTab = tab;
    renderAll();
    window.scrollTo({ top: 0, behavior: "smooth" });
  },
  startNewBooking() {
    state.bookingStep = 1;
    state.draft.timeSlot = "";
    state.draft.lastBooked = null;
    state.activeTab = "booking";
    renderAll();
    window.scrollTo({ top: 0, behavior: "smooth" });
  },
  pickServiceAndBook(svcId) {
    state.draft.serviceId = svcId;
    state.bookingStep = 2;
    state.activeTab = "booking";
    renderAll();
    window.scrollTo({ top: 0, behavior: "smooth" });
  },
  pickStaffAndBook(staffId) {
    state.draft.staffId = staffId;
    state.bookingStep = 2;
    state.activeTab = "booking";
    renderAll();
    window.scrollTo({ top: 0, behavior: "smooth" });
  },
  setBookingStep(step) {
    state.bookingStep = step;
    renderAuthenticatedApp();
    window.scrollTo({ top: 0, behavior: "smooth" });
  },
  setDraftField(k, v) { state.draft[k] = v; renderAuthenticatedApp(); },
  draftInput(k, v) { state.draft[k] = v; },
  selectBookingStaff(id) { state.draft.staffId = id; state.draft.timeSlot = ""; renderAuthenticatedApp(); },
  selectBookingDate(iso) { state.draft.dateIso = iso; state.draft.timeSlot = ""; renderAuthenticatedApp(); },
  confirmOnlineBooking,
  setApptFilter(f) { state.apptFilter = f; renderAuthenticatedApp(); },
  setApptSearch(q) {
    state.apptSearch = q;
    const wrap = document.getElementById("appointments-list-wrap");
    if (wrap) {
      wrap.innerHTML = renderAppointmentsListHtml(getUserRole());
    } else {
      renderAuthenticatedApp();
    }
  },
  cancelAppointment: cancelAppointmentById,
  updateApptStatus(apptId, newStatus, modalTarget) {
    updateApptStatus(apptId, newStatus).then(() => {
      if (modalTarget === "ledger") {
        renderFullLedgerModal();
      }
    });
  },
  setPanelSubTab(t) { state.panelSubTab = t; renderAuthenticatedApp(); },
  openFullLedgerModal,
  closeFullLedgerModal,
  setLedgerTab(tab) { state.ledgerTab = tab; renderFullLedgerModal(); },
  shiftLedgerMonth(delta) {
    state.ledgerMonth = shiftMonthPrefix(state.ledgerMonth || todayIso().slice(0, 7), delta);
    renderFullLedgerModal();
  },
  selectLedgerDate(dateIso, syncMonth) {
    state.ledgerSelectedDate = dateIso;
    if (syncMonth) state.ledgerMonth = dateIso.slice(0, 7);
    renderFullLedgerModal();
  },
  setLedgerStaffFilter(staffId) { state.ledgerStaffFilter = staffId; renderFullLedgerModal(); },
  toggleLedgerAllHours(val) { state.ledgerShowAllHours = Boolean(val); renderFullLedgerModal(); },
  toggleLedgerMonthlyDay(dateIso) {
    state.ledgerExpandedMonthlyDay = state.ledgerExpandedMonthlyDay === dateIso ? "__none__" : dateIso;
    renderFullLedgerModal();
  },
  toggleLedgerBarber(staffId) {
    state.ledgerExpandedBarberId = state.ledgerExpandedBarberId === staffId ? "__none__" : staffId;
    renderFullLedgerModal();
  },
  openDayFromMonthly(dateIso) {
    state.ledgerSelectedDate = dateIso;
    state.ledgerMonth = dateIso.slice(0, 7);
    state.ledgerTab = "calendar";
    renderFullLedgerModal();
  },
  filterBarberInCalendar(staffId) {
    state.ledgerStaffFilter = staffId;
    state.ledgerTab = "calendar";
    renderFullLedgerModal();
  },
  setBlockManageStaff(s) { state.blockManageStaffId = s; renderAuthenticatedApp(); },
  setBlockManageDate(d) { state.blockManageDateIso = d; renderAuthenticatedApp(); },
  toggleShowPrices,
  saveAdminShopSettings,
  saveAdminLoyalty,
  addAdminEmail,
  removeAdminEmail,
  openManualBookingModal,
  refreshManualBookingSlots,
  submitManualBooking,
  openServiceModal,
  saveServiceModal,
  deleteServiceById,
  openStaffModal,
  saveStaffModal,
  uploadStaffPhoto,
  saveStaffHours,
  toggleStaffActiveById,
  removeStaffById,
  toggleSlotBreak,
  blockFullDay,
  unblockFullDay,
  submitNewReview,
  deleteReviewById,
  saveUserProfile,
  closeDynamicModal,
  openWhatsAppBookingModal() {
    populateWhatsAppModal();
    document.getElementById("booking-modal").style.display = "flex";
  },
  openWhatsAppBookingWithService(id) {
    populateWhatsAppModal();
    document.getElementById("modal-service-select").value = id;
    document.getElementById("booking-modal").style.display = "flex";
  },
  openWhatsAppBookingWithStaff(id) {
    populateWhatsAppModal();
    document.getElementById("modal-staff-select").value = id;
    document.getElementById("booking-modal").style.display = "flex";
  },
  closeWhatsAppBookingModal() { document.getElementById("booking-modal").style.display = "none"; },
  selectQuickSlot(slot, el) {
    document.querySelectorAll("#modal-slots-grid .slot-pill").forEach(p => p.classList.remove("active"));
    el.classList.add("active");
    document.getElementById("modal-selected-slot").value = slot;
  },
  handleWhatsAppBookingSubmit(e) {
    e.preventDefault();
    const svcId = document.getElementById("modal-service-select").value;
    const stfId = document.getElementById("modal-staff-select").value;
    const dateIso = document.getElementById("modal-date-select").value;
    const timeSlot = document.getElementById("modal-selected-slot").value;
    const name = document.getElementById("modal-customer-name").value.trim();
    const phone = document.getElementById("modal-customer-phone").value.trim();
    const note = document.getElementById("modal-customer-note").value.trim();
    const svc = state.services.find(s => s.id === svcId);
    const stf = state.staff.find(s => s.id === stfId);
    const msg = `Merhaba Raks Berber, online web panelinizden randevu talebi oluşturuyorum:\n\n👤 Müşteri: ${name}\n📞 Telefon: ${phone || "Belirtilmedi"}\n✂️ Hizmet: ${svc ? svc.name : "Saç Kesimi"}\n💈 Berber: ${stf ? stf.name : "Herhangi"}\n📅 Tarih: ${dateIso}\n⏰ Saat: ${timeSlot}\n${note ? `📝 Not: ${note}\n` : ""}\nRandevumu onaylayabilir misiniz?`;
    document.getElementById("booking-modal").style.display = "none";
    showToast("WhatsApp randevu mesajınız hazırlanıyor...");
    window.open(`https://wa.me/905457323700?text=${encodeURIComponent(msg)}`, "_blank");
  },
  openIosInstallModal() {
    document.getElementById("ios-direct-link-text").textContent = getIosUrl();
    document.getElementById("ios-modal").style.display = "flex";
  },
  closeIosInstallModal() { document.getElementById("ios-modal").style.display = "none"; },
  openQrModal(mode = "webapp") {
    document.getElementById("qr-modal").style.display = "flex";
    window.raksApp.switchQrTab(mode);
  },
  closeQrModal() { document.getElementById("qr-modal").style.display = "none"; },
  switchQrTab(mode) {
    state.qrMode = mode;
    document.getElementById("tab-qr-webapp")?.classList.toggle("active", mode === "webapp");
    document.getElementById("tab-qr-ios")?.classList.toggle("active", mode === "ios");
    document.getElementById("tab-qr-apk")?.classList.toggle("active", mode === "apk");
    const hints = {
      webapp: "Müşteriniz kamerayı tuttuğunda Raks Berber Web App anında açılır.",
      ios: "iPhone kamerası bu koda tutulduğunda Safari'de 'Ana Ekrana Ekle' kurulum penceresi açılır; tam ekran iOS uygulaması gibi çalışır.",
      apk: "Kamerayı bu koda tutan Android kullanıcıları en güncel APK'yı doğrudan indirir. (Play Protect uyarısı verirse 'Daha fazla ayrıntı ➔ Yine de yükle' seçiniz)."
    };
    const hintEl = document.getElementById("qr-tab-hint");
    if (hintEl) hintEl.textContent = hints[mode] || hints.webapp;
    renderActiveQr();
  },
  copyCurrentQrLink() {
    const url = getQrUrlForMode(state.qrMode);
    navigator.clipboard?.writeText(url).then(() => showToast("Bağlantı kopyalandı!")).catch(() => showToast(url));
  },
  copyLiveLink(type) {
    const url = type === "ios" ? getIosUrl() : getWebUrl();
    navigator.clipboard?.writeText(url).then(() => showToast("Bağlantı kopyalandı!")).catch(() => showToast(url));
  },
  shareCurrentQrToWhatsapp() {
    const url = getQrUrlForMode(state.qrMode);
    const text = state.qrMode === "ios"
      ? `💈 Raks Berber iPhone (iOS) Uygulama Kurulumu:\n${url}\n(Safari ile açıp 'Ana Ekrana Ekle' diyerek uygulama olarak kurabilirsiniz)`
      : state.qrMode === "apk"
      ? `💈 Raks Berber Güncel Android APK:\n${url}\n(Kurulumda 'Daha fazla ayrıntı ➔ Yine de yükle' seçiniz)`
      : `💈 Raks Berber Online Randevu & Web Uygulaması:\n${url}`;
    window.open(`https://wa.me/?text=${encodeURIComponent(text)}`, "_blank");
  },
  shareCurrentQrNative() {
    const url = getQrUrlForMode(state.qrMode);
    if (navigator.share) navigator.share({ title: "Raks Berber", url }).catch(() => {});
    else window.raksApp.copyCurrentQrLink();
  },
  shareViaNative(type) {
    const url = type === "ios" ? getIosUrl() : getWebUrl();
    if (navigator.share) navigator.share({ title: "Raks Berber iPhone Uygulaması", url }).catch(() => {});
    else window.raksApp.copyLiveLink(type);
  },
  startDirectApkDownload(event) {
    const url = getApkUrl();
    if (event?.currentTarget) {
      event.currentTarget.href = url;
      event.currentTarget.setAttribute("download", "raks-berber.apk");
    }
    showToast("APK indiriliyor. Kurulumda: 'Daha fazla ayrıntı ➔ Yine de yükle' seçin.", "⬇️");
    return true;
  },
  triggerApkDownload() {
    const url = getApkUrl();
    const a = document.createElement("a");
    a.href = url;
    a.setAttribute("download", "raks-berber.apk");
    a.style.display = "none";
    document.body.appendChild(a);
    a.click();
    setTimeout(() => a.remove(), 1000);
    showToast("APK indiriliyor. Kurulumda: 'Daha fazla ayrıntı ➔ Yine de yükle' seçin.", "⬇️");
  },
  notifyApkDownload() { showToast("APK indiriliyor. Kurulumda: 'Daha fazla ayrıntı ➔ Yine de yükle' seçin.", "⬇️"); },
  async installPwaDirectly() {
    if (deferredInstallPrompt) {
      try {
        deferredInstallPrompt.prompt();
        const choice = await deferredInstallPrompt.userChoice;
        if (choice?.outcome === "accepted") {
          showToast("Uygulama uyarısız kuruluyor... ✨");
        }
      } catch (_) {}
      deferredInstallPrompt = null;
      return;
    }
    const isIos = /iPad|iPhone|iPod/.test(navigator.userAgent) && !window.MSStream;
    if (isIos) {
      window.raksApp.openIosInstallModal();
      return;
    }
    openDynamicModal(`
      <div class="modal-head">
        <h3>📲 Uyarısız Doğrudan Kurulum</h3>
        <button class="close-btn" onclick="window.raksApp.closeDynamicModal()">&times;</button>
      </div>
      <p style="font-size:13.5px; color:var(--text); line-height:1.5; margin-bottom:12px;">
        Android (Chrome / Samsung) ve iPhone'da hiçbir Play Protect veya engelleme uyarısı olmadan uygulamayı anında ana ekranınıza kurmak için:
      </p>
      <div class="ios-step">
        <div class="ios-step-num">1</div>
        <div>
          <h4>Tarayıcı Menüsünü Açın</h4>
          <p>Chrome veya Samsung İnternet'te sağ üstteki <strong>üç nokta (⋮)</strong> simgesine dokunun.</p>
        </div>
      </div>
      <div class="ios-step">
        <div class="ios-step-num">2</div>
        <div>
          <h4>"Uygulamayı Yükle"ye Dokunun</h4>
          <p>Menüdeki <strong>"Uygulamayı Yükle"</strong> (veya <strong>"Ana Ekrana Ekle"</strong>) seçeneğini seçin.</p>
        </div>
      </div>
      <div class="ios-step">
        <div class="ios-step-num">3</div>
        <div>
          <h4>Uyarısız & Güvenle Kullanın</h4>
          <p>Uygulama APK ile birebir aynı özelliklerle, sıfır uyarı ve resmi lisansla telefonunuza kurulur.</p>
        </div>
      </div>
      <button class="btn btn-gold" style="width:100%; margin-top:8px;" onclick="window.raksApp.closeDynamicModal()">Anladım ✨</button>
    `);
  }
};

let deferredInstallPrompt = null;
window.addEventListener("beforeinstallprompt", (e) => {
  e.preventDefault();
  deferredInstallPrompt = e;
});
window.addEventListener("appinstalled", () => {
  deferredInstallPrompt = null;
  showToast("Raks Berber uygulaması başarıyla kuruldu! ✨");
});

async function checkWebAppManifestUpdate(force = false) {
  const now = Date.now();
  if (!force && now - state.lastManifestCheckMs < 30_000) return;
  state.lastManifestCheckMs = now;
  try {
    const res = await fetch(`./version.json?t=${now}`, { cache: "no-store" });
    if (!res.ok) return;
    const data = await res.json();
    if (!data || typeof data !== "object") return;
    state.liveManifest = data;
    const remoteCode = Number(data.versionCode || 0);
    if (remoteCode > WEB_APP_VERSION_CODE) {
      const markerKey = "raks_reloaded_ver";
      if (sessionStorage.getItem(markerKey) !== String(remoteCode)) {
        sessionStorage.setItem(markerKey, String(remoteCode));
        if ("caches" in window) {
          const keys = await caches.keys();
          await Promise.all(keys.map(k => caches.delete(k)));
        }
        if ("serviceWorker" in navigator) {
          const reg = await navigator.serviceWorker.getRegistration();
          if (reg) await reg.update().catch(() => {});
        }
        showToast(`Yeni sürüm (v${data.versionName || remoteCode}) yükleniyor...`, "✨");
        setTimeout(() => window.location.reload(), 650);
        return;
      }
    }
    renderAll();
  } catch (_) {}
}

// Bootstrap Auth & Public Mirror
startPublicMirrorListener();
checkWebAppManifestUpdate(true);
document.addEventListener("visibilitychange", () => {
  if (document.visibilityState === "visible") {
    checkWebAppManifestUpdate(false);
  }
});
getRedirectResult(auth).catch(() => {});
onAuthStateChanged(auth, (user) => {
  state.user = user || null;
  if (user) {
    state.draft.customerName = user.displayName || state.draft.customerName;
    startPrivateListeners(user);
  } else {
    stopPrivateListeners();
  }
  renderAll();
});

// Handle URL query params (?ios=1, ?qr=1, ?apk=1)
window.addEventListener("DOMContentLoaded", () => {
  const params = new URLSearchParams(window.location.search);
  const isStandalone = Boolean(window.navigator.standalone || window.matchMedia?.("(display-mode: standalone)").matches);
  if ((params.has("ios") || params.has("install")) && !isStandalone) {
    setTimeout(() => window.raksApp.openIosInstallModal(), 350);
  } else if (params.has("qr")) {
    setTimeout(() => window.raksApp.openQrModal("webapp"), 350);
  } else if (params.has("apk")) {
    setTimeout(() => window.raksApp.openQrModal("apk"), 350);
  }
  renderAll();
});
