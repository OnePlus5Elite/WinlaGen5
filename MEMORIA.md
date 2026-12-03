# Memoria del proyecto

- 2026-12-02: El APK real se compila en `Winlator-NeuralScale/` (no en `app/` de la raíz, que es el andamiaje de Hefesto).
- 2026-12-02: El daemon de Gradle de Hefesto arranca con `-Xmx1024m` e ignora `gradle.properties`; para el merge de dex se fuerza 4096m al final de `gradlew` y en `Winlator-NeuralScale/gradle.properties`.
- 2026-12-02: Sin NDK instalado, `preparePulseAudioCpp` fallaba al configurar. Se omite cuando `winlatorSkipNative=true`.
- 2026-12-02: El refactor de temas usa `AppTheme`/`ThemeMode`/`AccentPreset`; sus cadenas están en `app/src/main/res/values*/ui_theme_strings.xml`. `ui_accent` es un color, no una cadena (usar `ui_accent_custom`).
- 2026-12-02: Compilación correcta (`BUILD SUCCESSFUL`). APK en `Winlator-NeuralScale/app/build/outputs/apk/debug/app-debug.apk`.
- 2026-12-02: Release v1.0.0 publicada con `WinlaGen5-1.0.0.apk` (debug, ~697 MB). La red del teléfono falla con TLS/DNS en gh; subir assets con curl -4 --http1.1 usando el token de `gh auth token`.
