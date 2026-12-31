# kulzos Android

kulzos.com için **resmi olmayan** bir Android okuma istemcisi. Ekşi Sözlük tarzı bu sözlüğü telefonda daha rahat okumak için yazıldı.

Bu uygulama kulzos.com tarafından yayımlanmaz, desteklenmez ve sitenin resmi bir API’si yoktur. İçerik herkese açık sayfalardan ve sitenin kendi arayüzünün kullandığı belgelenmemiş uçlardan okunur. Yazar adları ve kaynak bağlantıları korunur; istekler düşük hızda ve önbellekli yapılır.

## Neler var

- Gündem, bugün, günün başlığı, bir yıl önce bugün, en beğenilenler
- Başlık sayfası ve sayfalı girdiler
- `(bkz:)` ve yazar bağlantıları uygulama içinde açılır
- Arama, yazar profili, paylaşım
- Tema (sistem / açık / koyu) ve yazı boyutu
- Giriş ve yazma işlemleri yok

## Derleme

Gerekenler: JDK 17+, Android SDK (API 37.2).

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

Birim testleri kayıtlı HTML/JSON örnekleriyle çalışır; canlı ağa çıkmaz.

## Veri kaynakları

Site değişirse yalnızca `app/src/main/java/com/kulzos/android/data/remote` katmanı güncellenmelidir.

- Akışlar: `/json/canlilar.php?goster=…`
- Başlık / girdi: sayfa HTML’indeki `datatoshow` JSON
- Ana sayfa ve yazar profili: HTML seçicileri
- Arama: `/json/basliklar.php`, `/json/yazarlar.php`

## Lisans ve kullanım

İçerik hakları yazarlara ve kulzos.com’a aittir. Uygulamayı nazik bir okuyucu gibi kullanın; toplu tarama yapmayın.
