package com.salyvn.omniwarfront.config

import net.kyori.adventure.bossbar.BossBar
import org.bukkit.Color
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.Registry
import org.bukkit.Sound
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.entity.EntityType
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.potion.PotionEffectType

enum class WardCaptureMode {
    FLIP,
    DESTROY;

    companion object {
        fun parse(raw: String): WardCaptureMode =
            runCatching { valueOf(raw.uppercase()) }.getOrDefault(FLIP)
    }
}

data class WardBuffSpec(
    val effectName: String,
    val amplifier: Int,
    val durationTicks: Int
)

data class AuraTierDefinition(
    val id: String,
    val displayName: String,
    val color: String,
    val icon: Material,
    val minAura: Int,
    val maxHealthBonus: Double,
    val damageBonus: Double,
    val killBonusGold: Double
) {
    fun coloredName(): String = "$color$displayName"
}

data class AuraMilestoneDefinition(
    val id: String,
    val auraThreshold: Int,
    val displayName: String,
    val broadcastMessage: String,
    val rewardCommands: List<String>
)

data class BossRewardTierDefinition(
    val id: String,
    val displayName: String,
    val minPercent: Double,
    val xpReward: Int,
    val commands: List<String>
)

data class GuiButtonSpec(
    val slot: Int,
    val material: Material,
    val name: String,
    val lore: List<String>
)

data class AdminModuleToggleSpec(
    val moduleKey: String,
    val slot: Int,
    val enabledMaterial: Material,
    val disabledMaterial: Material,
    val name: String,
    val lore: List<String>
)

class WarfrontConfig(private val plugin: JavaPlugin) {

    @Volatile var controlWardsEnabled: Boolean = true
    @Volatile var deathEchoEnabled: Boolean = true
    @Volatile var pvpAuraEnabled: Boolean = true
    @Volatile var bossContributionEnabled: Boolean = true

    @Volatile var autosaveIntervalSeconds: Long = 120L

    @Volatile var updateCheckerEnabled: Boolean = true
    @Volatile var modrinthSlug: String = "omniwarfront"
    @Volatile var spigotResourceId: Int = 0
    @Volatile var notifyOpsOnJoin: Boolean = true

    @Volatile var wardMaxPerPlayer: Int = 2
    @Volatile var wardMaxTotal: Int = 40
    @Volatile var wardPlantCooldownSeconds: Int = 60
    @Volatile var wardLifetimeSeconds: Int = 600
    @Volatile var wardRadius: Double = 14.0
    @Volatile var wardTickIntervalTicks: Long = 20L
    @Volatile var wardCaptureSeconds: Int = 8
    @Volatile var wardCaptureMode: WardCaptureMode = WardCaptureMode.FLIP
    @Volatile var wardCrystalBlock: Material = Material.BEACON
    @Volatile var wardLabelOffsetY: Double = 2.1
    @Volatile var wardLabelFormat: String = "&b%owner%'s Control Ward &7[%capture%%]"
    @Volatile var wardAllyGlowColor: Color = Color.fromRGB(0x38BDF8)
    @Volatile var wardContestedGlowColor: Color = Color.fromRGB(0xF97316)
    @Volatile var wardParticleName: String = "END_ROD"
    @Volatile var wardAllyBuffs: List<WardBuffSpec> = emptyList()

    @Volatile var echoXpCapturePercent: Double = 0.50
    @Volatile var echoCaptureLoot: Boolean = false
    @Volatile var echoLifetimeSeconds: Int = 600
    @Volatile var echoReclaimRadius: Double = 3.0
    @Volatile var echoAllowRivalContest: Boolean = true
    @Volatile var echoRivalGraceSeconds: Int = 60
    @Volatile var echoCrystalBlock: Material = Material.AMETHYST_CLUSTER
    @Volatile var echoGlowColor: Color = Color.fromRGB(0xC084FC)
    @Volatile var echoLabelOffsetY: Double = 1.8
    @Volatile var echoLabelFormat: String = "&dDeath Echo: %owner% &7(%xp% XP, %items% items)"
    @Volatile var echoParticleName: String = "SOUL_FIRE_FLAME"
    @Volatile var echoReclaimSoundName: String = "ENTITY_PLAYER_LEVELUP"

