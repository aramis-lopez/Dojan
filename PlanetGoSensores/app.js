// PlanetGo Sensores · simulador 2D del sensor de flujo de agua y del medidor de energía.
// Escribe en Firestore: devices/{código} → { water: {todayLiters, flowLpm}, power: {todayKwh, watts}, history: {AAAA-MM-DD: {kwh, liters}}, updatedAt }
import { firebaseConfig } from "./firebase-config.js";

const $ = (s) => document.querySelector(s);
const $$ = (s) => [...document.querySelectorAll(s)];

// ---------- Estado ----------
const state = {
  speed: 1,
  sink: false, shower: false, leak: false, flushLeft: 0, // litros pendientes del escusado
  liters: 0, kwh: 0,
  tank: 1, // 0..1
  apps: { foco: false, tele: false, aire: false, refri: true, micro: false, lavadora: false, cargador: false },
  code: localStorage.getItem("pg-code") || "",
};

const APPS = {
  foco: { name: "Foco", icon: "💡", watts: 60, standby: 0 },
  tele: { name: "Tele", icon: "📺", watts: 120, standby: 8 },
  aire: { name: "Aire acondicionado", icon: "❄️", watts: 1100, standby: 3 },
  refri: { name: "Refri", icon: "🧊", watts: 150, standby: 0, fixed: true },
  micro: { name: "Microondas", icon: "🍲", watts: 1000, standby: 4 },
  lavadora: { name: "Lavadora", icon: "🧺", watts: 500, standby: 2 },
  cargador: { name: "Cargador", icon: "🔌", watts: 10, standby: 2 },
};
const PESOS_M3 = 25, KG_KWH = 0.438;

const flow = () => (state.sink ? 6 : 0) + (state.shower ? 10 : 0) + (state.leak ? 0.5 : 0) + (state.flushLeft > 0 ? 12 : 0);
const watts = () => Object.entries(state.apps).reduce((w, [k, on]) => {
  const a = APPS[k];
  if (k === "refri") return w + (Math.floor(Date.now() / 8000) % 2 ? a.watts : 40); // el compresor cicla
  return w + (on ? a.watts : a.standby);
}, 0);

// ---------- Firebase ----------
let db = null, fs = null;
async function initFirebase() {
  if (!firebaseConfig.apiKey || !firebaseConfig.projectId) return false;
  try {
    const appMod = await import("https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js");
    fs = await import("https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js");
    db = fs.getFirestore(appMod.initializeApp(firebaseConfig));
    return true;
  } catch (e) { console.error(e); return false; }
}

function setStatus(kind, text) {
  const el = $("#status");
  el.className = `status ${kind}`;
  $("#statusText").textContent = text;
}

const today = () => new Date().toISOString().slice(0, 10);
let lastSent = 0, sending = false;

async function send(force = false) {
  if (!db || !state.code || sending) return;
  if (!force && Date.now() - lastSent < 3000) return;
  sending = true;
  try {
    await fs.setDoc(fs.doc(db, "devices", state.code), {
      water: { todayLiters: round(state.liters, 1), flowLpm: round(flow(), 1) },
      power: { todayKwh: round(state.kwh, 3), watts: Math.round(watts()) },
      history: { [today()]: { kwh: round(state.kwh, 2), liters: Math.round(state.liters) } },
      updatedAt: Date.now(),
    }, { merge: true });
    lastSent = Date.now();
    setStatus("on", `Conectado a ${state.code} · enviando en vivo`);
  } catch (e) {
    console.error(e);
    setStatus("err", e.code === "permission-denied" ? "Sin permiso: revisa las reglas de Firestore" : "No se pudo enviar. Revisa tu conexión.");
  }
  sending = false;
  blink();
}

/** Crea 6 días previos realistas (con un día atípico) para que la gráfica de la app se vea viva. */
async function seedWeek() {
  const history = {};
  for (let i = 6; i >= 1; i--) {
    const d = new Date(Date.now() - i * 86400000).toISOString().slice(0, 10);
    const weekday = new Date(d).getDay();
    const odd = weekday === 2; // el martes se gastó más luz
    history[d] = { kwh: round((odd ? 11.5 : 6.2) + Math.random() * 1.6, 2), liters: Math.round(260 + Math.random() * 90 + (weekday === 6 ? 80 : 0)) };
  }
  if (!db || !state.code) { toast("Conecta un código para enviar la semana de ejemplo"); return; }
  try {
    await fs.setDoc(fs.doc(db, "devices", state.code), { history, updatedAt: Date.now() }, { merge: true });
    toast("¡Semana de ejemplo enviada! Revisa \"Tu semana\" en la app");
  } catch (e) { setStatus("err", "No se pudo enviar la semana de ejemplo"); }
}

// ---------- UI ----------
const round = (v, d) => Math.round(v * 10 ** d) / 10 ** d;
function blink() {
  ["#ledW", "#ledP"].forEach((id) => { const l = $(id); l.setAttribute("fill", "#7CF5A6"); setTimeout(() => l.setAttribute("fill", "#35C46B"), 180); });
}
function toast(text) {
  setStatus(db && state.code ? "on" : "off", text);
}

