package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.TouchControlsSerializer

@Database(
    entities = [GameEntity::class, GpuDriverEntity::class, TouchLayoutEntity::class],
    version = 2,
    exportSchema = false
)
abstract class KitsuneDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun gpuDriverDao(): GpuDriverDao
    abstract fun touchLayoutDao(): TouchLayoutDao

    companion object {
        @Volatile
        private var INSTANCE: KitsuneDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE games ADD COLUMN coverFilePath TEXT")
            }
        }

        fun getInstance(context: Context): KitsuneDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KitsuneDatabase::class.java,
                    "kitsune_nx.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object KitsuneSeedData {
    fun initialGames(): List<GameEntity> = listOf(
        GameEntity(
            title = "Neon Velocity NX (Homebrew)",
            titleId = "0100K1T5U0010001",
            developer = "KitsuneDev Homebrew",
            fileUri = null,
            fileName = "neon_velocity_vulkan.nro",
            format = "NRO",
            fileSizeBytes = 68_420_000L,
            coverKey = "cyber",
            isBuiltInHomebrew = true,
            isFavorite = true,
            compatibilityNote = "Sempurna • 60 FPS • Vulkan",
            lastPlayedAt = System.currentTimeMillis() - 3_600_000L,
            playtimeMinutes = 42
        ),
        GameEntity(
            title = "Skyfall Monolith 3D (Shader Lab)",
            titleId = "0100K1T5U0020002",
            developer = "AetherNX Lab",
            fileUri = null,
            fileName = "skyfall_monolith_3d.nro",
            format = "NRO",
            fileSizeBytes = 142_800_000L,
            coverKey = "fantasy",
            isBuiltInHomebrew = true,
            isFavorite = false,
            compatibilityNote = "Stabil • 60 FPS • FSR Ready",
            lastPlayedAt = System.currentTimeMillis() - 86_400_000L,
            playtimeMinutes = 25
        ),
        GameEntity(
            title = "Crystal Cavern 16-Bit (Input Test)",
            titleId = "0100K1T5U0030003",
            developer = "RetroSwitch Homebrew",
            fileUri = null,
            fileName = "crystal_cavern_2d.nro",
            format = "NRO",
            fileSizeBytes = 24_500_000L,
            coverKey = "retro",
            isBuiltInHomebrew = true,
            isFavorite = false,
            compatibilityNote = "Ringan • 60 FPS • NCE",
            lastPlayedAt = 0L,
            playtimeMinutes = 10
        )
    )

    fun initialDrivers(): List<GpuDriverEntity> = listOf(
        GpuDriverEntity(
            name = "System Vulkan Driver",
            version = "Bawaan Perangkat",
            vendor = "OEM / Android System",
            vulkanApiVersion = "Vulkan 1.1 / 1.3",
            supportedArch = "Universal (Adreno / Mali / Xclipse)",
            description = "Driver bawaan sistem paling aman dan stabil untuk chipset non-Adreno (Mali, PowerVR) atau pengujian awal.",
            isBuiltIn = true,
            isActive = true
        ),
        GpuDriverEntity(
            name = "Mesa Turnip v24.3.0-R9",
            version = "24.3.0-R9",
            vendor = "Mesa Freedreno (K11MCH1)",
            vulkanApiVersion = "Vulkan 1.3.296",
            supportedArch = "Adreno 6xx & 7xx (Snapdragon)",
            description = "Kompatibilitas shader tertinggi untuk game 3D Switch, perbaikan artefak bayangan & performa tinggi pada Snapdragon.",
            isBuiltIn = true,
            isActive = false
        ),
        GpuDriverEntity(
            name = "Mesa Turnip v24.1.0-R18",
            version = "24.1.0-R18",
            vendor = "Mesa Freedreno",
            vulkanApiVersion = "Vulkan 1.3.285",
            supportedArch = "Adreno 618–750",
            description = "Versi stabil klasik dengan konsumsi memori lebih rendah untuk perangkat RAM 6GB–8GB.",
            isBuiltIn = true,
            isActive = false
        ),
        GpuDriverEntity(
            name = "Qualcomm Adreno Proprietary",
            version = "v762.10",
            vendor = "Qualcomm Technologies",
            vulkanApiVersion = "Vulkan 1.3.275",
            supportedArch = "Snapdragon 8 Gen 2 / Gen 3",
            description = "Driver resmi Qualcomm dengan kompilasi shader cepat pada game Unreal Engine & Unity.",
            isBuiltIn = true,
            isActive = false
        )
    )

    fun initialTouchLayouts(): List<TouchLayoutEntity> = listOf(
        TouchLayoutEntity(
            name = "Handheld Standar",
            description = "Tata letak Joy-Con klasik seimbang untuk layar ponsel & tablet",
            globalOpacity = 0.85f,
            globalScale = 1.0f,
            hapticEnabled = true,
            stickDeadzone = 0.12f,
            controlsJson = TouchControlsSerializer.toJson(TouchControlsSerializer.defaultHandheldLayout()),
            isActive = true
        ),
        TouchLayoutEntity(
            name = "Action & FPS (Claw)",
            description = "Tombol bahu L/R/ZL/ZR lebih besar + L3/R3 aktif untuk kontrol cepat",
            globalOpacity = 0.88f,
            globalScale = 1.05f,
            hapticEnabled = true,
            stickDeadzone = 0.08f,
            controlsJson = TouchControlsSerializer.toJson(TouchControlsSerializer.actionClawLayout()),
            isActive = false
        ),
        TouchLayoutEntity(
            name = "2D Retro Ringkas",
            description = "D-Pad diperbesar, Analog kanan & tombol ekstra disembunyikan",
            globalOpacity = 0.80f,
            globalScale = 1.0f,
            hapticEnabled = true,
            stickDeadzone = 0.14f,
            controlsJson = TouchControlsSerializer.toJson(TouchControlsSerializer.retro2DLayout()),
            isActive = false
        )
    )
}
