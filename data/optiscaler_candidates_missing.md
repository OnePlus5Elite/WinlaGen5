# Кандидаты вне OptiScaler wiki (теоретически совместимые)

Проверка сделана против `/projects/WinlaGen5/data/games.json` (717 записей, snapshot OptiScaler wiki 2026-12-05).
Ограничение: PCGamingWiki/AMD/Intel списки в этом окружении недоступны напрямую (PCGW Cloudflare 403, Wikipedia API без list-страниц по DLSS/FSR/XeSS, AMD supported-games страница без извлекаемого списка). Поэтому ниже — консервативный shortlist из широко известных PC-игр с нативным DLSS2+/FSR2+/XeSS, отсутствующих в текущей OptiScaler wiki; для каждого кандидата нужен ручной тест.

## Таблица (<=50)

| Game | Native_Upscaler | Почему_не_в_вики | Приоритет_теста |
|---|---|---|---|
| Assassin's Creed Valhalla | DLSS 2 / FSR 2 / XeSS | В wiki есть Mirage/Shadows/Origins/Black Flag Resynced, но Valhalla отсутствует. | high |
| Borderlands 3 | DLSS 2 / FSR 2 | В wiki есть Borderlands 4, но Borderlands 3 отсутствует. | high |
| Deathloop | DLSS 2 / FSR 2 / XeSS | Одиночный Arkane/DX12 тайтл с нативными апскейлерами; записи в OptiScaler wiki нет. | high |
| Far Cry 6 | DLSS 2 / FSR 2 / XeSS | В wiki нет (есть Far Cry 5). | high |
| Hi-Fi RUSH | DLSS 2 / FSR 2 / XeSS | Одиночная UE4 игра с нативными апскейлерами; записи в OptiScaler wiki нет. | high |
| Saints Row (2022) | DLSS 2 / FSR 2 / XeSS | AAA DX12 с нативными апскейлерами; записи в OptiScaler wiki нет. | high |
| A Plague Tale: Innocence | DLSS 2 / FSR 2 (зависит от версии/патча) | В wiki есть только Requiem; Innocence отсутствует. | med |
| Amnesia: The Bunker | FSR 2 | Одиночная игра с FSR2; записи в OptiScaler wiki нет. | med |
| Anno 1800 | DLSS 2 / FSR 2 (поздние версии) | Стратегия DX12 с нативными апскейлерами; записи в OptiScaler wiki нет. | med |
| Assassin's Creed Odyssey | DLSS (проверить версию) | Старая часть серии; в wiki отсутствует, нативный набор апскейлеров нужно подтвердить. | med |
| Control (original) | DLSS 2 | В wiki есть Control Ultimate Edition; оригинальный Control как отдельная запись отсутствует. | med |
| Crysis Remastered | DLSS 2 | В wiki есть Crysis 3 Remastered; Crysis Remastered отсутствует. | med |
| Crysis 2 Remastered | DLSS 2 | В wiki есть Crysis 3 Remastered; Crysis 2 Remastered отсутствует. | med |
| F1 23 | DLSS 2 / FSR 2 / XeSS | В wiki есть F1 22/24/25/26; F1 23 отсутствует. | med |
| Forza Motorsport (2023) | DLSS 2 / FSR 2 / XeSS | В wiki есть Forza Horizon 5; Forza Motorsport (2023) отсутствует. | med |
| GRID Legends | DLSS 2 / FSR 2 / XeSS | Гонка EA/Codemasters с нативными апскейлерами; записи в OptiScaler wiki нет. | med |
| Like a Dragon Gaiden: The Man Who Erased His Name | DLSS 2 / FSR 2 / XeSS | Серия Yakuza/Like a Dragon частично есть в wiki; эта часть отсутствует. | med |
| Like a Dragon: Ishin! | DLSS 2 / FSR 2 / XeSS | Серия в wiki представлена, но Ishin! отсутствует. | med |
| Metro Exodus (original) | DLSS 2 | В wiki есть Metro Exodus Enhanced Edition; оригинал как отдельный кейс не выделен. | med |
| Mortal Shell | DLSS 2 | В wiki есть Mortal Shell II; Mortal Shell отсутствует. | med |
| Shadow Warrior 3 | DLSS 2 / FSR 2 | Одиночный шутер с нативными апскейлерами; записи в OptiScaler wiki нет. | med |
| Warhammer 40,000: Darktide | DLSS 2 / FSR 2 / XeSS | Кооп/PvE шутер Fatshark; в OptiScaler wiki отсутствует. | med |
| Watch Dogs: Legion | DLSS 2 | В wiki есть Watch Dogs 2; Legion отсутствует. | med |
| Back 4 Blood | DLSS 2 | Кооп-шутер; в wiki нет. | low |
| Battlefield 2042 | DLSS 2 / FSR 2 / XeSS | Мультиплеерный шутер с нативными апскейлерами; в wiki нет. | low |
| Call of Duty: Warzone | DLSS 2 / FSR / XeSS | Онлайн/PvP, античит (Ricochet); в wiki нет. | low |
| Dead by Daylight | DLSS 2 / FSR 2 | Онлайн asym с EAC; в wiki нет. | low |
| Fortnite | DLSS 2 / FSR / XeSS | Онлайн, EAC/античит; в wiki нет. | low |
| Naraka: Bladepoint | DLSS 2 / FSR 2 / XeSS | Онлайн PvP, античит; в wiki нет. | low |
| Need for Speed Heat | DLSS 2 (проверить версию) | Старая NFS; в wiki нет, нативный апскейлер зависит от версии. | low |
| PUBG: Battlegrounds | DLSS 2 / FSR 2 | Онлайн PvP, античит; в wiki нет. | low |
| Starship Troopers: Extermination | FSR 2 / DLSS (проверить) | Онлайн кооп; в wiki нет, античит/онлайн-ограничения возможны. | low |
| The Finals | DLSS 2 / FSR 2 / XeSS | Онлайн PvP, античит; в wiki нет. | low |
| The First Descendant | DLSS 2/3 / FSR 2/3 / XeSS | Онлайн looter-shooter, античит/риск; в wiki нет. | low |
| Throne and Liberty | DLSS 2 / FSR 2 / XeSS | MMO, античит/риск; в wiki нет. | low |

## Не включены (не проходят фильтр)
- Онлайн/PvP с EAC/BattlEye/собственным античитом (Apex/Warzone/Fortnite/PUBG/DbD/Naraka/The Finals и т.п.) — только низкий приоритет/ручная проверка риска.
- Игры без нативного DLSS2+/FSR2+/XeSS (старые ремастеры/2D/модовые кейсы без нативного входа).
- Игры, уже присутствующие в `data/games.json` (включая Control Ultimate Edition, Metro Exodus Enhanced Edition, Crysis 3 Remastered, F1 22/24/25/26 и др.).