    @Volatile var auraStartingPoints: Int = 100
    @Volatile var auraKillGain: Int = 25
    @Volatile var auraDeathLoss: Int = 15
    @Volatile var auraMinPoints: Int = 0
    @Volatile var auraEliminationBonus: Int = 15
    @Volatile var auraAntiFarmCooldownSeconds: Int = 120
    @Volatile var auraAdminBoostAmount: Int = 150
    @Volatile var orderedAuraTiers: List<AuraTierDefinition> = emptyList()
    @Volatile var auraMilestones: List<AuraMilestoneDefinition> = emptyList()

    @Volatile var bossTrackedTypes: Set<EntityType> = emptySet()
    @Volatile var bossMinMaxHealth: Double = 80.0
    @Volatile var bossBarRadius: Double = 64.0
    @Volatile var bossBarColor: BossBar.Color = BossBar.Color.RED
    @Volatile var bossBarTitle: String = "&c%boss% &7| &f%leaderboard%"
    @Volatile var bossRewardTiers: List<BossRewardTierDefinition> = emptyList()

    @Volatile var fillerMaterial: Material = Material.GRAY_STAINED_GLASS_PANE
    @Volatile var stateEnabledText: String = "&aENABLED"
    @Volatile var stateDisabledText: String = "&cDISABLED"

    @Volatile var hubTitle: String = "&8OmniWarfront - Conquest Hub"
    @Volatile var hubSize: Int = 27
    @Volatile var hubAuraButton: GuiButtonSpec = defaultButton(10, Material.NETHERITE_SWORD, "&cPvP Aura & Milestones")
    @Volatile var hubWardButton: GuiButtonSpec = defaultButton(12, Material.BEACON, "&bActive Control Wards")
    @Volatile var hubEchoButton: GuiButtonSpec = defaultButton(14, Material.AMETHYST_SHARD, "&dDeath Echo Recovery")
    @Volatile var hubBossButton: GuiButtonSpec = defaultButton(16, Material.DRAGON_HEAD, "&6Boss Contribution Stats")
    @Volatile var hubAdminButton: GuiButtonSpec = defaultButton(22, Material.COMPARATOR, "&dAdmin Controls")
    @Volatile var hubCloseButton: GuiButtonSpec = defaultButton(26, Material.BARRIER, "&cClose")

    @Volatile var auraMenuTitle: String = "&8PvP Aura Tiers & Milestones"
    @Volatile var auraMenuSize: Int = 27
    @Volatile var auraMenuTierSlots: List<Int> = listOf(10, 12, 14, 16)
    @Volatile var auraMenuBackSlot: Int = 22
    @Volatile var auraMenuTierLore: List<String> = emptyList()
    @Volatile var auraStatusCurrent: String = "&aCURRENT TIER"
    @Volatile var auraStatusUnlocked: String = "&eREACHED"
    @Volatile var auraStatusLocked: String = "&cLOCKED"

    @Volatile var wardMenuTitle: String = "&8Active Control Wards"
    @Volatile var wardMenuSize: Int = 36
    @Volatile var wardMenuSlots: List<Int> = listOf(10, 11, 12, 13, 14, 15, 16)
    @Volatile var wardPlantButton: GuiButtonSpec = defaultButton(29, Material.BEACON, "&bPlant Control Ward Here")
    @Volatile var wardMenuBackSlot: Int = 31
    @Volatile var wardMenuEntryLore: List<String> = emptyList()

    @Volatile var echoMenuTitle: String = "&8Death Echo Recovery Tracker"
    @Volatile var echoMenuSize: Int = 27
    @Volatile var echoMenuSlots: List<Int> = listOf(10, 11, 12, 13, 14, 15, 16)
    @Volatile var echoMenuBackSlot: Int = 22
    @Volatile var echoMenuEntryLore: List<String> = emptyList()

    @Volatile var bossMenuTitle: String = "&8Boss Contribution Tiers"
    @Volatile var bossMenuSize: Int = 27
    @Volatile var bossMenuTierSlots: List<Int> = listOf(10, 12, 14, 16)
    @Volatile var bossSummaryButton: GuiButtonSpec = defaultButton(4, Material.NETHER_STAR, "&6Your Boss Record")
    @Volatile var bossMenuBackSlot: Int = 22
    @Volatile var bossMenuTierLore: List<String> = emptyList()

