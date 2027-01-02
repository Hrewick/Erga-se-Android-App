package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

data class AvatarFrameDef(
    val id: String,
    val name: String,
    val requiredLevel: Int,
    val rarityLabel: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val isDualRing: Boolean = false
)

data class ProfileBannerDef(
    val id: String,
    val name: String,
    val unlockLabel: String,
    val rarityLabel: String,
    @DrawableRes val drawableRes: Int,
    val accentHex: Long,
    val fallbackStartHex: Long,
    val fallbackEndHex: Long,
    val requiredTitleId: String? = null,
    val requiresHiddenClass: Boolean = false
)

data class BioQuoteDef(
    val id: String,
    val text: String
)

object ProfileCustomization {
    const val DEFAULT_FRAME_ID = "frame_novice"
    const val DEFAULT_BANNER_ID = "banner_abyss_default"
    const val DEFAULT_BIO_ID = "bio_pain"

    /**
     * 10 thin, refined avatar frames unlocked every 10 levels (Lv. 1, 10, 20, ..., 80, 100).
     * Never covers the avatar photo or face — rendered strictly around the outer border.
     */
    val FRAMES: List<AvatarFrameDef> = listOf(
        AvatarFrameDef(
            id = "frame_novice",
            name = "Ferro do Sistema",
            requiredLevel = 1,
            rarityLabel = "Comum",
            primaryHex = 0xFF94A3B8,
            secondaryHex = 0xFF475569
        ),
        AvatarFrameDef(
            id = "frame_steel_10",
            name = "Aço Glacial",
            requiredLevel = 10,
            rarityLabel = "Comum",
            primaryHex = 0xFF7DD3FC,
            secondaryHex = 0xFF334155
        ),
        AvatarFrameDef(
            id = "frame_spark_20",
            name = "Centelha Azul",
            requiredLevel = 20,
            rarityLabel = "Rara",
            primaryHex = 0xFF38BDF8,
            secondaryHex = 0xFF0284C7
        ),
        AvatarFrameDef(
            id = "frame_rift_30",
            name = "Esmeralda da Fenda",
            requiredLevel = 30,
            rarityLabel = "Rara",
            primaryHex = 0xFF34D399,
            secondaryHex = 0xFF0F766E,
            isDualRing = true
        ),
        AvatarFrameDef(
            id = "frame_amethyst_40",
            name = "Ametista Sombria",
            requiredLevel = 40,
            rarityLabel = "Épica",
            primaryHex = 0xFFC084FC,
            secondaryHex = 0xFF6D28D9,
            isDualRing = true
        ),
        AvatarFrameDef(
            id = "frame_crimson_50",
            name = "Carmesim de Sangue",
            requiredLevel = 50,
            rarityLabel = "Épica",
            primaryHex = 0xFFFB7185,
            secondaryHex = 0xFFBE123C,
            isDualRing = true
        ),
        AvatarFrameDef(
            id = "frame_sovereign_60",
            name = "Ouro Soberano",
            requiredLevel = 60,
            rarityLabel = "Lendária",
            primaryHex = 0xFFFACC15,
            secondaryHex = 0xFFB45309,
            isDualRing = true
        ),
        AvatarFrameDef(
            id = "frame_abyss_70",
            name = "Chamas do Abismo",
            requiredLevel = 70,
            rarityLabel = "Lendária",
            primaryHex = 0xFFFB923C,
            secondaryHex = 0xFFA855F7,
            isDualRing = true
        ),
        AvatarFrameDef(
            id = "frame_shadow_80",
            name = "Coroa das Sombras",
            requiredLevel = 80,
            rarityLabel = "Mítica",
            primaryHex = 0xFFA855F7,
            secondaryHex = 0xFF38BDF8,
            isDualRing = true
        ),
        AvatarFrameDef(
            id = "frame_monarch_100",
            name = "Monarca Supremo",
            requiredLevel = 100,
            rarityLabel = "Mítica Suprema",
            primaryHex = 0xFFFDE047,
            secondaryHex = 0xFFC084FC,
            isDualRing = true
        )
    )

