package com.example.data

data class NpcHunterProfile(
    val card: HunterCard,
    val title: String,
    val guildRole: String,
    val bio: String,
    val quote: String,
    val stats: HunterStats,
    val weapon: String,
    val armor: String,
    val accessory: String,
    val runes: List<String>,
    val accentHex: Long
)

object NpcHunters {
    const val CHA_HAE_IN_UID = "npc_cha_hae_in"
    const val YOO_JINHO_UID = "npc_yoo_jinho"

    val CHA_HAE_IN = NpcHunterProfile(
        card = HunterCard(
            id = CHA_HAE_IN_UID,
            uid = CHA_HAE_IN_UID,
            name = "Cha Hae-In",
            photoUrl = "",
            avatarPreset = "flame",
            rank = "Rank S",
            level = 78L,
            hunterClass = "Lutador · Espadachim",
            power = 520L,
            streak = 142L,
            shadowsCount = 0L,
            friendCode = "NPC-CHA",
            frameId = "frame_abyss_70",
            bannerId = "banner_arena_init",
            equippedTitle = "A Dançarina da Lâmina",
            bioQuote = "Não vou deixar você carregar tudo sozinho. Me mostre o ritmo da sua lâmina."
        ),
        title = "A Dançarina da Lâmina",
        guildRole = "Vice-Mestre · Guilda Hunters",
        bio = "Caçadora Rank S de elite reconhecida pela esgrima veloz e precisa. Sua sensibilidade única à mana a levou a se aproximar do protagonista e lutar ao seu lado nas incursões mais perigosas.",
        quote = "“Não vou deixar você carregar tudo sozinho. Me mostre o ritmo da sua lâmina.”",
        stats = HunterStats(
            forStat = 72,
            agi = 94,
            vit = 58,
            sen = 86,
            intStat = 48
        ),
        weapon = "Espada Longa de Luz",
        armor = "Couraça Carmesim-Dourada",
        accessory = "Insígnia da Guilda Hunters",
        runes = listOf("Corrida", "Golpe Vital"),
        accentHex = 0xFFFB923CL
    )

    val YOO_JINHO = NpcHunterProfile(
        card = HunterCard(
            id = YOO_JINHO_UID,
            uid = YOO_JINHO_UID,
            name = "Yoo Jinho",
            photoUrl = "",
            avatarPreset = "hunter",
            rank = "Rank D",
            level = 18L,
            hunterClass = "Tanque",
            power = 128L,
            streak = 64L,
            shadowsCount = 0L,
            friendCode = "NPC-YOO",
            frameId = "frame_steel_10",
            bannerId = "banner_abyss_default",
            equippedTitle = "Escudo Leal da Ahjin",
            bioQuote = "Pode contar comigo, chefe! Mesmo contra monstros gigantes, eu vou segurar a linha de frente."
        ),
        title = "Escudo Leal da Ahjin",
        guildRole = "Vice-Mestre · Guilda Ahjin",
        bio = "Amigo fiel e braço direito do protagonista. Mesmo sendo um caçador Rank D, compensa com disciplina, equipamento defensivo de ponta e lealdade inabalável em cada missão.",
        quote = "“Pode contar comigo, chefe! Mesmo contra monstros gigantes, eu vou segurar a linha de frente.”",
        stats = HunterStats(
            forStat = 24,
            agi = 16,
            vit = 38,
            sen = 18,
            intStat = 26
        ),
        weapon = "Espada de Defesa Reforçada",
        armor = "Armadura Dourada Reluzente",
        accessory = "Anel da Família Yoojin",
        runes = listOf("Furtividade"),
        accentHex = 0xFF38BDF8L
    )

    val ALL_PROFILES: List<NpcHunterProfile> = listOf(CHA_HAE_IN, YOO_JINHO)
    val ALL_CARDS: List<HunterCard> = ALL_PROFILES.map { it.card }

    private val byUid: Map<String, NpcHunterProfile> = ALL_PROFILES.associateBy { it.card.uid }

    fun isNpc(uid: String): Boolean = byUid.containsKey(uid)

    fun findByUid(uid: String): NpcHunterProfile? = byUid[uid]

    /**
     * Merges synced real hunters with the 2 canonical NPC allies and returns
     * them sorted as a competitive Guild Ranking (Power DESC, Level DESC, Streak DESC).
     */
    fun mergeAndRank(realHunters: List<HunterCard>): List<HunterCard> {
        val seen = LinkedHashMap<String, HunterCard>()
        realHunters.forEach { card ->
            val key = card.uid.ifBlank { card.id }
            if (key.isNotBlank()) seen[key] = card
        }
        ALL_CARDS.forEach { npc ->
            seen.putIfAbsent(npc.uid, npc)
        }
        return seen.values.sortedWith(
            compareByDescending<HunterCard> { it.power }
                .thenByDescending { it.level }
                .thenByDescending { it.streak }
                .thenBy { it.name.lowercase() }
        )
    }
}