    @Volatile var adminGuiTitle: String = "&8OmniWarfront - Admin Controls"
    @Volatile var adminGuiSize: Int = 36
    @Volatile var adminModuleButtons: Map<String, AdminModuleToggleSpec> = emptyMap()
    @Volatile var adminShowcaseWardButton: GuiButtonSpec = defaultButton(20, Material.BEACON, "&bPlant Showcase Control Ward")
    @Volatile var adminShowcaseEchoButton: GuiButtonSpec = defaultButton(21, Material.AMETHYST_CLUSTER, "&dSpawn Test Death Echo")
    @Volatile var adminBoostAuraButton: GuiButtonSpec = defaultButton(22, Material.BLAZE_POWDER, "&cBoost Aura Tier")
    @Volatile var adminReloadButton: GuiButtonSpec = defaultButton(24, Material.REPEATER, "&eReload Configuration")
    @Volatile var adminBackButton: GuiButtonSpec = defaultButton(31, Material.ARROW, "&fBack to Hub")

    @Volatile private var messages: Map<String, String> = emptyMap()

    fun load() {
        plugin.reloadConfig()
        val cfg = plugin.config

        controlWardsEnabled = cfg.getBoolean("modules.control-wards", true)
        deathEchoEnabled = cfg.getBoolean("modules.death-echo", true)
        pvpAuraEnabled = cfg.getBoolean("modules.pvp-aura", true)
        bossContributionEnabled = cfg.getBoolean("modules.boss-contribution", true)

        autosaveIntervalSeconds = cfg.getLong("autosave-interval-seconds", 120L).coerceAtLeast(15L)

        updateCheckerEnabled = cfg.getBoolean("update-checker.enabled", true)
        modrinthSlug = cfg.getString("update-checker.modrinth-slug", "omniwarfront") ?: "omniwarfront"
        spigotResourceId = cfg.getInt("update-checker.spigot-resource-id", 0)
        notifyOpsOnJoin = cfg.getBoolean("update-checker.notify-ops-on-join", true)

        loadControlWards(cfg.getConfigurationSection("control-wards"))
        loadDeathEcho(cfg.getConfigurationSection("death-echo"))
        loadPvpAura(cfg.getConfigurationSection("pvp-aura"))
        loadBossContribution(cfg.getConfigurationSection("boss-contribution"))
        loadGui(cfg.getConfigurationSection("gui"))
        loadMessages(cfg.getConfigurationSection("messages"))
    }

    fun isModuleEnabled(moduleKey: String): Boolean = when (moduleKey.lowercase()) {
        "control-wards" -> controlWardsEnabled
        "death-echo" -> deathEchoEnabled
        "pvp-aura" -> pvpAuraEnabled
        "boss-contribution" -> bossContributionEnabled
        else -> false
    }

    fun setModuleEnabled(moduleKey: String, enabled: Boolean) {
        when (moduleKey.lowercase()) {
            "control-wards" -> controlWardsEnabled = enabled
            "death-echo" -> deathEchoEnabled = enabled
            "pvp-aura" -> pvpAuraEnabled = enabled
            "boss-contribution" -> bossContributionEnabled = enabled
            else -> return
        }
        plugin.config.set("modules.${moduleKey.lowercase()}", enabled)
        plugin.saveConfig()
    }

    fun prefix(): String = messages["prefix"] ?: "&8[&cOmniWarfront&8] &r"

    fun message(key: String, fallback: String = "&7[$key]"): String = messages[key] ?: fallback

    fun parseMaterial(name: String?, fallback: Material): Material {
        if (name.isNullOrBlank()) return fallback
        return Material.matchMaterial(name.trim().uppercase()) ?: fallback
    }

    fun parseColor(hex: String?, fallback: Color): Color {
        if (hex.isNullOrBlank()) return fallback
        val clean = hex.trim().removePrefix("#")
        return runCatching { Color.fromRGB(clean.toInt(16) and 0xFFFFFF) }.getOrDefault(fallback)
    }

    fun parseSound(name: String?): Sound? {
        if (name.isNullOrBlank()) return null
        val dotted = NamespacedKey.minecraft(name.trim().lowercase().replace('_', '.'))
        Registry.SOUNDS.get(dotted)?.let { return it }
        return Registry.SOUNDS.get(NamespacedKey.minecraft(name.trim().lowercase()))
    }

