# Atlas Menu

[English](README.md) · **Türkçe**

Minecraft **26.3** (Fabric) için istemci tarafı bir arayüz modu: ana menüyü, menüleri, envanteri ve HUD'u yeniden tasarlar.

![Ana menü](docs/ekran/main-menu.jpg)

## Özellikler

- Yeni ana menü, duraklatma menüsü, ayarlar, dünya ve sunucu listeleri
- Yeniden düzenlenmiş envanter, sandık, tarif kitabı ve yaratıcı mod envanteri
- Tema, HUD ayarları, yakınlaştırma, pusula ve kayıtlı yerler
- Sandık sıralama ve fareyle hızlı eşya taşıma
- Türkçe ve İngilizce

## Ekran görüntüleri

### Ayarlar
![Ayarlar](docs/ekran/settings.jpg)

### Ses ayarları
![Ses ayarları](docs/ekran/sound.jpg)

### Dünyalar
![Dünyalar](docs/ekran/worlds.jpg)

### Sunucular
![Sunucular](docs/ekran/servers.jpg)

### HUD
![HUD](docs/ekran/hud.jpg)

### Duraklatma menüsü
![Duraklatma menüsü](docs/ekran/pause.jpg)

### Envanter
![Envanter](docs/ekran/inventory.jpg)

### Yaratıcı mod
![Yaratıcı mod](docs/ekran/creative.jpg)

### HUD ayarları
![HUD ayarları](docs/ekran/hud-settings.jpg)

### Tema ve renkler
![Tema ve renkler](docs/ekran/theme.jpg)

### Renk profilleri

| | |
|---|---|
| **Okyanus**<br>![Okyanus](docs/ekran/color-ocean.jpg) | **Orman**<br>![Orman](docs/ekran/color-forest.jpg) |
| **Kızıl**<br>![Kızıl](docs/ekran/color-crimson.jpg) | **Gün batımı**<br>![Gün batımı](docs/ekran/color-sunset.jpg) |
| **Gül**<br>![Gül](docs/ekran/color-rose.jpg) | **Gökkuşağı**<br>![Gökkuşağı](docs/ekran/color-rainbow.jpg) |

### Sandık: arama, sıralama, boşaltma
![Sandık: arama, sıralama, boşaltma](docs/ekran/chest.jpg)

### Dil ekranı
![Dil ekranı](docs/ekran/language.jpg)

### Kayıtlı yerler
![Kayıtlı yerler](docs/ekran/places.jpg)

## Kurulum

Fabric Loader 0.20 veya üzeri ve Java 25 gerekir. `atlas-menu-1.0.3.jar` dosyasını `mods/` klasörüne koyun.

## Derleme

```sh
./gradlew build
```

Jar `build/libs/` içinde oluşur.

## Lisans

[GPL-3.0-only](LICENSE). Adwaita Sans yazı tipi kendi lisansıyla dağıtılır:
[lisans metni](src/main/resources/assets/atlasmenu/font/adwaita_sans_license.txt).

Mod açılışta GitHub'daki son sürüme bakar ve ana menüde sorar; **Güncelle** demeden bir şey indirilmez. `-Datlas.update=false` bunu kapatır.
