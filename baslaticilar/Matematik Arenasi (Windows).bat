@echo off
rem ============================================================
rem  Matematik Arenasi - kurulumsuz baslatici (Windows)
rem  Asagidaki ADRES satirina web uygulamasinin /exec adresini yazin,
rem  bu dosyayi masaustune koyun ve cift tiklayin.
rem  Edge'i adres cubugu, sekme ve menu olmadan "uygulama penceresi" olarak acar.
rem ============================================================
set "ADRES=https://script.google.com/macros/s/BURAYA_DAGITIM_KIMLIGI/exec"
set "PROFIL=%LOCALAPPDATA%\MatematikArenasi"

set "EDGE=%ProgramFiles(x86)%\Microsoft\Edge\Application\msedge.exe"
if not exist "%EDGE%" set "EDGE=%ProgramFiles%\Microsoft\Edge\Application\msedge.exe"
set "CHROME=%ProgramFiles%\Google\Chrome\Application\chrome.exe"
if not exist "%CHROME%" set "CHROME=%LOCALAPPDATA%\Google\Chrome\Application\chrome.exe"

set "TARAYICI=%EDGE%"
if not exist "%TARAYICI%" set "TARAYICI=%CHROME%"
if not exist "%TARAYICI%" (
  echo Edge ya da Chrome bulunamadi.
  pause
  exit /b 1
)
start "" "%TARAYICI%" --app="%ADRES%" --user-data-dir="%PROFIL%" --start-maximized --no-first-run --disable-features=Translate,msUndersideButton,msEdgeSidebarV2 --disable-pinch --overscroll-history-navigation=0