    fun parseParticle(name: String?): Particle? {
        if (name.isNullOrBlank()) return null
        return runCatching { Particle.valueOf(name.trim().uppercase()) }.getOrNull()
    }

    fun parsePotionEffect(name: String): PotionEffectType? {
        val key = NamespacedKey.minecraft(name.trim().lowercase())
        return Registry.POTION_EFFECT_TYPE.get(key)
    }

    private fun loadControlWards(sec: ConfigurationSection?) {
        wardMaxPerPlayer = (sec?.getInt("max-wards-per-player", 2) ?: 2).coerceAtLeast(1)
        wardMaxTotal = (sec?.getInt("max-total-wards", 40) ?: 40).coerceAtLeast(1)
        wardPlantCooldownSeconds = (sec?.getInt("plant-cooldown-seconds", 60) ?: 60).coerceAtLeast(0)
        wardLifetimeSeconds = (sec?.getInt("lifetime-seconds", 600) ?: 600).coerceAtLeast(10)
        wardRadius = (sec?.getDouble("radius", 14.0) ?: 14.0).coerceAtLeast(2.0)
        wardTickIntervalTicks = (sec?.getLong("tick-interval-ticks", 20L) ?: 20L).coerceAtLeast(5L)
        wardCaptureSeconds = (sec?.getInt("capture-seconds", 8) ?: 8).coerceAtLeast(1)
        wardCaptureMode = WardCaptureMode.parse(sec?.getString("capture-mode", "FLIP") ?: "FLIP")
        wardCrystalBlock = parseMaterial(sec?.getString("crystal-block"), Material.BEACON)
        wardLabelOffsetY = sec?.getDouble("label-offset-y", 2.1) ?: 2.1
        wardLabelFormat = sec?.getString("label-format", "&b%owner%'s Control Ward &7[%capture%%]")
            ?: "&b%owner%'s Control Ward &7[%capture%%]"
        wardAllyGlowColor = parseColor(sec?.getString("ally-glow-color"), Color.fromRGB(0x38BDF8))
        wardContestedGlowColor = parseColor(sec?.getString("contested-glow-color"), Color.fromRGB(0xF97316))
        wardParticleName = sec?.getString("particle", "END_ROD") ?: "END_ROD"

        val buffs = sec?.getMapList("ally-buffs").orEmpty().mapNotNull { m ->
            val effect = m["effect"]?.toString() ?: return@mapNotNull null
            val amp = (m["amplifier"] as? Number)?.toInt() ?: 0
            val dur = (m["duration-ticks"] as? Number)?.toInt() ?: 60
            WardBuffSpec(effect, amp.coerceAtLeast(0), dur.coerceAtLeast(20))
        }
        wardAllyBuffs = buffs
    }

    private fun loadDeathEcho(sec: ConfigurationSection?) {
        echoXpCapturePercent = (sec?.getDouble("xp-capture-percent", 0.50) ?: 0.50).coerceIn(0.0, 1.0)
        echoCaptureLoot = sec?.getBoolean("capture-loot", false) ?: false
        echoLifetimeSeconds = (sec?.getInt("lifetime-seconds", 600) ?: 600).coerceAtLeast(15)
        echoReclaimRadius = (sec?.getDouble("reclaim-radius", 3.0) ?: 3.0).coerceAtLeast(1.0)
        echoAllowRivalContest = sec?.getBoolean("allow-rival-contest", true) ?: true
        echoRivalGraceSeconds = (sec?.getInt("rival-grace-seconds", 60) ?: 60).coerceAtLeast(0)
        echoCrystalBlock = parseMaterial(sec?.getString("crystal-block"), Material.AMETHYST_CLUSTER)
        echoGlowColor = parseColor(sec?.getString("glow-color"), Color.fromRGB(0xC084FC))
        echoLabelOffsetY = sec?.getDouble("label-offset-y", 1.8) ?: 1.8
        echoLabelFormat = sec?.getString("label-format", "&dDeath Echo: %owner% &7(%xp% XP, %items% items)")
            ?: "&dDeath Echo: %owner% &7(%xp% XP, %items% items)"
        echoParticleName = sec?.getString("particle", "SOUL_FIRE_FLAME") ?: "SOUL_FIRE_FLAME"
        echoReclaimSoundName = sec?.getString("reclaim-sound", "ENTITY_PLAYER_LEVELUP") ?: "ENTITY_PLAYER_LEVELUP"
    }

