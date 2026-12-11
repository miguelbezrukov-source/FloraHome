package com.florahome.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.florahome.app.data.model.CareType
import com.florahome.app.data.model.LightLevel
import com.florahome.app.data.model.PlantCategory
import com.florahome.app.data.model.PlantVisualStyle
import com.florahome.app.data.model.SafetyLevel
import com.florahome.app.data.model.ZoneType
import java.util.concurrent.TimeUnit

class FloraTypeConverters {
    @TypeConverter fun fromCategory(v: PlantCategory): String = v.name
    @TypeConverter fun toCategory(v: String): PlantCategory = runCatching { PlantCategory.valueOf(v) }.getOrDefault(PlantCategory.OTHER)

    @TypeConverter fun fromSafety(v: SafetyLevel): String = v.name
    @TypeConverter fun toSafety(v: String): SafetyLevel = runCatching { SafetyLevel.valueOf(v) }.getOrDefault(SafetyLevel.SAFE)

    @TypeConverter fun fromCareType(v: CareType): String = v.name
    @TypeConverter fun toCareType(v: String): CareType = runCatching { CareType.valueOf(v) }.getOrDefault(CareType.WATER)

    @TypeConverter fun fromZoneType(v: ZoneType): String = v.name
    @TypeConverter fun toZoneType(v: String): ZoneType = runCatching { ZoneType.valueOf(v) }.getOrDefault(ZoneType.WINDOWSILL)

    @TypeConverter fun fromLightLevel(v: LightLevel): String = v.name
    @TypeConverter fun toLightLevel(v: String): LightLevel = runCatching { LightLevel.valueOf(v) }.getOrDefault(LightLevel.BRIGHT_INDIRECT)

    @TypeConverter fun fromVisualStyle(v: PlantVisualStyle): String = v.name
    @TypeConverter fun toVisualStyle(v: String): PlantVisualStyle = runCatching { PlantVisualStyle.valueOf(v) }.getOrDefault(PlantVisualStyle.FICUS)
}

