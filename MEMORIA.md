# Memoria del proyecto

- 2026-12-02: El APK real se compila en `Winlator-NeuralScale/` (no en `app/` de la raíz, que es el andamiaje de Hefesto).
- 2026-12-02: El daemon de Gradle de Hefesto arranca con `-Xmx1024m` e ignora `gradle.properties`; para el merge de dex se fuerza 4096m al final de `gradlew` y en `Winlator-NeuralScale/gradle.properties`.
- 2026-12-02: Sin NDK instalado, `preparePulseAudioCpp` fallaba al configurar. Se omite cuando `winlatorSkipNative=true`.
- 2026-12-02: El refactor de temas usa `AppTheme`/`ThemeMode`/`AccentPreset`; sus cadenas están en `app/src/main/res/values*/ui_theme_strings.xml`. `ui_accent` es un color, no una cadena (usar `ui_accent_custom`).
- 2026-12-02: Compilación correcta (`BUILD SUCCESSFUL`). APK en `Winlator-NeuralScale/app/build/outputs/apk/debug/app-debug.apk`.
- 2026-12-02: Integrado paquete OptiScaler real en `app/src/main/assets/fsr4_bridge/` y staging desde `Fsr4NpuManager`: copia DLLs/ini de OptiScaler, fakenvapi, dlssg_to_fsr3, XeFG/libxell, FG DX12; crea alias `dxgi.dll=OptiScaler.dll`; añade overrides `dxgi=n,b;fakenvapi=n,b;dlssg_to_fsr3_amd_is_better=n,b`.
- 2026-12-03: OptiScaler tiene lista de compatibilidad editable en `Winlator-NeuralScale/app/src/main/assets/optiscaler_compatibility.json` (22 juegos, inputs/notas) cargada por `OptiScalerCompatibility.java`; `ModernSidebarHost.kt` añade botón “Supported games” + BottomSheet con búsqueda/badges, y detecta juego por ruta/exe para mostrar recomendación de loader. Build Hefesto OK, APK debug generado.
- 2026-12-03: Retirados artefactos Godot del proyecto (`project.godot`, `export_presets.cfg`, escena/script, iconos y 637 metadatos `.import`); se conserva el módulo Android `Winlator-NeuralScale/` y sus recursos.
