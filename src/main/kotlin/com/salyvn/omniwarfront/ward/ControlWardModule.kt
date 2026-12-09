package com.salyvn.omniwarfront.ward

import com.salyvn.omniwarfront.config.WardCaptureMode
import com.salyvn.omniwarfront.config.WarfrontConfig
import com.salyvn.omniwarfront.util.TextUtil
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.NamespacedKey
import org.bukkit.entity.BlockDisplay
import org.bukkit.entity.Display
import org.bukkit.entity.Player
import org.bukkit.entity.TextDisplay
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.potion.PotionEffect
import org.bukkit.util.Transformation
import org.joml.Quaternionf
import org.joml.Vector3f
import java.lang.ref.WeakReference
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

class ControlWard(
    val id: UUID,
    @Volatile var ownerUuid: UUID,
    @Volatile var ownerName: String,
    @Volatile var teamName: String?,
    val location: Location,
    val createdAt: Long,
    @Volatile var expiresAt: Long,
    @Volatile var captureProgress: Double = 0.0,
    @Volatile var crystalDisplay: WeakReference<BlockDisplay>? = null,
    @Volatile var labelDisplay: WeakReference<TextDisplay>? = null
)

class ControlWardModule(
    private val plugin: JavaPlugin,
    private val config: WarfrontConfig
) {

    private val wards = ConcurrentHashMap<UUID, ControlWard>()
    private val plantCooldowns = ConcurrentHashMap<UUID, Long>()
    private val markerKey = NamespacedKey(plugin, "control_ward_display")
    private var tickTask: ScheduledTask? = null

    fun start() {
        val interval = config.wardTickIntervalTicks.coerceAtLeast(5L)
        tickTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(
            plugin,
            { _ -> dispatchTick() },
            interval,
            interval
        )
    }

    fun shutdown() {
        tickTask?.cancel()
        tickTask = null
        removeAll()
    }

    fun allWards(): List<ControlWard> = wards.values.sortedByDescending { it.createdAt }

    fun countOf(uuid: UUID): Int = wards.values.count { it.ownerUuid == uuid }

    fun activeCount(): Int = wards.size

    fun plantWard(player: Player, targetLocation: Location? = null, bypassLimits: Boolean = false): Boolean {
        if (!config.controlWardsEnabled) {
            player.sendMessage(TextUtil.colorize(config.prefix() + config.message("module-disabled").replace("%module%", "control-wards")))
            return false
        }
        val now = System.currentTimeMillis()
        if (!bypassLimits && !player.hasPermission("omniwarfront.admin")) {
            val readyAt = plantCooldowns[player.uniqueId] ?: 0L
            if (now < readyAt) {
                val secs = ((readyAt - now) / 1000L + 1L).coerceAtLeast(1L)
                val msg = config.prefix() + config.message("ward-cooldown").replace("%seconds%", secs.toString())
                player.sendMessage(TextUtil.colorize(msg))
                return false
            }
            if (countOf(player.uniqueId) >= config.wardMaxPerPlayer) {
                val msg = config.prefix() + config.message("ward-limit-player").replace("%max%", config.wardMaxPerPlayer.toString())
                player.sendMessage(TextUtil.colorize(msg))
                return false
            }
            if (wards.size >= config.wardMaxTotal) {
                val msg = config.prefix() + config.message("ward-limit-server").replace("%max%", config.wardMaxTotal.toString())
                player.sendMessage(TextUtil.colorize(msg))
                return false
            }
        }

        val rawLoc = targetLocation ?: player.location
        val center = rawLoc.block.location.add(0.5, 0.0, 0.5)
        val teamName = player.scoreboard.getEntryTeam(player.name)?.name
        val ward = ControlWard(
            id = UUID.randomUUID(),
            ownerUuid = player.uniqueId,
            ownerName = player.name,
            teamName = teamName,
            location = center,
            createdAt = now,
            expiresAt = now + config.wardLifetimeSeconds * 1000L
        )
        wards[ward.id] = ward
        if (!bypassLimits) {
            plantCooldowns[player.uniqueId] = now + config.wardPlantCooldownSeconds * 1000L
        }
        spawnDisplays(ward)

        val msg = config.prefix() + config.message("ward-planted")
            .replace("%x%", center.blockX.toString())
            .replace("%y%", center.blockY.toString())
            .replace("%z%", center.blockZ.toString())
        player.sendMessage(TextUtil.colorize(msg))
        return true
    }

    fun plantShowcaseInFront(player: Player) {
        player.scheduler.run(plugin, { _ ->
            if (!player.isOnline) return@run
            val dir = player.location.direction.setY(0.0)
            val offset = if (dir.lengthSquared() < 1e-4) player.location.direction else dir.normalize()
            val front = player.location.clone().add(offset.multiply(2.5))
            plantWard(player, front, bypassLimits = true)
        }, null)
    }

    fun removeWard(wardId: UUID) {
        val ward = wards.remove(wardId) ?: return
        removeDisplay(ward.crystalDisplay?.get())
        removeDisplay(ward.labelDisplay?.get())
    }

    fun removeAll() {
        for (id in wards.keys.toList()) removeWard(id)
    }

    fun sweepOrphans() {
        for (world in Bukkit.getWorlds()) {
            for (chunk in world.loadedChunks) {
                val cx = chunk.x
                val cz = chunk.z
                Bukkit.getRegionScheduler().execute(plugin, world, cx, cz) {
                    if (!world.isChunkLoaded(cx, cz)) return@execute
                    for (entity in world.getChunkAt(cx, cz).entities) {
                        if (entity is Display && entity.persistentDataContainer.has(markerKey, PersistentDataType.BYTE)) {
                            if (entity.isValid) entity.remove()
                        }
                    }
                }
            }
        }
    }

    private fun dispatchTick() {
        if (!config.controlWardsEnabled || wards.isEmpty()) return
        val now = System.currentTimeMillis()
        for (ward in wards.values) {
            val world = ward.location.world
            if (world == null || now >= ward.expiresAt) {
                removeWard(ward.id)
                val owner = Bukkit.getPlayer(ward.ownerUuid)
                if (owner != null && owner.isOnline) {
                    owner.scheduler.run(plugin, { _ ->
                        val msg = config.prefix() + config.message("ward-expired")
                            .replace("%x%", ward.location.blockX.toString())
                            .replace("%y%", ward.location.blockY.toString())
                            .replace("%z%", ward.location.blockZ.toString())
                        owner.sendMessage(TextUtil.colorize(msg))
                    }, null)
                }
                continue
            }
            val cx = ward.location.blockX shr 4
            val cz = ward.location.blockZ shr 4
            Bukkit.getRegionScheduler().execute(plugin, world, cx, cz) {
                if (!wards.containsKey(ward.id)) return@execute
                tickWardOnRegion(ward)
            }
        }
    }

    private fun tickWardOnRegion(ward: ControlWard) {
        val world = ward.location.world ?: return
        val radius = config.wardRadius
        val nearby = world.getNearbyPlayers(ward.location, radius)

        var contestingEnemy: Player? = null
        for (p in nearby) {
            if (p.isDead || p.gameMode.name == "SPECTATOR") continue
            if (isAlly(ward, p)) {
                applyAllyBuffs(p)
            } else if (contestingEnemy == null) {
                contestingEnemy = p
            }
        }

        val stepSeconds = config.wardTickIntervalTicks / 20.0
        val nextProgress = advanceCaptureProgress(
            current = ward.captureProgress,
            contested = contestingEnemy != null,
            stepSeconds = stepSeconds,
            captureSeconds = config.wardCaptureSeconds.toDouble()
        )
        ward.captureProgress = nextProgress

        val particle = config.parseParticle(config.wardParticleName)
        if (particle != null) {
            world.spawnParticle(particle, ward.location.clone().add(0.0, 1.1, 0.0), 6, 0.35, 0.4, 0.35, 0.01)
        }

        if (contestingEnemy != null && nextProgress >= 1.0) {
            completeCapture(ward, contestingEnemy)
            return
        }

        updateVisualState(ward, contestingEnemy != null)
    }

    private fun completeCapture(ward: ControlWard, captor: Player) {
        val oldOwner = Bukkit.getPlayer(ward.ownerUuid)
        when (config.wardCaptureMode) {
            WardCaptureMode.FLIP -> {
                ward.ownerUuid = captor.uniqueId
                ward.ownerName = captor.name
                ward.teamName = captor.scoreboard.getEntryTeam(captor.name)?.name
                ward.captureProgress = 0.0
                ward.expiresAt = System.currentTimeMillis() + config.wardLifetimeSeconds * 1000L
                updateVisualState(ward, contested = false)

                val msg = config.prefix() + config.message("ward-flipped").replace("%captor%", captor.name)
                captor.sendMessage(TextUtil.colorize(msg))
                if (oldOwner != null && oldOwner.isOnline && oldOwner.uniqueId != captor.uniqueId) {
                    oldOwner.scheduler.run(plugin, { _ -> oldOwner.sendMessage(TextUtil.colorize(msg)) }, null)
                }
            }
            WardCaptureMode.DESTROY -> {
                removeWard(ward.id)
                val msg = config.prefix() + config.message("ward-destroyed").replace("%captor%", captor.name)
                captor.sendMessage(TextUtil.colorize(msg))
                if (oldOwner != null && oldOwner.isOnline && oldOwner.uniqueId != captor.uniqueId) {
                    oldOwner.scheduler.run(plugin, { _ -> oldOwner.sendMessage(TextUtil.colorize(msg)) }, null)
                }
            }
        }
    }

    private fun isAlly(ward: ControlWard, player: Player): Boolean {
        if (player.uniqueId == ward.ownerUuid) return true
        val wardTeam = ward.teamName ?: return false
        val playerTeam = player.scoreboard.getEntryTeam(player.name)?.name ?: return false
        return wardTeam == playerTeam
    }

    private fun applyAllyBuffs(player: Player) {
        val specs = config.wardAllyBuffs
        if (specs.isEmpty()) return
        player.scheduler.run(plugin, { _ ->
            if (!player.isOnline || player.isDead) return@run
            for (spec in specs) {
                val type = config.parsePotionEffect(spec.effectName) ?: continue
                player.addPotionEffect(PotionEffect(type, spec.durationTicks, spec.amplifier, true, false, true))
            }
        }, null)
    }

    private fun spawnDisplays(ward: ControlWard) {
        val world = ward.location.world ?: return
        val cx = ward.location.blockX shr 4
        val cz = ward.location.blockZ shr 4
        Bukkit.getRegionScheduler().execute(plugin, world, cx, cz) {
            if (!wards.containsKey(ward.id)) return@execute
            val crystalBase = ward.location.clone().add(-0.35, 0.15, -0.35)
            val blockDisplay = world.spawn(crystalBase, BlockDisplay::class.java) { d ->
                d.block = config.wardCrystalBlock.createBlockData()
                d.isGlowing = true
                d.glowColorOverride = config.wardAllyGlowColor
                d.brightness = Display.Brightness(15, 15)
                d.viewRange = 1.6f
                d.transformation = Transformation(
                    Vector3f(0f, 0f, 0f),
                    Quaternionf(),
                    Vector3f(0.7f, 1.15f, 0.7f),
                    Quaternionf()
                )
                d.persistentDataContainer.set(markerKey, PersistentDataType.BYTE, 1)
            }
            ward.crystalDisplay = WeakReference(blockDisplay)

            val labelLoc = ward.location.clone().add(0.0, config.wardLabelOffsetY, 0.0)
            val textDisplay = world.spawn(labelLoc, TextDisplay::class.java) { t ->
                t.text(TextUtil.colorize(formatLabel(ward)))
                t.billboard = Display.Billboard.CENTER
                t.brightness = Display.Brightness(15, 15)
                t.isSeeThrough = false
                t.viewRange = 1.6f
                t.persistentDataContainer.set(markerKey, PersistentDataType.BYTE, 1)
            }
            ward.labelDisplay = WeakReference(textDisplay)
        }
    }

    private fun updateVisualState(ward: ControlWard, contested: Boolean) {
        val crystal = ward.crystalDisplay?.get()
        if (crystal != null && crystal.isValid) {
            crystal.glowColorOverride = if (contested) config.wardContestedGlowColor else config.wardAllyGlowColor
        }
        val label = ward.labelDisplay?.get()
        if (label != null && label.isValid) {
            label.text(TextUtil.colorize(formatLabel(ward)))
        }
    }

    private fun formatLabel(ward: ControlWard): String {
        val pct = (ward.captureProgress * 100.0).roundToInt().coerceIn(0, 100)
        return config.wardLabelFormat
            .replace("%owner%", ward.ownerName)
            .replace("%capture%", pct.toString())
    }

    private fun removeDisplay(display: Display?) {
        if (display == null) return
        display.scheduler.run(plugin, { _ ->
            if (display.isValid) display.remove()
        }, null)
    }

    companion object {
        fun advanceCaptureProgress(
            current: Double,
            contested: Boolean,
            stepSeconds: Double,
            captureSeconds: Double
        ): Double {
            if (captureSeconds <= 0.0) return if (contested) 1.0 else 0.0
            val delta = stepSeconds / captureSeconds
            return if (contested) {
                (current + delta).coerceIn(0.0, 1.0)
            } else {
                (current - delta * 0.5).coerceIn(0.0, 1.0)
            }
        }
    }
}
