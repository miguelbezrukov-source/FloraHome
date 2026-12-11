package com.florahome.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class PlantCategory(val titleRu: String) {
    ZAMIOCULCAS("Замиокулькасы"),
    SUCCULENTS("Суккуленты"),
    MONSTERA_AROIDS("Монстеры и ароидные"),
    FICUS("Фикусы"),
    ORCHIDS("Орхидеи"),
    FERNS("Папоротники"),
    FLOWERING("Цветущие"),
    OTHER("Прочее")
}

@Serializable
enum class SafetyLevel(val titleRu: String, val shortLabel: String) {
    SAFE("Безопасно для детей и животных", "Безопасно"),
    CAUTION_THORNS("Осторожно: колючки / жёсткие листья", "Колючее"),
    TOXIC("Ядовито при попадании внутрь", "Ядовито")
}

@Serializable
enum class CareType(val titleRu: String, val actionVerbRu: String) {
    WATER("Полив", "Полить"),
    FERTILIZE("Подкормка", "Подкормить"),
    PRUNE("Подрезка / формировка", "Подрезать"),
    MIST("Опрыскивание", "Опрыскать"),
    REPOT("Пересадка", "Пересадить")
}

@Serializable
enum class ZoneType(val titleRu: String) {
    WINDOWSILL("Подоконник"),
    SHELF("Стеллаж / полка"),
    CABINET("Шкаф у окна"),
    FLOOR("Напольная зона"),
    BALCONY("Лоджия / балкон")
}

@Serializable
enum class LightLevel(val titleRu: String) {
    BRIGHT_SUN("Прямое солнце"),
    BRIGHT_INDIRECT("Яркий рассеянный"),
    MEDIUM("Полутень"),
    SHADE("Тень / глубина комнаты")
}

@Serializable
enum class PlantVisualStyle {
    ZAMIOCULCAS,
    MONSTERA,
    SUCCULENT,
    CACTUS,
    FICUS,
    ORCHID,
    FERN,
    FLOWERING,
    PALM,
    TRAILING
}

@Serializable
enum class SeasonMode(val titleRu: String) {
    AUTO("Авто (по календарю)"),
    SUMMER("Лето (×1.0)"),
    WINTER("Зима (×множитель)")
}

@Serializable
enum class ThemeMode(val titleRu: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная")
}
