# LaTo Motors – Android natív projekt (1.0)

A LaTo Motors egy magyar nyelvű, offline autókarbantartási napló Androidra.

## Tartalom
- Több autó kezelése; az induló garázsban Lazac (2011 Ford Mondeo MK4 2.2 TDCi, 200 LE, Aisin automata) és Tompi (Ford Fusion) szerepel.
- Autó hozzáadása és kilométeróra-állás frissítése.
- Karbantartási tételek és egyedi kilométer-/hónap-periódusok.
- Csere rögzítése dátummal, kilométerrel és megjegyzéssel.
- Helyi offline adattárolás.
- JSON biztonsági mentés exportálása és visszaállítása az Android fájlválasztójával.
- Napi, közelgő szervizre figyelmeztető értesítés (500 km-es vagy 14 napos előrejelzési küszöb).

## Megnyitás és APK készítése
1. Telepítsd az Android Studio aktuális stabil verzióját.
2. Nyisd meg az Android Studio-ban ezt a projektmappát (`LaToMotors`).
3. Várd meg a Gradle szinkronizálását. A projekt Android Gradle Plugin 8.7.3-at, Kotlin 2.0.21-et és Android SDK 35-öt használ.
4. Android Studio: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. A telepíthető APK a `app/build/outputs/apk/debug/app-debug.apk` útvonalon készül el.

## Megjegyzések
- Ez egy natív Android Studio forrásprojekt, nem előre lefordított APK. Ebben a munkakörnyezetben nincs telepített Android SDK/Gradle buildkörnyezet, ezért az APK-t itt nem tudtam lefordítani.
- Az értesítésekhez Android 13 vagy újabb rendszeren engedélyezni kell az értesítéseket. A rendszer energiatakarékossági beállításai késleltethetik a napi emlékeztetőt.
- A biztonsági mentést érdemes időnként kézzel exportálni, és másik helyen is megőrizni.
- A kezdőadatok a korábban megadott Mondeo-adatokon alapulnak; a Tompi évjáratát, motorját és kilométeróra-állását a felületen lehet kitölteni/megadni.
