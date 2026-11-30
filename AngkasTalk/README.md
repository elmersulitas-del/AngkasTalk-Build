# Angkas Talk — Android prototype

## Gumawa ng APK sa Windows
I-extract ang ZIP. Sa Android Studio, buksan ang AngkasTalk folder na may settings.gradle. Gumamit ng Gradle 8.9, JDK 17 at Android SDK 35. Kung hihingi ang Studio ng Gradle distribution, piliin ang local Gradle 8.9 installation. I-sync ang project at piliin ang Build > Generate App Bundles or APKs > Generate APKs (o Build APK(s) sa ibang version). Nasa app/build/outputs/apk/debug/app-debug.apk ang resulta. Kailangan ng internet sa unang build.

Puwede ring mag-build sa Windows mula sa project folder gamit ang naka-install na Gradle 8.9: gradle assembleDebug. May kasamang GitHub Actions build kung ilalagay mo ang project sa sarili mong repository (settings.gradle sa repository root).

## Subukan nang nakaparada
1. I-install ang parehong APK sa Samsung A56 5G at Infinix. I-pair ang bawat helmet sa sariling phone. I-on ang Calls sa Bluetooth device settings.
2. Sa Samsung, buksan ang password-protected mobile hotspot. Ikonekta ang Infinix. Piliin ang manatiling connected kahit walang internet. Puwedeng patayin ang mobile data.
3. Sa Samsung, tapikin ang Host. Sa Infinix, ilagay ang IP at six-digit code, tapos Join. Kung maraming IP ang lumabas, gamitin ang Gateway sa Wi-Fi details ng Infinix. Payagan ang microphone at nearby devices sa bawat phone, tapos pindutin ulit ang Host o Join.
4. Ilayo ang dalawang phone sa bibig at magsalita sa bawat helmet. Tiyaking magkabilang panig ang naririnig. I-lock ang parehong screen at ulitin pagkalipas ng ilang minuto.
5. Tapikin ang End intercom kapag tapos na. Pagkatapos ng disconnect, buksan ulit ang Host at Join gamit ang bagong code.

Android 12 o mas bago. Dalawang phone lang, sa sarili ninyong password-protected hotspot. Walang server o recording. Ang audio at code ay dumadaan sa local network nang walang hiwalay na application-layer encryption. Walang automatic reconnect. Hindi pa nasubukan ang build o ang audio sa aktuwal na helmets at phones.
