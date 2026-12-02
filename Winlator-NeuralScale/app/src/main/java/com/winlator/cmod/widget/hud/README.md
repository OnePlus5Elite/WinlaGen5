# HUD styles

`WinlatorHUD` only collects the data and builds a `HudSnapshot`. The selected
`HudStyle` draws and measures that snapshot, so changing the look never changes
FPS, temperature, RAM or power collection.

## Add a style

1. Implement `HudStyle` (or copy `MangoHudStyle` as a starting point).
2. Use `HudSnapshot` for all values. Do not read sysfs, `CPUStatus` or preferences.
3. Register it in `HudStyleFactory`'s static block:

```java
register(MyStyle.ID, R.string.hud_style_my_style, MyStyle::new);
```

4. Add `hud_style_my_style` to `values/sidebar_strings.xml` (and the localized
   copies), plus any `hud_*` colors in `values/colors.xml`.
5. The new entry appears automatically in the in-game HUD style picker and is
   applied live through the `hud_style` preference.

`ClassicHudStyle` is the default and fallback. Keep its id (`classic`) stable so
existing users do not lose their HUD after an update.
