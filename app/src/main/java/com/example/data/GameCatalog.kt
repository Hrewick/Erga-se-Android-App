package com.example.data

object GameCatalog {
    val AVATAR_PRESETS = listOf(
        AvatarPreset("hunter", "Caçador", 0xFF38BDF8, 0xFF071B33),
        AvatarPreset("monarch", "Monarca", 0xFFC084FC, 0xFF16072B),
        AvatarPreset("igris", "Carmesim", 0xFFFB7185, 0xFF2B0711),
        AvatarPreset("flame", "Chama", 0xFFFB923C, 0xFF291204),
        AvatarPreset("wolf", "Solitário", 0xFF93C5FD, 0xFF081826),
        AvatarPreset("abyss", "Abismo", 0xFFA855F7, 0xFF0A0824)
    )

    val RANKS = listOf(
        RankDef("E", "Rank E", 1, 10, 3, "Séries retas 3–5×5–8. Conclua 3 Missões/Portais Rank E para despertar para o Rank D."),
        RankDef("D", "Rank D", 11, 20, 6, "Libera Top Set simples (RPE 7–8). Conclua 6 desafios para avançar ao Rank C."),
        RankDef("C", "Rank C", 21, 30, 10, "Libera Rest-Pause (1×) e Transporte de Carga curto. Conclua 10 desafios para atingir o Rank B (Prova de Classe no Nv.40)."),
        RankDef("B", "Rank B", 31, 40, 15, "Libera Clusters curtos e Transporte Unilateral. Conclua 15 desafios para evoluir ao Rank A."),
        RankDef("A", "Rank A", 41, 50, 20, "Libera Clusters 4–5×[5×1] e Top Set + Back-off. Conclua 20 desafios para ascender ao Rank S."),
        RankDef("S", "Rank S", 51, 120, 999, "Ápice STR–ARM: Clusters pesados, Wave Loading, Isometrias de pico e One-Arm estável.")
    )

    val CATALOG_ITEMS = listOf(
        CatalogItem("potion", "consumable", null, "Poção de Recuperação", 90, emptyMap(), "Protege automaticamente contra 1 falha na Zona de Penalidade.", ItemRarity.COMMON),
        CatalogItem("purified_water", "consumable", null, "Elixir Purificador", 140, emptyMap(), "Purifica o corpo e concede +35 XP imediato + 15 de Ouro.", ItemRarity.COMMON),
        CatalogItem("mana_stone", "consumable", null, "Pedra de Mana", 180, emptyMap(), "Concede +50 XP, +1 Ponto livre e restaura +40 Mana (quando desbloqueada).", ItemRarity.RARE),
        CatalogItem("crystal_shard", "consumable", null, "Fragmento de Cristal", 260, emptyMap(), "Amplifica atributos base: +1 FOR e +1 AGI permanentes.", ItemRarity.EPIC),
        CatalogItem("portal_accelerator", "consumable", null, "Acelerador de Fenda", 180, emptyMap(), "Reduz 30 min da espera de 1h entre portais. Limite equilibrado: 3 usos/dia.", ItemRarity.RARE),
        CatalogItem("rift_key", "consumable", null, "Chave Dimensional Instantânea", 420, emptyMap(), "Remove totalmente a espera de 1h e reabre o próximo portal na hora. Limite: 2 usos/dia.", ItemRarity.EPIC),
        CatalogItem("kasaka", "equipment", EquipSlot.WEAPON, "Presa de Kasaka", 180, mapOf(StatKey.FOR to 3, StatKey.AGI to 2), "+3 FOR, +2 AGI (Veneno Paralisante).", ItemRarity.COMMON),
        CatalogItem("knight_killer", "equipment", EquipSlot.WEAPON, "Assassino de Cavaleiros", 420, mapOf(StatKey.FOR to 6, StatKey.SEN to 4), "+6 FOR, +4 SEN (Perfura Armaduras).", ItemRarity.RARE),
        CatalogItem("kamish", "equipment", EquipSlot.WEAPON, "Ira de Kamish", 1100, mapOf(StatKey.FOR to 14, StatKey.AGI to 8), "+14 FOR, +8 AGI (Relíquia Dracônica).", ItemRarity.LEGENDARY),
        CatalogItem("igris_armor", "equipment", EquipSlot.ARMOR, "Armadura Carmesim", 360, mapOf(StatKey.VIT to 6, StatKey.FOR to 2), "+6 VIT, +2 FOR.", ItemRarity.RARE),
        CatalogItem("monarch_armor", "equipment", EquipSlot.ARMOR, "Armadura do Monarca", 950, mapOf(StatKey.VIT to 12, StatKey.INT to 6), "+12 VIT, +6 INT.", ItemRarity.LEGENDARY),
        CatalogItem("demon_ring", "equipment", EquipSlot.ACCESSORY, "Anel do Lorde Demônio", 500, mapOf(StatKey.INT to 6, StatKey.SEN to 5), "+6 INT (+Ouro), +5 SEN.", ItemRarity.EPIC),
        CatalogItem("title_wolf_slayer", "title", EquipSlot.TITLE, "Assassino de Lobos", 650, mapOf(StatKey.AGI to 3, StatKey.SEN to 2), "+3 AGI, +2 SEN · +8% dano Boss · +4% drop · Banner exclusivo.", ItemRarity.RARE),
        CatalogItem("title_adversity", "title", EquipSlot.TITLE, "Aquele que Superou a Adversidade", 1800, mapOf(StatKey.VIT to 6, StatKey.FOR to 4), "+6 VIT, +4 FOR · -10% fadiga · +8% XP · -15% Penal. · Banner exclusivo.", ItemRarity.EPIC),
        CatalogItem("title_demon_hunter", "title", EquipSlot.TITLE, "Caçador de Demônios", 3800, mapOf(StatKey.FOR to 8, StatKey.INT to 6, StatKey.SEN to 4), "+8 FOR, +6 INT, +4 SEN · +15% Boss · +12% Ouro · +8% drop · Banner exclusivo.", ItemRarity.LEGENDARY)
    )

