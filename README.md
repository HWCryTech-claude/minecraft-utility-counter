# Spend Counter

Fabric-мод для Minecraft **1.21.11**. Считает, сколько предметов потратил каждый игрок: заряды ветра, паутину, эндер-жемчуг и остальные израсходованные предметы.

Счётчик растёт только когда предмет реально уходит из инвентаря: бросок жемчуга или заряда ветра, установка паутины, еда, зелья и другие траты. В креативе предметы не считаются.

## Что умеет

- HUD слева сверху показывает расход за сессию и за всё время.
- Клавиша **H** прячет и показывает HUD.
- Статистика сохраняется в мире.
- На сервере мод нужен и на клиенте, и на сервере.

## Команды

| Команда | Что делает |
| --- | --- |
| `/spent` или `/rashod` | Ваш расход: сессия и всего |
| `/spent all` | Полный список потраченных предметов |
| `/spent <игрок>` | Расход другого игрока (нужны права оператора) |
| `/spent top` | Топ по эндер-жемчугу |
| `/spent top minecraft:wind_charge` | Топ по выбранному предмету |
| `/spent reset` | Сбросить сессию |
| `/spent reset total` | Сбросить общий счёт (оператор) |

## Установка

1. Установите [Fabric Loader](https://fabricmc.net/use/) для Minecraft 1.21.11.
2. Положите [Fabric API](https://modrinth.com/mod/fabric-api) и `spendcounter-1.0.0.jar` в папку `mods`.
3. Запустите игру. Нужна Java 21.

Сборка jar:

```bash
./gradlew build
```

Готовый файл появится в `build/libs/spendcounter-1.0.0.jar`.

Для разработки с Gradle нужна Java 25, сам мод собирается под Java 21.

## Настройка

После первого запуска появится файл `config/spendcounter.json`:

```json
{
  "trackAllItems": true,
  "featuredItems": [
    "minecraft:wind_charge",
    "minecraft:cobweb",
    "minecraft:ender_pearl"
  ],
  "extraTrackedItems": []
}
```

- `featuredItems` — предметы на HUD и в `/spent`.
- `trackAllItems` — считать все потраченные предметы, а не только список.
- `extraTrackedItems` — дополнительные предметы, если `trackAllItems` выключен.

## Разработка

```bash
./gradlew runClient
./gradlew runServer
```
