# Matematik Arenası: Windows, Linux ve Android uygulamaları

Uygulamalar, Apps Script web uygulamasının adresini **tarayıcı menüsü olmadan, tam ekran** açan küçük kabuklardır.

- Arayüzün tamamı Apps Script'ten gelir. Apps Script'te yeni sürüm dağıttığınızda uygulama bir sonraki açılışta kendiliğinden güncellenir. Uygulamayı yeniden kurmanız gerekmez.
- Uygulamalar her açılışta önbelleği temizler. Böylece her zaman en son sürüm yüklenir.
- Yazarken yanlışlıkla açılan menüler (sağ tık, kalemin yan düğmesi, uzun basma) uygulamada kapalıdır. "İncele", geliştirici araçları ve sayfayı yakınlaştırma da açılmaz.

> ⚠ **Adresin değişmemesi için:** Apps Script'te her seferinde **Dağıt → Dağıtımları yönet → ✏ (düzenle) → Sürüm: Yeni sürüm → Dağıt** yolunu kullanın.
> "Yeni dağıtım" seçerseniz adres değişir ve uygulamalar eski adresi açmaya devam eder.

---

## 1) Uygulamaları derleme (bir kez, ücretsiz, bilgisayara kurulum gerekmez)

1. GitHub'da yeni bir depo açın (gizli olabilir) ve bu klasörün **tüm içeriğini** yükleyin. `.github` klasörü de dahil olmalı.
2. Web uygulamasının adresi `electron/varsayilan-adres.txt` dosyasında. Uygulamalar bu adresi sormadan doğrudan açar. Adres değişirse bu dosyayı güncelleyip yeniden derleyin.
3. **Actions → "Uygulamaları derle" → Run workflow** yolunu izleyin. Derleme yaklaşık 10 dakika sürer.
4. Bitince çalıştırmanın sayfasındaki **Artifacts** bölümünden indirin:
   - `MatematikArenasi-windows`:
     - `Matematik-Arenasi-Kurulum-….exe` kurulum yapar ve masaüstüne kısayol ekler.
     - `…Tasinabilir….exe` kurulum gerektirmez; akıllı tahtada USB'den bile çalışır.
   - `MatematikArenasi-linux`:
     - `.AppImage` dosyasını sağ tık → Özellikler → "Çalıştırılabilir" yapıp çift tıklayın.
     - Pardus/Ubuntu kullanıyorsanız `.deb` dosyasını kurun.
   - `MatematikArenasi-android`:
     - `.apk` dosyasını telefona/tablete atın.
     - Ayarlar → "Bilinmeyen kaynaklardan yükleme"ye izin verin ve dosyayı kurun.

Her derlemenin dosyaları ayrıca deponun **Releases** sayfasında yayımlanır; en güncel indirme bağlantısı: `…/releases/latest`.

### Android imzası (isteğe bağlı)
Kalıcı bir imza anahtarı tanımlanmazsa APK her derlemede farklı bir hata ayıklama imzası alır. Bu durumda uygulama kabuğunu güncellemek için önce eski uygulamayı kaldırmak gerekir. İçerik güncellemeleri bundan etkilenmez, çünkü onlar Apps Script'ten gelir.

Kalıcı imza için anahtarı bir kez oluşturun ve GitHub Secrets'a ekleyin:
```
keytool -genkeypair -v -keystore arena.jks -alias arena -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 arena.jks     # çıktıyı ANDROID_KEYSTORE_B64 sırrına yapıştırın
```
Eklenecek sırlar: `ANDROID_KEYSTORE_B64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` (= arena) ve `ANDROID_KEY_PASSWORD`. `arena.jks` dosyasını güvenli bir yerde saklayın ve kimseyle paylaşmayın.

## 2) Kullanım

| | Windows / Linux | Android |
|---|---|---|
| İlk açılış (ARENA_URL yoksa) | Adres sorulur | Adres sorulur |
| Yenile | F5 | Geri tuşu → Yenile |
| Tam ekran | F11 | Her zaman tam ekran |
| Adresi değiştir | Ctrl + Shift + A | Geri tuşu → Adresi değiştir |
| Yazdır (karne, rapor) | Uygulamadaki Yazdır düğmesi | Uygulamadaki Yazdır düğmesi (Android yazdırma ekranı açılır) |
| Kâğıt okuma fotoğrafı | Dosya seç | Kamera ya da galeri |

Ekranda donma ya da karışıklık olursa uygulamadaki **🔧** düğmesine basın. Klavyede **Esc**'e art arda üç kez basmak da aynı işi görür. Bu işlem çizimleri ve kayıtları silmez.

## 3) Derlemeden hemen kullanmak için (başlatıcılar)

`baslaticilar` klasöründeki dosyaların içine `/exec` adresini yazın:
- **Windows:** `Matematik Arenasi (Windows).bat`. Edge'i ya da Chrome'u adres çubuğu ve sekme olmadan, uygulama penceresi olarak açar.
- **Linux:** `matematik-arenasi.sh` (+ isteğe bağlı `.desktop` kısayolu).

Bu yöntemde tarayıcının kendi kısayolları (F12 gibi) tamamen kapatılamaz. Sağ tık ve uzun basma menüleri ise web uygulamasının kendisinde de kapatıldığı için çıkmaz. Tam koruma için derlenmiş uygulamayı kullanın.

## Klasörler
- `electron/`: Windows ve Linux uygulaması (Electron)
- `android/`: Android uygulaması (WebView, ek kütüphane yok)
- `.github/workflows/derle.yml`: otomatik derleme
- `baslaticilar/`: kurulumsuz başlatıcılar ve simge