    /**
     * 6 themed dark/action profile banners:
     * - 2 unlocked from the start
     * - 3 unlocked via conquered Titles
     * - 1 special banner unlocked via Hidden Class (Necromante / Monarca das Sombras)
     */
    val BANNERS: List<ProfileBannerDef> = listOf(
        ProfileBannerDef(
            id = "banner_abyss_default",
            name = "Horizonte das Fendas",
            unlockLabel = "Inicial",
            rarityLabel = "Comum",
            drawableRes = R.drawable.img_status_banner_1798663140431,
            accentHex = 0xFF38BDF8,
            fallbackStartHex = 0xFF0A213F,
            fallbackEndHex = 0xFF040914
        ),
        ProfileBannerDef(
            id = "banner_arena_init",
            name = "Trono Carmesim",
            unlockLabel = "Inicial",
            rarityLabel = "Comum",
            drawableRes = R.drawable.img_weekly_boss_bg_1798648802887,
            accentHex = 0xFFFB7185,
            fallbackStartHex = 0xFF2B0A16,
            fallbackEndHex = 0xFF06060D
        ),
        ProfileBannerDef(
            id = "banner_wolf_slayer",
            name = "Presa dos Lobos",
            unlockLabel = "Título: Assassino de Lobos",
            rarityLabel = "Rara",
            drawableRes = R.drawable.img_banner_wolf_slayer_1798846464130,
            accentHex = 0xFF60A5FA,
            fallbackStartHex = 0xFF0B2240,
            fallbackEndHex = 0xFF030712,
            requiredTitleId = "title_wolf_slayer"
        ),
        ProfileBannerDef(
            id = "banner_adversity",
            name = "Chama da Superação",
            unlockLabel = "Título: Superou a Adversidade",
            rarityLabel = "Épica",
            drawableRes = R.drawable.img_daily_banner_1798663141725,
            accentHex = 0xFFFB923C,
            fallbackStartHex = 0xFF2D1607,
            fallbackEndHex = 0xFF06070F,
            requiredTitleId = "title_adversity"
        ),
        ProfileBannerDef(
            id = "banner_demon_hunter",
            name = "Caçador de Demônios",
            unlockLabel = "Título: Caçador de Demônios",
            rarityLabel = "Lendária",
            drawableRes = R.drawable.img_banner_demon_hunter_1798857916626,
            accentHex = 0xFFFB7185,
            fallbackStartHex = 0xFF3A0912,
            fallbackEndHex = 0xFF07050A,
            requiredTitleId = "title_demon_hunter"
        ),
        ProfileBannerDef(
            id = "banner_shadow_monarch",
            name = "Domínio das Sombras",
            unlockLabel = "Classe Oculta: Necromante / Monarca",
            rarityLabel = "Exclusiva",
            drawableRes = R.drawable.img_banner_shadow_monarch_1798846464151,
            accentHex = 0xFFC084FC,
            fallbackStartHex = 0xFF260D4A,
            fallbackEndHex = 0xFF06030D,
            requiresHiddenClass = true
        )
    )

    val BIO_QUOTES: List<BioQuoteDef> = listOf(
        BioQuoteDef("bio_pain", "Se a dor não me matar, ela apenas me tornará mais forte."),
        BioQuoteDef("bio_ergase", "Erga-se."),
        BioQuoteDef("bio_alone", "Eu treino sozinho para não depender de sorte."),
        BioQuoteDef("bio_weakest", "O mais fraco de todos... até superar o meu próprio limite."),
        BioQuoteDef("bio_shadow", "As sombras respondem àqueles que nunca desistem."),
        BioQuoteDef("bio_discipline", "Disciplina diária vence qualquer talento adormecido."),
        BioQuoteDef("bio_protect", "Ficarei mais forte para proteger quem caminha ao meu lado."),
        BioQuoteDef("bio_monarch", "Não existem limites para quem encara o abismo de frente.")
    )

    fun findFrame(id: String?): AvatarFrameDef =
        FRAMES.firstOrNull { it.id == id } ?: FRAMES.first()

    fun findBanner(id: String?): ProfileBannerDef =
        BANNERS.firstOrNull { it.id == id } ?: BANNERS.first()

    fun findBioQuote(id: String?): BioQuoteDef =
        BIO_QUOTES.firstOrNull { it.id == id } ?: BIO_QUOTES.first()

    fun isFrameUnlocked(frame: AvatarFrameDef, level: Int): Boolean =
        level >= frame.requiredLevel

    fun isBannerUnlocked(banner: ProfileBannerDef, state: PlayerGameState): Boolean {
        if (banner.requiresHiddenClass) {
            return ClassRuneSystem.hasNecromancer(state) || ClassRuneSystem.hasMonarch(state)
        }
        val reqTitle = banner.requiredTitleId ?: return true
        return reqTitle in state.inventory
    }
}
