# Prism Visuals — Fabric 26.3

Клієнтський мод із чотирма оригінальними візуальними темами для HUD. Це стартова основа, яку можна розширювати власними елементами інтерфейсу та ефектами.

## Що вже є

- **NEON** — бірюзово-фіолетові акценти.
- **ROYAL** — фіолетово-золоті акценти.
- **BLOSSOM** — рожево-персикові акценти.
- **MINT** — м'ятно-блакитні акценти.
- Напівпрозора HUD-панель із плавною анімацією кольору.
- Координати гравця.
- Перемикання тем клавішею **F6**.
- Увімкнення/вимкнення HUD клавішею **F7**.
- Клавіші можна змінити в **Options → Controls → Key Binds → Prism Visuals**.

## Вимоги

- Minecraft Java Edition **26.3**
- Fabric Loader **0.20.1 або новіший**
- Fabric API для Minecraft 26.3
- Java Development Kit **25**
- Gradle **9.6.0** або новіший

## Збірка

Відкрий папку проєкту в IntelliJ IDEA та встанови Gradle JVM на JDK 25. Після синхронізації Gradle виконай:

```bash
gradle build
```

Готовий мод буде в `build/libs/`.

Щоб створити Gradle Wrapper у себе локально (необов'язково):

```bash
gradle wrapper --gradle-version 9.6.0
```

Після цього можна збирати через `./gradlew build` (Windows: `gradlew.bat build`).

## Примітка

Це **клієнтський HUD-мод**: сервер не потрібно модифікувати, але в цій версії він не замінює шейдери, текстури чи моделі. Теми та елементи інтерфейсу створені з нуля; вони наслідують загальні сучасні дизайнерські прийоми, а не копіюють файли або брендинг платних модів.

## Animated hotbar and inventory skin (26.3)

This build also replaces the vanilla hotbar layer with a custom rounded hotbar and adds a visual skin to vanilla container screens (including the player inventory):

- rounded, semi-transparent hotbar and inventory slot panels;
- eased movement of the selected hotbar slot;
- four existing Prism color themes also recolor the hotbar and inventory panels;
- the carried item eases behind the mouse cursor while dragging;
- when a stack appears in a new slot, its icon glides into that slot for about 190 ms;
- vanilla slot hit-testing, click handling, quick-move logic, and server inventory packets are not replaced.

The inventory skin is visual-only. It is implemented through a client mixin against Minecraft 26.3's `AbstractContainerScreen` extraction methods. The main player inventory gets separate rounded top and lower panels; other container screens get rounded outer panels and rounded slot plates.

### Updated controls

- `F6` — cycle Prism color theme.
- `F7` — toggle the Prism coordinate HUD and custom hotbar together.

### Compatibility notes

This source targets Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.166.2+26.3, and Java 25. The current build container has Java 21, so the project could not be compiled here; run Gradle with JDK 25 to verify the mapped mixin targets against your exact Fabric setup.

## Швидка збірка (Windows / macOS / Linux)

1. Встанови **JDK 25** (наприклад, Temurin) і **Gradle 9.6+** (або відкрий проєкт в IntelliJ IDEA).
2. У папці проєкту виконай: `gradle wrapper --gradle-version 9.6.0`, потім `./gradlew build` (Windows: `gradlew.bat build`).
3. Файл `build/libs/prism-visuals-1.0.0.jar` поклади в `.minecraft/mods` разом із Fabric API 0.166.2+26.3.

## Збірка без встановлення (GitHub Actions)

1. Створи репозиторій на github.com і завантаж туди вміст папки проєкту (разом з папкою `.github`).
2. Відкрий вкладку **Actions**, дочекайся зеленої галочки (приблизно 3-5 хв).
3. Відкрий завершений запуск і внизу, в розділі **Artifacts**, завантаж `prism-visuals-jar`. Усередині буде готовий `.jar`.
