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
        CatalogItem("elixir_of_life", "consumable", null, "Elixir da Vida", 900, emptyMap(), "Lendário: zera a fadiga, cura Penalidade (se ativa), restaura 100% da Mana e concede +120 XP e +2 Pontos livres.", ItemRarity.LEGENDARY),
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
        ShadowMeta("sh_bellion", "Bellion", StatKey.FOR, 10),
        ShadowMeta("sh_kamish", "Kamish", StatKey.INT, 12)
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
            "boss_01_matsumoto",
            "Matsumoto Shigeo",
            "Estrategista de Bastidores",
            "Dirigente político japonês sem destaque de combate direto; atua apenas nos bastidores do plano na Ilha Jeju.",
            800, 260, 150, 45
        ),
        WeeklyBossTemplate(
            "boss_02_hwang_dongsuk",
            "Hwang Dongsuk",
            "Caçador Rank C · Emboscada",
            "Caçador Rank C que depende de emboscadas e vantagem numérica contra colegas mais fracos.",
            1050, 320, 190, 60
        ),
        WeeklyBossTemplate(
            "boss_03_kang_taeshik",
            "Kang Taeshik",
            "Assassino Rank B",
            "Assassino Rank B especialista em furtividade e execução rápida, mas superado por Jin-Woo ainda no começo da jornada.",
            1350, 390, 240, 75
        ),
        WeeklyBossTemplate(
            "boss_04_kim_chul",
            "Kim Chul",
            "Caçador Rank A · Vanguarda",
            "Caçador Rank A focado em defesa física, derrotado rapidamente no Portal Vermelho antes de virar a sombra Ferro.",
            1700, 460, 290, 90
        ),
        WeeklyBossTemplate(
            "boss_05_baruka",
            "Baruka",
            "Líder dos Elfos de Gelo",
            "Elfo de gelo ágil e líder do Portal Vermelho; supera caçadores Rank A comuns e exige trabalho em equipe de Jin-Woo com Igris e Ferro.",
            2150, 540, 350, 110
        ),
        WeeklyBossTemplate(
            "boss_06_hwang_dongsoo",
            "Hwang Dongsoo",
            "Caçador Rank S · Despertado",
            "Caçador Rank S reforçado por Norma Selner, mas que nunca vence outro Rank S na tela e cai fácil diante de Sung Il-Hwan e de Jin-Woo.",
            2700, 640, 420, 130
        ),
        WeeklyBossTemplate(
            "boss_07_goto_ryuji",
            "Goto Ryuji",
            "Ápice da Guilda Draw Sword",
            "Um dos caçadores Rank S mais fortes do Japão, acima da média dos Rank S coreanos, mas morto em um golpe pelo Rei das Formigas.",
            3350, 750, 500, 155
        ),
        WeeklyBossTemplate(
            "boss_08_kargalgan",
            "Kargalgan",
            "Xamã dos Orcs Superiores",
            "Xamã chefe dos Orcs Superiores, com grande arsenal de maldições e magia destrutiva em área (depois vira Presa / Tusk).",
            4100, 880, 590, 180
        ),
        WeeklyBossTemplate(
            "boss_09_vulcan_metus",
            "Vulcan e Metus",
            "Guardiões do Castelo Demoníaco",
            "Demônios guardiões de alto nível do Castelo Demoníaco, muito acima de monstros de portais comuns.",
            4950, 1020, 690, 210
        ),
        WeeklyBossTemplate(
            "boss_10_ant_king",
            "Rei das Formigas",
            "Predador Supremo de Jeju",
            "Predador Rank S extremo que massacra caçadores de elite na Ilha Jeju antes de ser derrotado e virar Beru.",
            5950, 1180, 800, 245
        ),
        WeeklyBossTemplate(
            "boss_11_kandiaru",
            "Kandiaru (O Arquiteto)",
            "Criador do Sistema",
            "Criador do Sistema e controlador da Estátua de Deus no Covil Duplo; exige o máximo de Jin-Woo antes do despertar completo.",
            7100, 1360, 930, 285
        ),
        WeeklyBossTemplate(
            "boss_12_kamish",
            "Kamish",
            "Dragão da Calamidade",
            "Dragão servo de Antares que causou a maior calamidade da humanidade e precisou de cinco caçadores de Nível Nacional para cair.",
            8500, 1560, 1080, 330
        ),
        WeeklyBossTemplate(
            "boss_13_legia",
            "Legia (Monarca do Começo)",
            "Monarca Acorrentado",
            "Entra aqui na forma em que aparece na história (acorrentado e drenado pelos Governantes); solto e em poder total, subiria para o bloco dos demais Monarcas.",
            10100, 1780, 1250, 380
        ),
        WeeklyBossTemplate(
            "boss_14_rakan",
            "Rakan (Monarca das Presas)",
            "Monarca das Bestas",
            "Força física e transformação bestial em escala de Monarca, acima de qualquer caçador comum ou chefe de masmorra.",
            12000, 2020, 1440, 435
        ),
        WeeklyBossTemplate(
            "boss_15_tamak",
            "Tamak (Monarca do Corpo de Ferro)",
            "Bastilha Espiritual",
            "Defesa altíssima e manifestação espiritual em forma de golem.",
            14200, 2290, 1650, 495
        ),
        WeeklyBossTemplate(
            "boss_16_yogumunt",
            "Yogumunt (Monarca da Transfiguração)",
            "Mestre dos Portais",
            "Especialista em magia, portais e suporte estratégico entre os Monarcas.",
            16800, 2590, 1890, 560
        ),
        WeeklyBossTemplate(
            "boss_17_baran",
            "Baran (Monarca das Chamas Brancas)",
            "Baran Original",
            "Considerando o Baran original (a versão do Castelo Demoníaco era apenas uma réplica enfraquecida).",
            19800, 2930, 2160, 635
        ),
        WeeklyBossTemplate(
            "boss_18_sillad",
            "Sillad (Monarca do Gelo)",
            "Soberano da Geada",
            "Combina congelamento instantâneo e estratégia letal, sendo capaz de matar Go Gunhee.",
            23400, 3320, 2480, 720
        ),
        WeeklyBossTemplate(
            "boss_19_querehsha",
            "Querehsha (Monarca das Pragas)",
            "Rainha dos Insetos",
            "Regeneração extrema, venenos letais e exércitos de insetos.",
            27800, 3780, 2860, 820
        ),
        WeeklyBossTemplate(
            "boss_20_antares",
            "Antares (Monarca da Destruição)",
            "Rei dos Dragões · Final",
            "Vilão final em combate da obra original, líder dos dragões e único inimigo cujo Sopro da Destruição apaga sombras permanentemente.",
            34000, 4500, 3400, 1000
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