function renderWater() {
  const f = flow();
  $("#flowNow").textContent = f.toFixed(1);
  $("#litersToday").textContent = Math.round(state.liters);
  $("#waterCost").textContent = "$" + (state.liters / 1000 * PESOS_M3).toFixed(2);
  $("#lcdW").textContent = f.toFixed(1);
  $("#pipeFlow").classList.toggle("on", f > 0);
  $("#showerDrops").classList.toggle("on", state.shower);
  $("#sinkStream").setAttribute("height", state.sink ? 70 : 0);
  $("#kidArm").setAttribute("transform", state.sink ? "rotate(-40 12 52)" : "rotate(70 12 52)");
  $("#kidBubble").style.opacity = state.sink ? 1 : 0;
  // el tinaco baja y se rellena poco a poco
  const h = 90 * state.tank;
  $("#tankWater").setAttribute("y", 140 - h); $("#tankWater").setAttribute("height", h);
  $("#tankPct").textContent = Math.round(state.tank * 100) + "%";
  $("#btnSink").classList.toggle("on", state.sink);
  $("#btnShower").classList.toggle("on", state.shower);
  $("#btnLeak").classList.toggle("on", state.leak);
  $("#btnFlush").classList.toggle("on", state.flushLeft > 0);
}

function renderPower() {
  const w = watts();
  $("#wattsNow").textContent = Math.round(w);
  $("#kwhToday").textContent = state.kwh.toFixed(2);
  $("#co2Today").textContent = (state.kwh * KG_KWH).toFixed(1);
  $("#lcdP").textContent = Math.round(w);
  $("#wireFlow").classList.toggle("on", w > 0);
  $("#wireFlow").style.animationDuration = Math.max(0.15, 1.2 - w / 2500) + "s";
  for (const [k, on] of Object.entries(state.apps)) {
    $$(`[data-app="${k}"]`).forEach((el) => el.classList.toggle("on", on));
  }
}

function buildAppButtons() {
  const box = $("#appButtons");
  for (const [k, a] of Object.entries(APPS)) {
    if (a.fixed) continue;
    const b = document.createElement("button");
    b.className = "action"; b.dataset.app = k;
    b.innerHTML = `<span class="ic">${a.icon}</span><span>${a.name}</span><small>${a.watts} W${a.standby ? ` · espera ${a.standby} W` : ""}</small>`;
    b.addEventListener("click", () => toggleApp(k));
    box.appendChild(b);
  }
}

function toggleApp(k) {
  if (APPS[k].fixed) return;
  state.apps[k] = !state.apps[k];
  renderPower(); send(true);
}

// ---------- Simulación ----------
let last = performance.now();
function tick(now) {
  const dt = Math.min(1, (now - last) / 1000) * state.speed; last = now;
  const f = flow();
  state.liters += (f / 60) * dt;
  if (state.flushLeft > 0) state.flushLeft = Math.max(0, state.flushLeft - (12 / 60) * dt);
  state.tank = Math.min(1, Math.max(0.08, state.tank - (f / 60) * dt / 1100 + 0.00002 * dt)); // tinaco de 1,100 L
  state.kwh += (watts() * dt) / 3_600_000;
  renderWater(); renderPower();
  send();
  requestAnimationFrame(tick);
}

// ---------- Eventos ----------
function bind() {
  $$(".tab").forEach((t) => t.addEventListener("click", () => {
    $$(".tab").forEach((x) => { x.classList.toggle("active", x === t); x.setAttribute("aria-selected", x === t); });
    $$(".scene").forEach((s) => s.classList.toggle("active", s.id === t.dataset.tab));
  }));
  $$(".chip").forEach((c) => c.addEventListener("click", () => {
    state.speed = Number(c.dataset.speed);
    $$(".chip").forEach((x) => x.classList.toggle("active", x === c));
  }));
  const sink = () => { state.sink = !state.sink; $("#kidSays").textContent = state.sink ? "¡A lavarme las manos!" : "¡Cerré la llave!"; renderWater(); send(true); };
  $("#btnSink").addEventListener("click", sink);
  $("#faucet").addEventListener("click", sink);
  $("#faucet").addEventListener("keydown", (e) => { if (e.key === "Enter" || e.key === " ") sink(); });
  $("#btnShower").addEventListener("click", () => { state.shower = !state.shower; renderWater(); send(true); });
  const flush = () => { state.flushLeft = 6; renderWater(); send(true); };
  $("#btnFlush").addEventListener("click", flush);
  $("#flushBtn").addEventListener("click", flush);
  $("#btnLeak").addEventListener("click", () => { state.leak = !state.leak; renderWater(); send(true); });
  $$(".appliance.clickable").forEach((el) => {
    el.addEventListener("click", () => toggleApp(el.dataset.app));
    el.addEventListener("keydown", (e) => { if (e.key === "Enter" || e.key === " ") toggleApp(el.dataset.app); });
  });
  $("#btnSeed").addEventListener("click", seedWeek);
  $("#btnReset").addEventListener("click", () => { state.liters = 0; state.kwh = 0; state.tank = 1; send(true); });

  const input = $("#code");
  input.value = state.code;
  input.addEventListener("input", () => { input.value = input.value.toUpperCase().replace(/[^A-Z0-9]/g, ""); });
  $("#connect").addEventListener("submit", async (e) => {
    e.preventDefault();
    const code = input.value.trim();
    if (code.length !== 6) { setStatus("err", "El código tiene 6 caracteres (lo ves en la app, en \"Tu semana\")"); return; }
    state.code = code; localStorage.setItem("pg-code", code);
    if (!db) { setStatus("err", "Falta configurar firebase-config.js (el simulador sigue funcionando sin enviar)"); return; }
    setStatus("on", `Conectando a ${code}…`);
    await send(true);
  });
}

(async function main() {
  buildAppButtons();
  bind();
  renderWater(); renderPower();
  const ok = await initFirebase();
  if (ok && state.code) { setStatus("on", `Conectando a ${state.code}…`); send(true); }
  else if (!ok) setStatus("off", "Modo local: configura firebase-config.js para enviar a la app");
  requestAnimationFrame(tick);
})();
