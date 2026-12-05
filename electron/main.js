// Matematik Arenası — masaüstü kabuğu (Windows / Linux)
// Uygulama, Google Apps Script web uygulamasının adresini açar. Arayüz ve özellikler o adresten
// geldiği için Apps Script'te "Yeni sürüm" dağıtıldığında uygulama kendiliğinden güncellenir.
const { app, BrowserWindow, Menu, session, shell, ipcMain, dialog } = require("electron");
const path = require("path");
const fs = require("fs");

const AYAR = () => path.join(app.getPath("userData"), "ayar.json");
const IZINLI = /^https:\/\/([a-z0-9-]+\.)*(google\.com|googleusercontent\.com|gstatic\.com|googleapis\.com)(\/|$)/i;

function varsayilan() {
  try { return fs.readFileSync(path.join(__dirname, "varsayilan-adres.txt"), "utf8").trim(); } catch (e) { return ""; }
}
function adresOku() {
  try { const a = JSON.parse(fs.readFileSync(AYAR(), "utf8")).url; if (a) return a; } catch (e) {}
  return varsayilan();
}
function adresYaz(u) { fs.mkdirSync(path.dirname(AYAR()), { recursive: true }); fs.writeFileSync(AYAR(), JSON.stringify({ url: u })); }
function gecerli(u) { return /^https:\/\/script\.google\.com\/(a\/[^/]+\/)?macros\/s\/[A-Za-z0-9_-]+\/(exec|dev)/.test(String(u || "")); }

let win = null;

// Tek pencere: ikinci kez açılırsa var olan öne gelir
if (!app.requestSingleInstanceLock()) { app.quit(); }
app.on("second-instance", () => { if (win) { if (win.isMinimized()) win.restore(); win.focus(); } });

// Dokunmatik ekranlarda daha akıcı çizim, gereksiz özellikler kapalı
app.commandLine.appendSwitch("disable-features", "SpellcheckService,Translate,AutofillServerCommunication");
app.commandLine.appendSwitch("touch-events", "enabled");

function anaSayfa() {
  const u = adresOku();
  if (gecerli(u)) win.loadURL(u);
  else win.loadFile(path.join(__dirname, "kurulum.html"));
}

function pencere() {
  win = new BrowserWindow({
    width: 1366, height: 860, show: false, backgroundColor: "#0f172a",
    title: "Matematik Arenası", icon: path.join(__dirname, "build", "icon.png"),
    autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, "preload.js"),
      contextIsolation: true, sandbox: true, nodeIntegration: false,
      devTools: !app.isPackaged,       // paketlenmiş uygulamada "İncele" / geliştirici araçları yok
      spellcheck: false
    }
  });
  Menu.setApplicationMenu(null);
  win.once("ready-to-show", () => { win.maximize(); win.show(); });

  const wc = win.webContents;
  // Sayfanın kendisi yakınlaştırma yapar; yanlışlıkla tüm ekranın büyümesini engelle
  wc.on("did-finish-load", () => { wc.setVisualZoomLevelLimits(1, 1).catch(() => {}); wc.setZoomFactor(1); });
  // Sağ tık / kalem düğmesi menüsü: hiç menü gösterme
  wc.on("context-menu", (e) => e.preventDefault());

  // Kısayollar: F5 yenile, F11 tam ekran, Ctrl+Shift+A adresi değiştir; geliştirici kısayolları kapalı
  wc.on("before-input-event", (e, i) => {
    if (i.type !== "keyDown") return;
    const k = (i.key || "").toLowerCase(), c = i.control || i.meta;
    if (k === "f12" || (c && i.shift && ["i", "j", "c"].includes(k)) || (c && k === "u")) { e.preventDefault(); return; }
    if (c && ["+", "=", "-", "0"].includes(k)) { e.preventDefault(); return; }      // sayfa yakınlaştırma yok
    if (k === "f5" || (c && k === "r")) { e.preventDefault(); wc.reloadIgnoringCache(); return; }
    if (k === "f11") { e.preventDefault(); win.setFullScreen(!win.isFullScreen()); return; }
    if (c && i.shift && k === "a") { e.preventDefault(); win.loadFile(path.join(__dirname, "kurulum.html")); return; }
  });

  // Google dışı bağlantılar varsayılan tarayıcıda açılır
  wc.setWindowOpenHandler(({ url }) => {
    if (IZINLI.test(url)) return { action: "allow", overrideBrowserWindowOptions: { autoHideMenuBar: true, icon: path.join(__dirname, "build", "icon.png") } };
    if (/^https?:/i.test(url)) shell.openExternal(url);
    return { action: "deny" };
  });
  wc.on("will-navigate", (e, url) => {
    if (url.startsWith("file:") || IZINLI.test(url)) return;
    e.preventDefault(); if (/^https?:/i.test(url)) shell.openExternal(url);
  });

  // İnternet yoksa bilgilendirme sayfası
  wc.on("did-fail-load", (e, kod, acik, url, anaCerceve) => {
    if (!anaCerceve || kod === -3) return;      // -3: kullanıcı iptal etti / yönlendirme
    win.loadFile(path.join(__dirname, "baglanti-yok.html"), { query: { k: String(kod) } });
  });

  anaSayfa();
}

app.whenReady().then(async () => {
  // Her açılışta önbellek temizlenir: dağıtılan en yeni sürüm kesin yüklenir
  try { await session.defaultSession.clearCache(); } catch (e) {}
  // Kamera (kâğıt okuma), tam ekran, panoya yazma izinleri; diğerleri reddedilir
  session.defaultSession.setPermissionRequestHandler((wc, izin, cb) => {
    cb(["media", "fullscreen", "clipboard-sanitized-write", "pointerLock"].includes(izin));
  });

  ipcMain.handle("arena:adres", () => adresOku());
  ipcMain.handle("arena:kaydet", (e, u) => {
    u = String(u || "").trim();
    if (!gecerli(u)) return { ok: false, hata: "Adres https://script.google.com/macros/s/.../exec biçiminde olmalı." };
    adresYaz(u); win.loadURL(u); return { ok: true };
  });
  ipcMain.handle("arena:tekrar", () => { anaSayfa(); return true; });
  ipcMain.handle("arena:surum", () => app.getVersion());

  pencere();
});

app.on("window-all-closed", () => app.quit());
process.on("uncaughtException", (e) => { try { dialog.showErrorBox("Matematik Arenası", String(e && e.message || e)); } catch (x) {} });
