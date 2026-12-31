# kulzos Android

kulzos.com için **resmi olmayan** bir Android okuma istemcisi. Siteyle bağlantılı değildir; resmi bir API yoktur. Uygulama yalnızca herkese açık sayfaları ve sitenin kendi arayüzünün kullandığı belgelenmemiş GET uçlarını okur.

## Ne yapar

- Gündem, bugün, günün başlığı, bir yıl önce bugün ve en beğenilenler
- Başlık içinde sayfalı girdiler, yazar ve girdi bağlantıları
- Arama ve yazar profili
- Tema (sistem / açık / koyu / sepya), yazı tipi, boyut ve satır aralığı
- Geniş ekranda liste-detay düzeni, aşağı çekerek yenileme
- Çevrimdışı için HTTP ve Room önbelleği

Giriş, yazma, oy ve mesajlaşma bu sürümde yoktur.

## Derleme

Gereksinimler: JDK 17+, Android SDK (compileSdk 37.2).

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

Birim testleri kayıtlı HTML/JSON örnekleriyle çalışır; canlı ağa çıkmaz.

## Nezaket

İstemci kendini `KulzosAndroid` User-Agent ile tanıtır, istekleri yaklaşık saniyede bire sınırlar ve yanıtları önbelleğe alır. Toplu tarama yapmaz.

## Lisans ve içerik

Sözlük içeriği yazarlarına ve kulzos.com'a aittir. Bu depo yalnızca istemci kodunu kapsar.