    private fun loadPvpAura(sec: ConfigurationSection?) {
        auraStartingPoints = (sec?.getInt("starting-aura", 100) ?: 100).coerceAtLeast(0)
        auraKillGain = (sec?.getInt("kill-gain", 25) ?: 25).coerceAtLeast(0)
        auraDeathLoss = (sec?.getInt("death-loss", 15) ?: 15).coerceAtLeast(0)
        auraMinPoints = (sec?.getInt("min-aura", 0) ?: 0).coerceAtLeast(0)
        auraEliminationBonus = (sec?.getInt("elimination-bonus-aura", 15) ?: 15).coerceAtLeast(0)
        auraAntiFarmCooldownSeconds = (sec?.getInt("anti-farm-cooldown-seconds", 120) ?: 120).coerceAtLeast(0)
        auraAdminBoostAmount = (sec?.getInt("admin-boost-amount", 150) ?: 150).coerceAtLeast(1)

        val tiers = mutableListOf<AuraTierDefinition>()
        val tiersSec = sec?.getConfigurationSection("tiers")
        if (tiersSec != null) {
            for (id in tiersSec.getKeys(false)) {
                val t = tiersSec.getConfigurationSection(id) ?: continue
                tiers.add(
                    AuraTierDefinition(
                        id = id.lowercase(),
                        displayName = t.getString("display-name", id) ?: id,
                        color = t.getString("color", "&7") ?: "&7",
                        icon = parseMaterial(t.getString("icon"), Material.IRON_SWORD),
                        minAura = t.getInt("min-aura", 0).coerceAtLeast(0),
                        maxHealthBonus = t.getDouble("max-health-bonus", 0.0),
                        damageBonus = t.getDouble("damage-bonus", 0.0),
                        killBonusGold = t.getDouble("kill-bonus-gold", 0.0)
                    )
                )
            }
        }
        orderedAuraTiers = if (tiers.isEmpty()) {
            listOf(AuraTierDefinition("novice", "Novice", "&7", Material.WOODEN_SWORD, 0, 0.0, 0.0, 0.0))
        } else {
            tiers.sortedBy { it.minAura }
        }

        val milestones = mutableListOf<AuraMilestoneDefinition>()
        val msSec = sec?.getConfigurationSection("milestones")
        if (msSec != null) {
            for (id in msSec.getKeys(false)) {
                val m = msSec.getConfigurationSection(id) ?: continue
                milestones.add(
                    AuraMilestoneDefinition(
                        id = id.lowercase(),
                        auraThreshold = m.getInt("aura-threshold", 150).coerceAtLeast(1),
                        displayName = m.getString("display-name", id) ?: id,
                        broadcastMessage = m.getString("broadcast-message", "") ?: "",
                        rewardCommands = m.getStringList("reward-commands")
                    )
                )
            }
        }
        auraMilestones = milestones.sortedBy { it.auraThreshold }
    }

    private fun loadBossContribution(sec: ConfigurationSection?) {
        val rawTypes = sec?.getStringList("tracked-entity-types").orEmpty()
        val parsedTypes = rawTypes.mapNotNull { raw ->
            runCatching { EntityType.valueOf(raw.trim().uppercase()) }.getOrNull()
        }.toSet()
        bossTrackedTypes = if (parsedTypes.isEmpty()) {
            setOf(EntityType.WITHER, EntityType.ENDER_DRAGON, EntityType.WARDEN, EntityType.ELDER_GUARDIAN)
        } else {
            parsedTypes
        }
        bossMinMaxHealth = (sec?.getDouble("min-boss-max-health", 80.0) ?: 80.0).coerceAtLeast(20.0)
        bossBarRadius = (sec?.getDouble("bossbar-radius", 64.0) ?: 64.0).coerceAtLeast(8.0)
        bossBarColor = runCatching {
            BossBar.Color.valueOf((sec?.getString("bossbar-color", "RED") ?: "RED").uppercase())
        }.getOrDefault(BossBar.Color.RED)
        bossBarTitle = sec?.getString("bossbar-title", "&c%boss% &7| &f%leaderboard%")
            ?: "&c%boss% &7| &f%leaderboard%"

        val tiers = mutableListOf<BossRewardTierDefinition>()
        val tSec = sec?.getConfigurationSection("reward-tiers")
        if (tSec != null) {
            for (id in tSec.getKeys(false)) {
                val e = tSec.getConfigurationSection(id) ?: continue
                tiers.add(
                    BossRewardTierDefinition(
                        id = id.lowercase(),
                        displayName = e.getString("display-name", id) ?: id,
                        minPercent = e.getDouble("min-percent", 0.01).coerceIn(0.0, 1.0),
                        xpReward = e.getInt("xp-reward", 50).coerceAtLeast(0),
                        commands = e.getStringList("commands")
                    )
                )
            }
        }
        bossRewardTiers = tiers.sortedByDescending { it.minPercent }
    }