    val BOSS_DROPS = listOf(
        CatalogItem("drop_golem", "equipment", EquipSlot.ARMOR, "Couraça de Pedra do Golem", 0, mapOf(StatKey.VIT to 4, StatKey.FOR to 2), "Drop de Chefe: +4 VIT, +2 FOR.", ItemRarity.COMMON),
        CatalogItem("drop_igris_blade", "equipment", EquipSlot.WEAPON, "Espada Longa de Igris", 0, mapOf(StatKey.FOR to 8, StatKey.AGI to 5), "Drop de Chefe: +8 FOR, +5 AGI.", ItemRarity.RARE),
        CatalogItem("drop_orc_axe", "equipment", EquipSlot.WEAPON, "Machado de Kargalgan", 0, mapOf(StatKey.FOR to 11, StatKey.VIT to 5), "Drop de Chefe: +11 FOR, +5 VIT.", ItemRarity.EPIC)
    )

    val ALL_GEAR: List<CatalogItem> = CATALOG_ITEMS + BOSS_DROPS

    val ALL_SHADOWS = listOf(
        ShadowMeta("sh_igris", "Igris", StatKey.FOR, 4),
        ShadowMeta("sh_tank", "Tank", StatKey.VIT, 5),
        ShadowMeta("sh_iron", "Iron", StatKey.FOR, 5),
        ShadowMeta("sh_tusk", "Presas (Tusk)", StatKey.INT, 6),
        ShadowMeta("sh_kaisel", "Kaisel", StatKey.AGI, 6),
        ShadowMeta("sh_greed", "Ganância (Greed)", StatKey.FOR, 7),
        ShadowMeta("sh_beru", "Beru", StatKey.AGI, 8),
        ShadowMeta("sh_bellion", "Bellion", StatKey.FOR, 10)
    )

