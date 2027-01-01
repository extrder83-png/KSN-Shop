package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CaptionCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val emoji: String = "✨",
    val order: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CaptionItem(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val categoryEmoji: String = "✨",
    val text: String = "",
    val gradientId: String = GradientPresets.SUNSET_GLOW.id,
    val imageUrl: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class GradientPreset(
    val id: String,
    val labelBn: String,
    val startColor: Long,
    val midColor: Long,
    val endColor: Long,
    val accentGlowColor: Long,
    val textColor: Long = 0xFFFFFFFF,
) {
    val composeColors: List<Color>
        get() = listOf(Color(startColor), Color(midColor), Color(endColor))
    val composeAccentGlow: Color
        get() = Color(accentGlowColor)
    val composeTextColor: Color
        get() = Color(textColor)
}

object GradientPresets {
    val SUNSET_GLOW = GradientPreset(
        id = "sunset_glow",
        labelBn = "সূর্যাস্ত",
        startColor = 0xFFDB2777,
        midColor = 0xFFEA580C,
        endColor = 0xFFF59E0B,
        accentGlowColor = 0x55FDE68A,
    )
    val MIDNIGHT_AURORA = GradientPreset(
        id = "midnight_aurora",
        labelBn = "মধ্যরাত",
        startColor = 0xFF1E1B4B,
        midColor = 0xFF4C1D95,
        endColor = 0xFF0E7490,
        accentGlowColor = 0x4467E8F9,
    )
    val EMERALD_NOOR = GradientPreset(
        id = "emerald_noor",
        labelBn = "নূর",
        startColor = 0xFF064E3B,
        midColor = 0xFF047857,
        endColor = 0xFF0F766E,
        accentGlowColor = 0x446EE7B7,
    )
    val ROSE_VELVET = GradientPreset(
        id = "rose_velvet",
        labelBn = "গোলাপ",
        startColor = 0xFF881337,
        midColor = 0xFFBE123C,
        endColor = 0xFFFB7185,
        accentGlowColor = 0x44FECDD3,
    )
    val ROYAL_OCEAN = GradientPreset(
        id = "royal_ocean",
        labelBn = "সাগর",
        startColor = 0xFF0F172A,
        midColor = 0xFF1D4ED8,
        endColor = 0xFF0284C7,
        accentGlowColor = 0x447DD3FC,
    )
    val AMBER_DUSK = GradientPreset(
        id = "amber_dusk",
        labelBn = "সন্ধ্যা",
        startColor = 0xFF451A03,
        midColor = 0xFFB45309,
        endColor = 0xFFD97706,
        accentGlowColor = 0x44FDE68A,
    )
    val LAVENDER_DREAM = GradientPreset(
        id = "lavender_dream",
        labelBn = "স্বপ্ন",
        startColor = 0xFF581C87,
        midColor = 0xFF9333EA,
        endColor = 0xFFDB2777,
        accentGlowColor = 0x44F5D0FE,
    )
    val NOIR_GOLD = GradientPreset(
        id = "noir_gold",
        labelBn = "অভিজাত",
        startColor = 0xFF09090B,
        midColor = 0xFF1F2937,
        endColor = 0xFF44403C,
        accentGlowColor = 0x44FBBF24,
    )

    val all: List<GradientPreset> = listOf(
        SUNSET_GLOW,
        MIDNIGHT_AURORA,
        EMERALD_NOOR,
        ROSE_VELVET,
        ROYAL_OCEAN,
        AMBER_DUSK,
        LAVENDER_DREAM,
        NOIR_GOLD,
    )

    fun byId(id: String): GradientPreset = all.firstOrNull { it.id == id } ?: SUNSET_GLOW
}

object DefaultSeedData {
    val categories: List<CaptionCategory> = listOf(
        CaptionCategory(id = "love", name = "ভালোবাসা", emoji = "❤️", order = 0L),
        CaptionCategory(id = "sad", name = "কষ্ট", emoji = "💔", order = 1L),
        CaptionCategory(id = "funny", name = "হাসি", emoji = "😂", order = 2L),
        CaptionCategory(id = "islamic", name = "ইসলামিক", emoji = "🕌", order = 3L),
        CaptionCategory(id = "friendship", name = "বন্ধুত্ব", emoji = "🤝", order = 4L),
        CaptionCategory(id = "motivation", name = "অনুপ্রেরণা", emoji = "✨", order = 5L),
    )

    val captions: List<CaptionItem> = listOf(
        CaptionItem(
            id = "demo_1",
            categoryId = "love",
            categoryName = "ভালোবাসা",
            categoryEmoji = "❤️",
            text = "তুমি পাশে থাকলে সাধারণ একটা দিনও\nঅদ্ভুত সুন্দর হয়ে ওঠে।",
            gradientId = GradientPresets.ROSE_VELVET.id,
        ),
        CaptionItem(
            id = "demo_2",
            categoryId = "love",
            categoryName = "ভালোবাসা",
            categoryEmoji = "❤️",
            text = "ভালোবাসা মানে বড় কোনো প্রতিশ্রুতি নয়,\nবরং নীরবে হাতটা ধরে রাখা।",
            gradientId = GradientPresets.SUNSET_GLOW.id,
        ),
        CaptionItem(
            id = "demo_3",
            categoryId = "love",
            categoryName = "ভালোবাসা",
            categoryEmoji = "❤️",
            text = "হাজারো ভিড়ে আমার চোখ\nশুধু তোমাকেই খুঁজে ফেরে।",
            gradientId = GradientPresets.LAVENDER_DREAM.id,
        ),
        CaptionItem(
            id = "demo_4",
            categoryId = "sad",
            categoryName = "কষ্ট",
            categoryEmoji = "💔",
            text = "সবচেয়ে গভীর কষ্টগুলো মানুষ\nহাসিমুখেই লুকিয়ে রাখে।",
            gradientId = GradientPresets.MIDNIGHT_AURORA.id,
        ),
        CaptionItem(
            id = "demo_5",
            categoryId = "sad",
            categoryName = "কষ্ট",
            categoryEmoji = "💔",
            text = "কিছু মানুষ চলে যায় না,\nশুধু গল্পের পাতা থেকে হারিয়ে যায়।",
            gradientId = GradientPresets.ROYAL_OCEAN.id,
        ),
        CaptionItem(
            id = "demo_6",
            categoryId = "sad",
            categoryName = "কষ্ট",
            categoryEmoji = "💔",
            text = "সময় সব ক্ষত সারিয়ে দেয় না,\nশুধু ব্যথা নিয়ে বেঁচে থাকতে শেখায়।",
            gradientId = GradientPresets.NOIR_GOLD.id,
        ),
        CaptionItem(
            id = "demo_7",
            categoryId = "funny",
            categoryName = "হাসি",
            categoryEmoji = "😂",
            text = "সকালে অ্যালার্ম বন্ধ করে ৫ মিনিট ঘুমানোর\nসিদ্ধান্তই আমার জীবনের সবচেয়ে বড় রিস্ক!",
            gradientId = GradientPresets.SUNSET_GLOW.id,
        ),
        CaptionItem(
            id = "demo_8",
            categoryId = "funny",
            categoryName = "হাসি",
            categoryEmoji = "😂",
            text = "টাকা নাকি সুখ কিনতে পারে না—\nতাই বলে কি ফ্রি-তে দুঃখ নেবো নাকি?",
            gradientId = GradientPresets.AMBER_DUSK.id,
        ),
        CaptionItem(
            id = "demo_9",
            categoryId = "funny",
            categoryName = "হাসি",
            categoryEmoji = "😂",
            text = "ডায়েট শুরু করলেই কেন জানি\nবিরিয়ানির ঘ্রাণ দশ গুণ বেড়ে যায়!",
            gradientId = GradientPresets.LAVENDER_DREAM.id,
        ),
        CaptionItem(
            id = "demo_10",
            categoryId = "islamic",
            categoryName = "ইসলামিক",
            categoryEmoji = "🕌",
            text = "নিশ্চয়ই কষ্টের সাথেই\nস্বস্তি রয়েছে।\n— সূরা আল-ইনশিরাহ",
            gradientId = GradientPresets.EMERALD_NOOR.id,
        ),
        CaptionItem(
            id = "demo_11",
            categoryId = "islamic",
            categoryName = "ইসলামিক",
            categoryEmoji = "🕌",
            text = "আল্লাহর উপর ভরসা রাখো,\nতিনি কখনো তোমাকে একা ছেড়ে দেবেন না।",
            gradientId = GradientPresets.ROYAL_OCEAN.id,
        ),
        CaptionItem(
            id = "demo_12",
            categoryId = "islamic",
            categoryName = "ইসলামিক",
            categoryEmoji = "🕌",
            text = "নামাজ শুধু একটি ইবাদত নয়,\nএটি অশান্ত হৃদয়ের সবচেয়ে বড় প্রশান্তি।",
            gradientId = GradientPresets.NOIR_GOLD.id,
        ),
        CaptionItem(
            id = "demo_13",
            categoryId = "friendship",
            categoryName = "বন্ধুত্ব",
            categoryEmoji = "🤝",
            text = "প্রকৃত বন্ধু সে-ই, যে তোমার নীরবতাকেও\nসবার আগে বুঝতে পারে।",
            gradientId = GradientPresets.ROYAL_OCEAN.id,
        ),
        CaptionItem(
            id = "demo_14",
            categoryId = "friendship",
            categoryName = "বন্ধুত্ব",
            categoryEmoji = "🤝",
            text = "এক কাপ চা আর প্রাণখোলা আড্ডা—\nসত্যিকারের বন্ধুত্বের সেরা ঠিকানা।",
            gradientId = GradientPresets.AMBER_DUSK.id,
        ),
        CaptionItem(
            id = "demo_15",
            categoryId = "friendship",
            categoryName = "বন্ধুত্ব",
            categoryEmoji = "🤝",
            text = "দূরত্ব যতই হোক, সত্যিকারের বন্ধুত্ব\nকখনো পুরোনো হয় না।",
            gradientId = GradientPresets.MIDNIGHT_AURORA.id,
        ),
        CaptionItem(
            id = "demo_16",
            categoryId = "motivation",
            categoryName = "অনুপ্রেরণা",
            categoryEmoji = "✨",
            text = "ছোট ছোট পদক্ষেপেই তৈরি হয়\nসবচেয়ে বড় সাফল্যের গল্প।",
            gradientId = GradientPresets.SUNSET_GLOW.id,
        ),
        CaptionItem(
            id = "demo_17",
            categoryId = "motivation",
            categoryName = "অনুপ্রেরণা",
            categoryEmoji = "✨",
            text = "আজকের পরিশ্রমই আগামী দিনের\nসবচেয়ে সুন্দর উপহার।",
            gradientId = GradientPresets.EMERALD_NOOR.id,
        ),
        CaptionItem(
            id = "demo_18",
            categoryId = "motivation",
            categoryName = "অনুপ্রেরণা",
            categoryEmoji = "✨",
            text = "নিজের উপর বিশ্বাস রাখো,\nতুমি যা ভাবো তার চেয়েও বেশি শক্তিশালী।",
            gradientId = GradientPresets.ROSE_VELVET.id,
        ),
    )
}