    private fun loadGui(sec: ConfigurationSection?) {
        fillerMaterial = parseMaterial(sec?.getString("filler-material"), Material.GRAY_STAINED_GLASS_PANE)
        stateEnabledText = sec?.getString("state-enabled", "&aENABLED") ?: "&aENABLED"
        stateDisabledText = sec?.getString("state-disabled", "&cDISABLED") ?: "&cDISABLED"

        val hub = sec?.getConfigurationSection("hub")
        hubTitle = hub?.getString("title", "&8OmniWarfront - Conquest Hub") ?: "&8OmniWarfront - Conquest Hub"
        hubSize = sanitizeSize(hub?.getInt("size", 27) ?: 27)
        val hb = hub?.getConfigurationSection("buttons")
        hubAuraButton = readButton(hb?.getConfigurationSection("aura"), 10, Material.NETHERITE_SWORD, "&cPvP Aura & Milestones")
        hubWardButton = readButton(hb?.getConfigurationSection("wards"), 12, Material.BEACON, "&bActive Control Wards")
        hubEchoButton = readButton(hb?.getConfigurationSection("echoes"), 14, Material.AMETHYST_SHARD, "&dDeath Echo Recovery")
        hubBossButton = readButton(hb?.getConfigurationSection("bosses"), 16, Material.DRAGON_HEAD, "&6Boss Contribution Stats")
        hubAdminButton = readButton(hb?.getConfigurationSection("admin-shortcut"), 22, Material.COMPARATOR, "&dAdmin Controls")
        hubCloseButton = readButton(hb?.getConfigurationSection("close"), 26, Material.BARRIER, "&cClose")

        val am = sec?.getConfigurationSection("aura-menu")
        auraMenuTitle = am?.getString("title", "&8PvP Aura Tiers & Milestones") ?: "&8PvP Aura Tiers & Milestones"
        auraMenuSize = sanitizeSize(am?.getInt("size", 27) ?: 27)
        auraMenuTierSlots = am?.getIntegerList("tier-slots")?.takeIf { it.isNotEmpty() } ?: listOf(10, 12, 14, 16)
        auraMenuBackSlot = am?.getInt("back-slot", 22) ?: 22
        auraMenuTierLore = am?.getStringList("tier-lore").orEmpty()
        auraStatusCurrent = am?.getString("status-current", "&aCURRENT TIER") ?: "&aCURRENT TIER"
        auraStatusUnlocked = am?.getString("status-unlocked", "&eREACHED") ?: "&eREACHED"
        auraStatusLocked = am?.getString("status-locked", "&cLOCKED") ?: "&cLOCKED"

        val wm = sec?.getConfigurationSection("ward-menu")
        wardMenuTitle = wm?.getString("title", "&8Active Control Wards") ?: "&8Active Control Wards"
        wardMenuSize = sanitizeSize(wm?.getInt("size", 36) ?: 36)
        wardMenuSlots = wm?.getIntegerList("content-slots")?.takeIf { it.isNotEmpty() } ?: listOf(10, 11, 12, 13, 14, 15, 16)
        wardPlantButton = readButton(wm?.getConfigurationSection("plant-button"), 29, Material.BEACON, "&bPlant Control Ward Here")
        wardMenuBackSlot = wm?.getInt("back-slot", 31) ?: 31
        wardMenuEntryLore = wm?.getStringList("ward-lore").orEmpty()

        val em = sec?.getConfigurationSection("echo-menu")
        echoMenuTitle = em?.getString("title", "&8Death Echo Recovery Tracker") ?: "&8Death Echo Recovery Tracker"
        echoMenuSize = sanitizeSize(em?.getInt("size", 27) ?: 27)
        echoMenuSlots = em?.getIntegerList("content-slots")?.takeIf { it.isNotEmpty() } ?: listOf(10, 11, 12, 13, 14, 15, 16)
        echoMenuBackSlot = em?.getInt("back-slot", 22) ?: 22
        echoMenuEntryLore = em?.getStringList("echo-lore").orEmpty()

        val bm = sec?.getConfigurationSection("boss-menu")
        bossMenuTitle = bm?.getString("title", "&8Boss Contribution Tiers") ?: "&8Boss Contribution Tiers"
        bossMenuSize = sanitizeSize(bm?.getInt("size", 27) ?: 27)
        bossMenuTierSlots = bm?.getIntegerList("tier-slots")?.takeIf { it.isNotEmpty() } ?: listOf(10, 12, 14, 16)
        bossSummaryButton = GuiButtonSpec(
            slot = bm?.getInt("summary-slot", 4) ?: 4,
            material = parseMaterial(bm?.getString("summary-material"), Material.NETHER_STAR),
            name = bm?.getString("summary-name", "&6Your Boss Record") ?: "&6Your Boss Record",
            lore = bm?.getStringList("summary-lore").orEmpty()
        )
        bossMenuBackSlot = bm?.getInt("back-slot", 22) ?: 22
        bossMenuTierLore = bm?.getStringList("tier-lore").orEmpty()

        val admin = sec?.getConfigurationSection("admin")
        adminGuiTitle = admin?.getString("title", "&8OmniWarfront - Admin Controls") ?: "&8OmniWarfront - Admin Controls"
        adminGuiSize = sanitizeSize(admin?.getInt("size", 36) ?: 36)
        val modMap = LinkedHashMap<String, AdminModuleToggleSpec>()
        val modSec = admin?.getConfigurationSection("modules")
        if (modSec != null) {
            for (key in modSec.getKeys(false)) {
                val m = modSec.getConfigurationSection(key) ?: continue
                modMap[key.lowercase()] = AdminModuleToggleSpec(
                    moduleKey = key.lowercase(),
                    slot = m.getInt("slot", 10),
                    enabledMaterial = parseMaterial(m.getString("enabled-material"), Material.LIME_DYE),
                    disabledMaterial = parseMaterial(m.getString("disabled-material"), Material.GRAY_DYE),
                    name = m.getString("name", key) ?: key,
                    lore = m.getStringList("lore")
                )
            }
        }
        adminModuleButtons = modMap

        val ab = admin?.getConfigurationSection("buttons")
        adminShowcaseWardButton = readButton(ab?.getConfigurationSection("showcase-ward"), 20, Material.BEACON, "&bPlant Showcase Control Ward")
        adminShowcaseEchoButton = readButton(ab?.getConfigurationSection("showcase-echo"), 21, Material.AMETHYST_CLUSTER, "&dSpawn Test Death Echo")
        adminBoostAuraButton = readButton(ab?.getConfigurationSection("boost-aura"), 22, Material.BLAZE_POWDER, "&cBoost Aura Tier")
        adminReloadButton = readButton(ab?.getConfigurationSection("reload"), 24, Material.REPEATER, "&eReload Configuration")
        adminBackButton = readButton(ab?.getConfigurationSection("back"), 31, Material.ARROW, "&fBack to Hub")
    }

    private fun loadMessages(sec: ConfigurationSection?) {
        val map = mutableMapOf<String, String>()
        if (sec != null) {
            for (key in sec.getKeys(false)) map[key] = sec.getString(key) ?: ""
        }
        messages = map
    }

    private fun readButton(sec: ConfigurationSection?, defSlot: Int, defMat: Material, defName: String): GuiButtonSpec =
        GuiButtonSpec(
            slot = sec?.getInt("slot", defSlot) ?: defSlot,
            material = parseMaterial(sec?.getString("material"), defMat),
            name = sec?.getString("name", defName) ?: defName,
            lore = sec?.getStringList("lore").orEmpty()
        )

    private fun sanitizeSize(raw: Int): Int {
        val clamped = raw.coerceIn(9, 54)
        return ((clamped + 8) / 9) * 9
    }

    private fun defaultButton(slot: Int, mat: Material, name: String) = GuiButtonSpec(slot, mat, name, emptyList())
}