@Database(
    entities = [
        RoomEntity::class,
        ZoneEntity::class,
        CatalogSpeciesEntity::class,
        PlantEntity::class,
        CareLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(FloraTypeConverters::class)
abstract class FloraDatabase : RoomDatabase() {
    abstract fun roomDao(): RoomDao
    abstract fun zoneDao(): ZoneDao
    abstract fun catalogDao(): CatalogDao
    abstract fun plantDao(): PlantDao
    abstract fun careLogDao(): CareLogDao

    companion object {
        @Volatile
        private var INSTANCE: FloraDatabase? = null

        fun getInstance(context: Context): FloraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FloraDatabase::class.java,
                    "florahome.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object SeedData {
    fun defaultCatalog(): List<CatalogSpeciesEntity> = listOf(
        // Замиокулькасы
        CatalogSpeciesEntity(
            name = "Замиокулькас (Долларовое дерево)",
            latinName = "Zamioculcas zamiifolia",
            category = PlantCategory.ZAMIOCULCAS,
            defaultWateringDays = 14,
            winterWateringMultiplier = 1.5f,
            defaultFertilizingDays = 30,
            defaultRepottingDays = 730,
            safetyLevel = SafetyLevel.TOXIC,
            safetyNote = "Сок содержит оксалат кальция — держите вне доступа детей и питомцев",
            difficulty = "Новичок",
            temperatureRange = "18–28 °C",
            humidityLevel = "Низкая / обычная (30–50%)",
            lightDescription = "Переносит полутень, но лучше растёт при ярком рассеянном свете",
            soilDescription = "Рыхлый грунт для суккулентов с перлитом и высоким слоем дренажа",
            description = "Выносливое клубневое растение с плотными восковыми листьями. Запасает влагу в подземных клубнях и легко прощает забытый полив.",
            commonIssues = "Желтеют нижние ветки и размягчается стебель — признак перелива. Дайте грунту полностью просохнуть.",
            careNotes = "Поливайте только после полного просыхания грунта до дна горшка.",
            visualStyle = PlantVisualStyle.ZAMIOCULCAS,
            potColorHex = 0xFFD9C7B8
        ),
        CatalogSpeciesEntity(
            name = "Замиокулькас Равен (Чёрный)",
            latinName = "Zamioculcas zamiifolia 'Raven'",
            category = PlantCategory.ZAMIOCULCAS,
            defaultWateringDays = 16,
            winterWateringMultiplier = 1.5f,
            defaultFertilizingDays = 35,
            safetyLevel = SafetyLevel.TOXIC,
            safetyNote = "Ядовитый сок — размещайте на верхних полках или вне детской",
            difficulty = "Новичок",
            temperatureRange = "18–27 °C",
            humidityLevel = "Низкая / обычная (30–50%)",
            lightDescription = "Рассеянный свет без палящего полуденного солнца",
            soilDescription = "Субстрат для суккулентов с добавлением крупного песка",
            description = "Эффектный тёмнолистный сорт замиокулькаса: молодые побеги ярко-салатовые, но за 3–4 недели темнеют до глубокого графитового оттенка.",
            commonIssues = "Если листья остаются светлыми — растению не хватает рассеянного света.",
            careNotes = "Растёт чуть медленнее классического сорта, требует ещё более редкого полива.",
            visualStyle = PlantVisualStyle.ZAMIOCULCAS,
            potColorHex = 0xFF4F5D55
        ),
        // Суккуленты
        CatalogSpeciesEntity(
            name = "Эхеверия (Каменная роза)",
            latinName = "Echeveria elegans",
            category = PlantCategory.SUCCULENTS,
            defaultWateringDays = 12,
            winterWateringMultiplier = 1.8f,
            defaultFertilizingDays = 45,
            safetyLevel = SafetyLevel.SAFE,
            safetyNote = "Полностью безопасно для детей и домашних животных",
            difficulty = "Новичок",
            temperatureRange = "15–28 °C (зимой прохладнее)",
            humidityLevel = "Низкая (25–45%)",
            lightDescription = "Яркое солнце (южный или восточный подоконник)",
            soilDescription = "Минеральный грунт для кактусов и суккулентов с песком и цеолитом",
            description = "Компактный розеточный суккулент с мясистыми сизоватыми листьями, покрытыми природным восковым налётом (пруином).",
            commonIssues = "Вытягивается стебель — мало солнца. Не стирайте матовый налёт с листьев и не лейте воду в центр розетки.",
            careNotes = "Поливайте по краю горшка, когда почва полностью сухая.",
            visualStyle = PlantVisualStyle.SUCCULENT,
            potColorHex = 0xFFC67B5C
        ),
        CatalogSpeciesEntity(
            name = "Крассула (Денежное дерево)",
            latinName = "Crassula ovata",
            category = PlantCategory.SUCCULENTS,
            defaultWateringDays = 10,
            winterWateringMultiplier = 1.6f,
            defaultFertilizingDays = 30,
            defaultPruningDays = 120,
            safetyLevel = SafetyLevel.TOXIC,
            safetyNote = "Листья токсичны для кошек и собак при поедании",
            difficulty = "Новичок",
            temperatureRange = "16–26 °C",
            humidityLevel = "Низкая (30–45%)",
            lightDescription = "Яркий свет, хорошо переносит прямые лучи",
            soilDescription = "Воздухопроницаемый грунт для суккулентов",
            description = "Древовидный суккулент с толстым стволом и округлыми «монетками»-листьями. При хорошем освещении края листьев красиво краснеют.",
            commonIssues = "Листья сморщились — пора полить. Опадают зелёные листья — перелив или слишком тёплая зимовка.",
            careNotes = "Прищипывайте верхушки весной для формирования густой кроны.",
            visualStyle = PlantVisualStyle.SUCCULENT,
            potColorHex = 0xFFB56E52
        ),
        CatalogSpeciesEntity(
            name = "Хавортия полосатая",
            latinName = "Haworthiopsis attenuata",
            category = PlantCategory.SUCCULENTS,
            defaultWateringDays = 12,
            winterWateringMultiplier = 1.6f,
            defaultFertilizingDays = 45,
            safetyLevel = SafetyLevel.SAFE,
            safetyNote = "Полностью безопасно для детей и домашних животных",
            difficulty = "Новичок",
            temperatureRange = "16–26 °C",
            humidityLevel = "Низкая (30–45%)",
            lightDescription = "Яркий рассеянный свет, без обжигающего южного солнца",
            soilDescription = "Грунт для суккулентов с мелким гравием",
            description = "Миниатюрный суккулент с тёмно-зелёными листьями и белыми рельефными полосками. Компактный, не имеет колючек.",
            commonIssues = "Коричневеют кончики листьев — слишком яркое прямое солнце или сухой воздух у батареи.",
            careNotes = "Отлично подходит для детской комнаты на светлом подоконнике.",
            visualStyle = PlantVisualStyle.SUCCULENT,
            potColorHex = 0xFFE3D5C3
        ),
        CatalogSpeciesEntity(
            name = "Эхинокактус Грузони",
            latinName = "Echinocactus grusonii",
            category = PlantCategory.SUCCULENTS,
            defaultWateringDays = 18,
            winterWateringMultiplier = 2.0f,
            defaultFertilizingDays = 60,
            safetyLevel = SafetyLevel.CAUTION_THORNS,
            safetyNote = "Острые колючки! Не ставьте в зоне досягаемости детей",
            difficulty = "Новичок",
            temperatureRange = "12–30 °C",
            humidityLevel = "Низкая (20–40%)",
            lightDescription = "Максимум прямого солнца",
            soilDescription = "Песчано-гравийный субстрат для кактусов",
            description = "Шаровидный кактус с золотистыми колючками («Золотой шар»). Медленно растёт, любит сухой воздух и много солнца.",
            commonIssues = "Размягчение у основания — гниль от перелива. Зимой при прохладе почти не поливают.",
            careNotes = "Поливайте тёплой отстоянной водой строго по краю горшка.",
            visualStyle = PlantVisualStyle.CACTUS,
            potColorHex = 0xFFC2825A
        ),
        // Монстеры и ароидные
        CatalogSpeciesEntity(
            name = "Монстера Делициоза",
            latinName = "Monstera deliciosa",
            category = PlantCategory.MONSTERA_AROIDS,
            defaultWateringDays = 7,
            winterWateringMultiplier = 1.4f,
            defaultFertilizingDays = 21,
            defaultPruningDays = 90,
            defaultMistingDays = 4,
            safetyLevel = SafetyLevel.TOXIC,
            safetyNote = "Ядовитый сок — держите подальше от малышей и животных",
            difficulty = "Новичок",
            temperatureRange = "20–27 °C",
            humidityLevel = "Повышенная (55–70%)",
            lightDescription = "Яркий рассеянный свет (нужен для красивых прорезей на листьях)",
            soilDescription = "Рыхлый ароидный микс: сосновая кора, перлит, торф, древесный уголь",
            description = "Крупная тропическая лиана с фирменными резными листьями. Быстро становится главным акцентом гостиной.",
            commonIssues = "Новые листья растут без прорезей — не хватает света. Капли воды на краях листьев утром (гуттация) — норма или лёгкий избыток влаги.",
            careNotes = "Протирайте листья влажной салфеткой и направляйте воздушные корни к опоре из мха.",
            visualStyle = PlantVisualStyle.MONSTERA,
            potColorHex = 0xFF8C6248
        ),
        CatalogSpeciesEntity(
            name = "Эпипремнум золотистый (Потос)",
            latinName = "Epipremnum aureum",
            category = PlantCategory.MONSTERA_AROIDS,
            defaultWateringDays = 6,
            winterWateringMultiplier = 1.4f,
            defaultFertilizingDays = 21,
            defaultPruningDays = 60,
            defaultMistingDays = 5,
            safetyLevel = SafetyLevel.TOXIC,
            safetyNote = "Сок раздражает слизистые — размещайте на высоких полках",
            difficulty = "Новичок",
            temperatureRange = "18–27 °C",
            humidityLevel = "Умеренная (45–60%)",
            lightDescription = "От полутени до яркого рассеянного света",
            soilDescription = "Лёгкий универсальный грунт с перлитом",
            description = "Быстрорастущая ампельная лиана с сердцевидными листьями. Идеальна для стеллажей, шкафов и подвесных кашпо.",
            commonIssues = "Желтеют отдельные листья у основания — перелив; пропадают светлые пятна — мало света.",
            careNotes = "Легко размножается черенками в воде, обрезка стимулирует кущение.",
            visualStyle = PlantVisualStyle.TRAILING,
            potColorHex = 0xFFD4B59E
        ),
        CatalogSpeciesEntity(
            name = "Спатифиллум (Женское счастье)",
            latinName = "Spathiphyllum wallisii",
            category = PlantCategory.MONSTERA_AROIDS,
            defaultWateringDays = 4,
            winterWateringMultiplier = 1.3f,
            defaultFertilizingDays = 14,
            defaultMistingDays = 3,
            safetyLevel = SafetyLevel.TOXIC,
            safetyNote = "Токсично при поедании, держите вне доступа детей и кошек",
            difficulty = "Средняя",
            temperatureRange = "19–25 °C",
            humidityLevel = "Высокая (60–75%)",
            lightDescription = "Рассеянный свет или лёгкая полутень",
            soilDescription = "Влагоёмкий слабокислый грунт с корой и перлитом",
            description = "Элегантное цветущее ароидное с глянцевой тёмной листвой и белыми парусовидными соцветиями.",
            commonIssues = "Почернели кончики листьев — сухой воздух или жёсткая вода. Поникли листья — срочно полейте, восстановится за пару часов.",
            careNotes = "Любит тесноватый горшок — в нём цветёт охотнее.",
            visualStyle = PlantVisualStyle.FLOWERING,
            potColorHex = 0xFFE6DFD5
        ),
        // Фикусы
        CatalogSpeciesEntity(
            name = "Фикус Бенджамина",
            latinName = "Ficus benjamina",
            category = PlantCategory.FICUS,
            defaultWateringDays = 6,
            winterWateringMultiplier = 1.4f,
            defaultFertilizingDays = 21,
            defaultPruningDays = 90,
            defaultMistingDays = 4,
            safetyLevel = SafetyLevel.TOXIC,
            safetyNote = "Млечный сок может вызывать раздражение кожи",
            difficulty = "Средняя",
            temperatureRange = "19–25 °C",
            humidityLevel = "Повышенная (50–65%)",
            lightDescription = "Яркий рассеянный свет без холодных сквозняков",
            soilDescription = "Питательный рыхлый грунт для фикусов",
            description = "Классическое домашнее деревце с изящной густой кроной и гибкими веточками.",
            commonIssues = "Сбрасывает листья осенью или после перестановки — реакция на сквозняк, смену света или перелив.",
            careNotes = "Не любит частые перестановки; поливайте, когда верхние 2–3 см грунта подсохли.",
            visualStyle = PlantVisualStyle.FICUS,
            potColorHex = 0xFF9C7861
        ),
        CatalogSpeciesEntity(
            name = "Фикус каучуконосный (Эластика)",
            latinName = "Ficus elastica",
            category = PlantCategory.FICUS,
            defaultWateringDays = 8,
            winterWateringMultiplier = 1.4f,
            defaultFertilizingDays = 28,
            defaultPruningDays = 120,
            safetyLevel = SafetyLevel.TOXIC,
            safetyNote = "Млечный сок токсичен при проглатывании",
            difficulty = "Новичок",
            temperatureRange = "18–26 °C",
            humidityLevel = "Умеренная (45–60%)",
            lightDescription = "Яркий рассеянный свет",
            soilDescription = "Рыхлый питательный субстрат для декоративно-лиственных",
            description = "Скульптурный фикус с крупными кожистыми глянцевыми листьями, который хорошо держит форму дерева.",
            commonIssues = "Нижние листья опускаются и желтеют — переувлажнение грунта.",
            careNotes = "Протирайте листья от пыли, поливайте после просыхания верхних 3–4 см почвы.",
            visualStyle = PlantVisualStyle.FICUS,
            potColorHex = 0xFF5D6B5E
        ),
        // Орхидеи
        CatalogSpeciesEntity(
            name = "Орхидея Фаленопсис",
            latinName = "Phalaenopsis",
            category = PlantCategory.ORCHIDS,
            defaultWateringDays = 8,
            winterWateringMultiplier = 1.3f,
            defaultFertilizingDays = 21,
            defaultPruningDays = 180,
            safetyLevel = SafetyLevel.SAFE,
            safetyNote = "Безопасно для детей и домашних животных",
            difficulty = "Средняя",
            temperatureRange = "20–26 °C",
            humidityLevel = "Повышенная (50–70%)",
            lightDescription = "Яркий рассеянный свет (восточный или западный подоконник)",
            soilDescription = "Сосновая кора средней фракции, прозрачный горшок с вентиляцией",
            description = "Самая популярная домашняя орхидея, способная цвести по 3–6 месяцев подряд крупными «бабочками».",
            commonIssues = "Корни потемнели и мягкие — застой воды. Корни серебристые — идеальный момент для полива.",
            careNotes = "Поливайте погружением горшка на 15–20 мин в тёплую мягкую воду; не оставляйте воду в пазухах листьев.",
            visualStyle = PlantVisualStyle.ORCHID,
            potColorHex = 0xFFEFEAE4
        ),
        // Папоротники
        CatalogSpeciesEntity(
            name = "Нефролепис (Папоротник)",
            latinName = "Nephrolepis exaltata",
            category = PlantCategory.FERNS,
            defaultWateringDays = 3,
            winterWateringMultiplier = 1.3f,
            defaultFertilizingDays = 21,
            defaultMistingDays = 2,
            safetyLevel = SafetyLevel.SAFE,
            safetyNote = "Безопасно для детей, кошек и собак",
            difficulty = "Средняя",
            temperatureRange = "18–24 °C",
            humidityLevel = "Высокая (60–80%)",
            lightDescription = "Полутень или мягкий рассеянный свет без прямого солнца",
            soilDescription = "Лёгкий влагоёмкий слабокислый грунт для папоротников",
            description = "Пышный каскадный папоротник с ажурными зелёными вайями. Отлично увлажняет и освежает воздух в спальне.",
            commonIssues = "Сохнут и осыпаются листочки — слишком сухой воздух (особенно зимой у радиаторов) или пересушка кома.",
            careNotes = "Держите грунт слегка влажным и регулярно опрыскивайте мягкой водой.",
            visualStyle = PlantVisualStyle.FERN,
            potColorHex = 0xFF7D9471
        ),
        CatalogSpeciesEntity(
            name = "Адиантум (Венерин волос)",
            latinName = "Adiantum raddianum",
            category = PlantCategory.FERNS,
            defaultWateringDays = 3,
            winterWateringMultiplier = 1.25f,
            defaultFertilizingDays = 28,
            defaultMistingDays = 2,
            safetyLevel = SafetyLevel.SAFE,
            safetyNote = "Полностью безопасно для детей и животных",
            difficulty = "Требовательный",
            temperatureRange = "18–23 °C",
            humidityLevel = "Очень высокая (65–80%)",
            lightDescription = "Рассеянный свет без прямых солнечных лучей",
            soilDescription = "Торфяной грунт с вермикулитом и хорошим дренажом",
            description = "Воздушный нежный папоротник с тончайшими чёрными черешками и кружевными листочками.",
            commonIssues = "Мгновенно подсушивает вайи при однократной пересушке грунта.",
            careNotes = "Идеально чувствует себя рядом с увлажнителем воздуха.",
            visualStyle = PlantVisualStyle.FERN,
            potColorHex = 0xFFB8A38F
        ),
        // Цветущие
        CatalogSpeciesEntity(
            name = "Сенполия (Узамбарская фиалка)",
            latinName = "Saintpaulia ionantha",
            category = PlantCategory.FLOWERING,
            defaultWateringDays = 4,
            winterWateringMultiplier = 1.3f,
            defaultFertilizingDays = 14,
            defaultPruningDays = 45,
            safetyLevel = SafetyLevel.SAFE,
            safetyNote = "Безопасно для детей и животных — идеально для детской",
            difficulty = "Средняя",
            temperatureRange = "20–24 °C",
            humidityLevel = "Умеренная (50–60%)",
            lightDescription = "Яркий рассеянный свет, беречь от полуденного солнца",
            soilDescription = "Специальный рыхлый торфяной грунт для фиалок с перлитом",
            description = "Компактное бархатистое растение, цветущее почти круглый год букетами нежных цветков.",
            commonIssues = "Пятна на листьях — попадание холодной воды или прямых солнечных лучей.",
            careNotes = "Поливайте в поддон или аккуратно под листья тёплой отстоянной водой; не опрыскивайте.",
            visualStyle = PlantVisualStyle.FLOWERING,
            potColorHex = 0xFFD9B8C4
        ),
        CatalogSpeciesEntity(
            name = "Шлюмбергера (Декабрист)",
            latinName = "Schlumbergera truncata",
            category = PlantCategory.FLOWERING,
            defaultWateringDays = 7,
            winterWateringMultiplier = 1.2f,
            defaultFertilizingDays = 21,
            safetyLevel = SafetyLevel.SAFE,
            safetyNote = "Безопасно и не имеет колючек",
            difficulty = "Новичок",
            temperatureRange = "16–24 °C",
            humidityLevel = "Умеренная (45–60%)",
            lightDescription = "Яркий рассеянный свет",
            soilDescription = "Рыхлый слабокислый субстрат с перлитом и корой",
            description = "Лесной цветущий кактус без колючек, который радует ярким цветением в ноябре–январе.",
            commonIssues = "Сбросил бутоны — горшок повернули или переставили во время бутонизации.",
            careNotes = "Не крутите горшок, как только появились бутоны.",
            visualStyle = PlantVisualStyle.FLOWERING,
            potColorHex = 0xFFC67B5C
        ),
        // Прочее
        CatalogSpeciesEntity(
            name = "Хлорофитум хохлатый",
            latinName = "Chlorophytum comosum",
            category = PlantCategory.OTHER,
            defaultWateringDays = 5,
            winterWateringMultiplier = 1.4f,
            defaultFertilizingDays = 21,
            defaultMistingDays = 5,
            safetyLevel = SafetyLevel.SAFE,
            safetyNote = "Безопасно и отлично очищает воздух в детской",
            difficulty = "Новичок",
            temperatureRange = "16–26 °C",
            humidityLevel = "Любая (35–60%)",
            lightDescription = "Универсально: от полутени до яркого света",
            soilDescription = "Универсальный грунт для комнатных растений",
            description = "Неприхотливый фонтан из дуговидных пёстрых листьев. Один из лучших природных фильтров воздуха для дома.",
            commonIssues = "Сухие коричневые кончики — сухой воздух или избыток фтора в водопроводной воде.",
            careNotes = "Быстро выпускает стрелки с дочерними розетками («детками»).",
            visualStyle = PlantVisualStyle.PALM,
            potColorHex = 0xFFCBD4C2
        ),
        CatalogSpeciesEntity(
            name = "Калатея Орбифолия",
            latinName = "Goeppertia orbifolia",
            category = PlantCategory.OTHER,
            defaultWateringDays = 5,
            winterWateringMultiplier = 1.3f,
            defaultFertilizingDays = 28,
            defaultMistingDays = 2,
            safetyLevel = SafetyLevel.SAFE,
            safetyNote = "Безопасно для детей и домашних животных",
            difficulty = "Требовательный",
            temperatureRange = "20–25 °C",
            humidityLevel = "Высокая (60–75%)",
            lightDescription = "Мягкий рассеянный свет или полутень",
            soilDescription = "Рыхлый слабокислый грунт с кокосовым субстратом",
            description = "Декоративная калатея с крупными круглыми полосатыми листьями, которые к вечеру поднимаются вверх («молитвенное растение»).",
            commonIssues = "Подсыхают края листьев — низкая влажность или жёсткая вода.",
            careNotes = "Поливайте только фильтрованной или отстоянной водой комнатной температуры.",
            visualStyle = PlantVisualStyle.MONSTERA,
            potColorHex = 0xFFA6B89E
        ),
        CatalogSpeciesEntity(
            name = "Сансевиерия (Тёщин язык)",
            latinName = "Dracaena trifasciata",
            category = PlantCategory.OTHER,
            defaultWateringDays = 14,
            winterWateringMultiplier = 1.6f,
            defaultFertilizingDays = 45,
            safetyLevel = SafetyLevel.TOXIC,
            safetyNote = "Умеренно токсично для питомцев при поедании",
            difficulty = "Новичок",
            temperatureRange = "16–28 °C",
            humidityLevel = "Низкая / обычная (25–50%)",
            lightDescription = "От тени до яркого солнца",
            soilDescription = "Суккулентный грунт с песком и дренажом",
            description = "Архитектурное сверхвыносливое растение с вертикальными мечевидными листьями. Выделяет кислород даже ночью.",
            commonIssues = "Мягкие жёлтые листья у основания — залив или попадание воды в центр розетки.",
            careNotes = "Идеальна для спальни; лучше недолить, чем перелить.",
            visualStyle = PlantVisualStyle.ZAMIOCULCAS,
            potColorHex = 0xFF6B7B6E
        ),
        CatalogSpeciesEntity(
            name = "Хамедорея изящная (Пальма)",
            latinName = "Chamaedorea elegans",
            category = PlantCategory.OTHER,
            defaultWateringDays = 6,
            winterWateringMultiplier = 1.4f,
            defaultFertilizingDays = 21,
            defaultMistingDays = 3,
            safetyLevel = SafetyLevel.SAFE,
            safetyNote = "Безопасно для детей и животных",
            difficulty = "Новичок",
            temperatureRange = "18–25 °C",
            humidityLevel = "Повышенная (50–65%)",
            lightDescription = "Полутень или мягкий рассеянный свет",
            soilDescription = "Грунт для пальм с перлитом",
            description = "Компактная изящная домашняя пальма, которая спокойно растёт даже в глубине комнаты.",
            commonIssues = "Сухие кончики листьев — сухой воздух; паутинный клещ появляется при жаре.",
            careNotes = "Любит опрыскивание тёплой водой и регулярный тёплый душ.",
            visualStyle = PlantVisualStyle.PALM,
            potColorHex = 0xFFC2956E
        )
    )

    suspend fun populateIfEmpty(db: FloraDatabase) {
        if (db.catalogDao().count() == 0) {
            db.catalogDao().insertAll(defaultCatalog())
        }
        if (db.roomDao().getAll().isNotEmpty()) return

        val catalogByName = db.catalogDao().getAll().associateBy { it.name }
        val now = System.currentTimeMillis()
        fun daysAgo(days: Long): Long = now - TimeUnit.DAYS.toMillis(days)

        fun fromSpecies(
            zoneId: Long,
            nickname: String,
            speciesName: String,
            waterAgoDays: Long,
            fertAgoDays: Long = 10,
            posX: Float,
            posY: Float,
            scale: Float = 1.0f,
            zIndex: Float = 1f
        ): PlantEntity {
            val sp = catalogByName[speciesName] ?: defaultCatalog().first()
            return PlantEntity(
                zoneId = zoneId,
                speciesId = sp.id,
                nickname = nickname,
                speciesName = sp.name,
                category = sp.category,
                visualStyle = sp.visualStyle,
                potColorHex = sp.potColorHex,
                safetyLevel = sp.safetyLevel,
                safetyNote = sp.safetyNote,
                wateringIntervalDays = sp.defaultWateringDays,
                winterWateringMultiplier = sp.winterWateringMultiplier,
                fertilizingIntervalDays = sp.defaultFertilizingDays,
                pruningIntervalDays = sp.defaultPruningDays,
                mistingIntervalDays = sp.defaultMistingDays,
                repottingIntervalDays = sp.defaultRepottingDays,
                lastWateredAt = daysAgo(waterAgoDays),
                lastFertilizedAt = daysAgo(fertAgoDays),
                lastPrunedAt = daysAgo(30),
                lastMistedAt = daysAgo(2),
                lastRepottedAt = daysAgo(120),
                difficulty = sp.difficulty,
                temperatureNote = sp.temperatureRange,
                humidityNote = sp.humidityLevel,
                lightNote = sp.lightDescription,
                soilNote = sp.soilDescription,
                description = sp.description,
                commonIssues = sp.commonIssues,
                notes = sp.careNotes,
                posX = posX,
                posY = posY,
                scale = scale,
                zIndex = zIndex
            )
        }

        val livingId = db.roomDao().insert(
            RoomEntity(name = "Гостиная", iconKey = "living", sortOrder = 0, isChildSafetyZone = false)
        )
        val bedroomId = db.roomDao().insert(
            RoomEntity(name = "Спальня", iconKey = "bedroom", sortOrder = 1, isChildSafetyZone = false)
        )
        val kidsId = db.roomDao().insert(
            RoomEntity(name = "Детская", iconKey = "kids", sortOrder = 2, isChildSafetyZone = true)
        )

        val livingSill = db.zoneDao().insert(
            ZoneEntity(roomId = livingId, name = "Подоконник у дивана", zoneType = ZoneType.WINDOWSILL, lightLevel = LightLevel.BRIGHT_INDIRECT, sortOrder = 0, isLocked = true)
        )
        val livingRack = db.zoneDao().insert(
            ZoneEntity(roomId = livingId, name = "Стеллаж", zoneType = ZoneType.SHELF, lightLevel = LightLevel.MEDIUM, sortOrder = 1, isLocked = true)
        )
        val bedroomLeftSill = db.zoneDao().insert(
            ZoneEntity(roomId = bedroomId, name = "Левый подоконник", zoneType = ZoneType.WINDOWSILL, lightLevel = LightLevel.BRIGHT_INDIRECT, sortOrder = 0, isLocked = true)
        )
        val bedroomCabinet = db.zoneDao().insert(
            ZoneEntity(roomId = bedroomId, name = "Шкаф у окна", zoneType = ZoneType.CABINET, lightLevel = LightLevel.MEDIUM, sortOrder = 1, isLocked = true)
        )
        val kidsSill = db.zoneDao().insert(
            ZoneEntity(roomId = kidsId, name = "Главный подоконник", zoneType = ZoneType.WINDOWSILL, lightLevel = LightLevel.BRIGHT_SUN, sortOrder = 0, isLocked = true)
        )

        db.plantDao().insertAll(
            listOf(
                fromSpecies(livingSill, "Монстера у окна", "Монстера Делициоза", waterAgoDays = 8, fertAgoDays = 20, posX = 0.24f, posY = 0.60f, scale = 1.12f, zIndex = 1f),
                fromSpecies(livingSill, "Замиокулькас", "Замиокулькас (Долларовое дерево)", waterAgoDays = 14, fertAgoDays = 12, posX = 0.54f, posY = 0.62f, scale = 1.0f, zIndex = 2f),
                fromSpecies(livingSill, "Фикус Бенджамина", "Фикус Бенджамина", waterAgoDays = 2, fertAgoDays = 22, posX = 0.80f, posY = 0.58f, scale = 1.04f, zIndex = 3f),
                fromSpecies(livingRack, "Потос на полке", "Эпипремнум золотистый (Потос)", waterAgoDays = 6, posX = 0.48f, posY = 0.56f, scale = 1.0f, zIndex = 1f),
                fromSpecies(bedroomLeftSill, "Белая орхидея", "Орхидея Фаленопсис", waterAgoDays = 8, posX = 0.32f, posY = 0.60f, scale = 1.04f, zIndex = 1f),
                fromSpecies(bedroomLeftSill, "Нефролепис", "Нефролепис (Папоротник)", waterAgoDays = 1, posX = 0.70f, posY = 0.62f, scale = 1.0f, zIndex = 2f),
                fromSpecies(bedroomCabinet, "Сансевиерия", "Сансевиерия (Тёщин язык)", waterAgoDays = 5, posX = 0.50f, posY = 0.60f, scale = 1.08f, zIndex = 1f),
                fromSpecies(kidsSill, "Хлорофитум", "Хлорофитум хохлатый", waterAgoDays = 5, posX = 0.24f, posY = 0.60f, scale = 1.02f, zIndex = 1f),
                fromSpecies(kidsSill, "Фиалка Маши", "Сенполия (Узамбарская фиалка)", waterAgoDays = 2, posX = 0.54f, posY = 0.64f, scale = 0.90f, zIndex = 2f),
                fromSpecies(kidsSill, "Хавортия", "Хавортия полосатая", waterAgoDays = 4, posX = 0.80f, posY = 0.65f, scale = 0.86f, zIndex = 3f)
            )
        )
    }
}
