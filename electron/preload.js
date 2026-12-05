// Yalnızca uygulamanın kendi yerel sayfaları (kurulum / bağlantı yok) için küçük bir köprü.
const { contextBridge, ipcRenderer } = require("electron");
if (location.protocol === "file:") {
  contextBridge.exposeInMainWorld("arena", {
    adres: () => ipcRenderer.invoke("arena:adres"),
    kaydet: (u) => ipcRenderer.invoke("arena:kaydet", u),
    tekrar: () => ipcRenderer.invoke("arena:tekrar"),
    surum: () => ipcRenderer.invoke("arena:surum")
  });
}