    val PORTAL_TEMPLATES = listOf(
        PortalTemplate(
            "Fenda Subterrânea",
            "Guardiã de Pedra do Subsolo",
            "Masmorra de entrada com foco em ritmo cardiorrespiratório e estabilidade de tronco.",
            listOf(
                "3 rounds de 40s Polichinelos + 30s Prancha",
                "4x15 Agachamento Livre com pausa de 2s",
                "3x12 Flexão de Braço controlada"
            )
        ),
        PortalTemplate(
            "Covil da Besta",
            "Lobo Alfa das Sombras",
            "Terreno instável que exige potência explosiva de pernas e tração.",
            listOf(
                "4x12 Afundo Alternado / Passada",
                "4x10 Remada Invertida ou Superman",
                "3 rounds de 25s Escalada (Mountain Climber)"
            )
        ),
        PortalTemplate(
            "Ruínas de Joben",
            "Golem Ancestral de Ruínas",
            "Combate contínuo para elevar resistência muscular e controle sob fadiga.",
            listOf(
                "4x15 Agachamento Profundo + 10 Flexões",
                "3x45s Prancha Lateral (cada lado)",
                "3x12 Burpee controlado"
            )
        )
    )

    val RED_PORTAL_TEMPLATES = listOf(
        PortalTemplate(
            "Portal Vermelho: Floresta Nevada",
            "Baruka, Líder dos Elfos de Gelo",
            "Isolamento total em nevasca mortal. Exige alta cadência, força e resistência extrema.",
            listOf(
                "5x15 Agachamento Explosivo / Goblet",
                "5x12 Flexão Diamante ou com Carga",
                "4 rounds de 45s Burpees + 45s Prancha"
            )
        ),
        PortalTemplate(
            "Portal Vermelho: Abismo de Fogo",
            "Vulcan, Lorde Demônio das Chamas",
            "Calor sufocante e pressão constante. Concede bônus direto de atributo ao vencer.",
            listOf(
                "5x12 Flexão Declinada / Arqueiro",
                "4x16 Afundo com Carga / Elevação Pélvica",
                "4x50s Abdômen Remador / Hollow Hold"
            )
        )
    )

    val WEEKLY_BOSS_TEMPLATES = listOf(
        WeeklyBossTemplate(
            "igris_crimson",
            "Igris, o Cavaleiro Carmesim",
            "Comandante da Sala do Trono Vermelho",
            "Esgrima implacável e velocidade letal. Exige coordenação de ao menos 2 Caçadores para quebrar sua guarda.",
            1200, 420, 260, 80
        ),
        WeeklyBossTemplate(
            "baran_demon_king",
            "Baran, o Rei dos Demônios",
            "Soberano das Chamas Brancas",
            "Tempestade de relâmpagos demoníacos e força bruta. Nenhum Caçador sobrevive sozinho ao golpe final.",
            1550, 540, 340, 110
        ),
        WeeklyBossTemplate(
            "jeju_ant_queen",
            "Rainha das Formigas de Jeju",
            "Matriarca da Colmeia Rank S",
            "Regeneração agressiva e enxame incessante. Cooperação da Guilda é obrigatória para selar a colônia.",
            1900, 680, 420, 140
        ),
        WeeklyBossTemplate(
            "system_architect",
            "O Arquiteto do Sistema",
            "Criador das Provas de Cartenon",
            "Manipula estátuas colossais e o próprio código do Sistema. Requer golpe conjunto para colapsar o núcleo.",
            2300, 850, 520, 180
        )
    )

    data class ChallengeTypeDef(
        val key: String,
        val title: String,
        val xp: Int,
        val gold: Int,
        val honor: Int
    )

    val CHALLENGE_TYPES = listOf(
        ChallengeTypeDef("pushups", "Duelo de Força: 50 Flexões + 2 min Prancha", 120, 60, 15),
        ChallengeTypeDef("squats", "Duelo de Resistência: 80 Agachamentos + 100 Polichinelos", 140, 70, 20),
        ChallengeTypeDef("power", "Confronto Direto de Poder & Sequência", 100, 50, 25)
    )

    fun findItem(id: String?): CatalogItem? = id?.let { key -> ALL_GEAR.firstOrNull { it.id == key } }
    fun findShadowMeta(id: String?): ShadowMeta? = id?.let { key -> ALL_SHADOWS.firstOrNull { it.id == key } }
}
