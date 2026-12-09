package com.salyvn.omniwarfront.store

import com.salyvn.omniwarfront.config.WarfrontConfig
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class WarfrontPlayerProfile(
    @Volatile var aura: Int,
    @Volatile var kills: Int = 0,
    @Volatile var deaths: Int = 0,
    @Volatile var bossKills: Int = 0,
    @Volatile var topFinishes: Int = 0,
    @Volatile var totalBossDamage: Double = 0.0
) {
    val claimedMilestones: MutableSet<String> = ConcurrentHashMap.newKeySet()
}

class WarfrontPlayerStore(
    private val plugin: JavaPlugin,
    private val config: WarfrontConfig
) {

    private val cache = ConcurrentHashMap<UUID, WarfrontPlayerProfile>()
    private val dirty = ConcurrentHashMap.newKeySet<UUID>()
    private val saveLocks = ConcurrentHashMap<UUID, Any>()
    private val dir = File(plugin.dataFolder, "playerdata").apply { mkdirs() }

    fun get(uuid: UUID): WarfrontPlayerProfile = cache.computeIfAbsent(uuid) { load(it) }

    fun markDirty(uuid: UUID) {
        dirty.add(uuid)
    }

    fun save(uuid: UUID) {
        val profile = cache[uuid] ?: return
        synchronized(saveLocks.computeIfAbsent(uuid) { Any() }) {
            val yml = YamlConfiguration()
            yml.set("aura.points", profile.aura)
            yml.set("aura.kills", profile.kills)
            yml.set("aura.deaths", profile.deaths)
            yml.set("aura.claimed-milestones", profile.claimedMilestones.sorted())
            yml.set("boss.kills", profile.bossKills)
            yml.set("boss.top-finishes", profile.topFinishes)
            yml.set("boss.total-damage", profile.totalBossDamage)
            runCatching { atomicWrite(yml, fileFor(uuid)) }
                .onFailure { plugin.logger.warning("Failed to save OmniWarfront data for $uuid: ${it.message}") }
        }
    }

    fun saveAll() {
        val targets = if (dirty.isEmpty()) cache.keys.toList() else dirty.toList()
        for (uuid in targets) {
            save(uuid)
            dirty.remove(uuid)
        }
    }

    fun saveAndUnload(uuid: UUID) {
        if (dirty.remove(uuid) || cache.containsKey(uuid)) {
            save(uuid)
        }
        cache.remove(uuid)
    }

    private fun fileFor(uuid: UUID): File = File(dir, "$uuid.yml")

    private fun load(uuid: UUID): WarfrontPlayerProfile {
        val file = fileFor(uuid)
        if (!file.exists()) return WarfrontPlayerProfile(aura = config.auraStartingPoints)
        val yml = YamlConfiguration.loadConfiguration(file)
        val profile = WarfrontPlayerProfile(
            aura = yml.getInt("aura.points", config.auraStartingPoints).coerceAtLeast(config.auraMinPoints),
            kills = yml.getInt("aura.kills", 0).coerceAtLeast(0),
            deaths = yml.getInt("aura.deaths", 0).coerceAtLeast(0),
            bossKills = yml.getInt("boss.kills", 0).coerceAtLeast(0),
            topFinishes = yml.getInt("boss.top-finishes", 0).coerceAtLeast(0),
            totalBossDamage = yml.getDouble("boss.total-damage", 0.0).coerceAtLeast(0.0)
        )
        profile.claimedMilestones.addAll(yml.getStringList("aura.claimed-milestones").map { it.lowercase() })
        return profile
    }

    private fun atomicWrite(yml: YamlConfiguration, file: File) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        yml.save(tmp)
        try {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
