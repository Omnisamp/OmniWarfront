package com.salyvn.omniwarfront.echo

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
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.util.Transformation
import org.joml.Quaternionf
import org.joml.Vector3f
import java.lang.ref.WeakReference
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

class DeathEcho(
    val id: UUID,
    val ownerUuid: UUID,
    val ownerName: String,
    val location: Location,
    val xp: Int,
    val items: List<ItemStack>,
    val createdAt: Long,
    val expiresAt: Long,
    val claimed: AtomicBoolean = AtomicBoolean(false),
    @Volatile var crystalDisplay: WeakReference<BlockDisplay>? = null,
    @Volatile var labelDisplay: WeakReference<TextDisplay>? = null
)

class DeathEchoModule(
    private val plugin: JavaPlugin,
    private val config: WarfrontConfig
) : Listener {

    private val echoes = ConcurrentHashMap<UUID, DeathEcho>()
    private val graceNotifyCooldown = ConcurrentHashMap<String, Long>()
    private val markerKey = NamespacedKey(plugin, "death_echo_display")
    private var tickTask: ScheduledTask? = null

    fun start() {
        tickTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(
            plugin,
            { _ -> dispatchTick() },
            20L,
            20L
        )
    }

    fun shutdown() {
        tickTask?.cancel()
        tickTask = null
        removeAll()
    }

    fun allEchoes(): List<DeathEcho> = echoes.values.sortedByDescending { it.createdAt }

    fun countOf(uuid: UUID): Int = echoes.values.count { it.ownerUuid == uuid }

    fun activeCount(): Int = echoes.size

    fun spawnEcho(owner: Player, location: Location, xp: Int, items: List<ItemStack>): DeathEcho {
        val now = System.currentTimeMillis()
        val echo = DeathEcho(
            id = UUID.randomUUID(),
            ownerUuid = owner.uniqueId,
            ownerName = owner.name,
            location = location.clone(),
            xp = xp.coerceAtLeast(0),
            items = items.map { it.clone() },
            createdAt = now,
            expiresAt = now + config.echoLifetimeSeconds * 1000L
        )
        echoes[echo.id] = echo
        spawnDisplays(echo)

        val msg = config.prefix() + config.message("echo-created")
            .replace("%x%", location.blockX.toString())
            .replace("%y%", location.blockY.toString())
            .replace("%z%", location.blockZ.toString())
            .replace("%xp%", echo.xp.toString())
        owner.sendMessage(TextUtil.colorize(msg))
        return echo
    }

    fun spawnTestEchoInFront(player: Player) {
        if (!config.deathEchoEnabled) {
            player.sendMessage(TextUtil.colorize(config.prefix() + config.message("module-disabled").replace("%module%", "death-echo")))
            return
        }
        player.scheduler.run(plugin, { _ ->
            if (!player.isOnline) return@run
            val dir = player.location.direction.setY(0.0)
            val offset = if (dir.lengthSquared() < 1e-4) player.location.direction else dir.normalize()
            val front = player.location.clone().add(offset.multiply(2.5))
            spawnEcho(player, front, xp = 120, items = emptyList())
        }, null)
    }

    fun removeEcho(echoId: UUID) {
        val echo = echoes.remove(echoId) ?: return
        removeDisplay(echo.crystalDisplay?.get())
        removeDisplay(echo.labelDisplay?.get())
    }

    fun removeAll() {
        for (id in echoes.keys.toList()) removeEcho(id)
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

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onPlayerDeath(event: PlayerDeathEvent) {
        if (!config.deathEchoEnabled) return
        val player = event.entity
        val totalXp = player.totalExperience.coerceAtLeast(0)
        val capturedXp = calculateCapturedXp(totalXp, config.echoXpCapturePercent)
        val capturedItems = if (config.echoCaptureLoot && !event.keepInventory && event.drops.isNotEmpty()) {
            val copy = event.drops.map { it.clone() }
            event.drops.clear()
            copy
        } else {
            emptyList()
        }
        if (capturedXp <= 0 && capturedItems.isEmpty()) return

        if (capturedXp > 0 && !event.keepLevel) {
            event.droppedExp = (event.droppedExp - capturedXp).coerceAtLeast(0)
        }
        spawnEcho(player, player.location, capturedXp, capturedItems)
    }

    private fun dispatchTick() {
        if (!config.deathEchoEnabled || echoes.isEmpty()) return
        val now = System.currentTimeMillis()
        for (echo in echoes.values) {
            val world = echo.location.world
            if (world == null || now >= echo.expiresAt) {
                removeEcho(echo.id)
                continue
            }
            val cx = echo.location.blockX shr 4
            val cz = echo.location.blockZ shr 4
            Bukkit.getRegionScheduler().execute(plugin, world, cx, cz) {
                if (!echoes.containsKey(echo.id)) return@execute
                tickEchoOnRegion(echo, now)
            }
        }
    }

    private fun tickEchoOnRegion(echo: DeathEcho, now: Long) {
        val world = echo.location.world ?: return
        val particle = config.parseParticle(config.echoParticleName)
        if (particle != null) {
            world.spawnParticle(particle, echo.location.clone().add(0.0, 0.8, 0.0), 5, 0.25, 0.35, 0.25, 0.01)
        }

        val nearby = world.getNearbyPlayers(echo.location, config.echoReclaimRadius)
        for (player in nearby) {
            if (player.isDead || player.gameMode.name == "SPECTATOR") continue
            val isOwner = player.uniqueId == echo.ownerUuid
            if (!isOwner) {
                if (!config.echoAllowRivalContest) continue
                val remainingGrace = rivalGraceRemainingSeconds(echo.createdAt, now, config.echoRivalGraceSeconds)
                if (remainingGrace > 0L) {
                    val notifyKey = "${player.uniqueId}:${echo.id}"
                    val lastNotified = graceNotifyCooldown[notifyKey] ?: 0L
                    if (now - lastNotified >= 3000L) {
                        graceNotifyCooldown[notifyKey] = now
                        val msg = config.prefix() + config.message("echo-grace").replace("%seconds%", remainingGrace.toString())
                        player.sendMessage(TextUtil.colorize(msg))
                    }
                    continue
                }
            }
            if (echo.claimed.compareAndSet(false, true)) {
                claimEcho(echo, player, isOwner)
                return
            }
        }
    }

    private fun claimEcho(echo: DeathEcho, claimer: Player, isOwner: Boolean) {
        removeEcho(echo.id)
        claimer.scheduler.run(plugin, { _ ->
            if (!claimer.isOnline) return@run
            if (echo.xp > 0) claimer.giveExp(echo.xp)
            for (item in echo.items) {
                val leftover = claimer.inventory.addItem(item.clone())
                for (extra in leftover.values) {
                    claimer.world.dropItemNaturally(claimer.location, extra)
                }
            }
            val sound = config.parseSound(config.echoReclaimSoundName)
            if (sound != null) claimer.world.playSound(claimer.location, sound, 1.0f, 1.1f)

            val msg = config.prefix() + config.message("echo-reclaimed")
                .replace("%owner%", echo.ownerName)
                .replace("%xp%", echo.xp.toString())
                .replace("%items%", echo.items.size.toString())
            claimer.sendMessage(TextUtil.colorize(msg))
        }, null)

        if (!isOwner) {
            val owner = Bukkit.getPlayer(echo.ownerUuid)
            if (owner != null && owner.isOnline) {
                owner.scheduler.run(plugin, { _ ->
                    val msg = config.prefix() + config.message("echo-stolen").replace("%claimer%", claimer.name)
                    owner.sendMessage(TextUtil.colorize(msg))
                }, null)
            }
        }
    }

    private fun spawnDisplays(echo: DeathEcho) {
        val world = echo.location.world ?: return
        val cx = echo.location.blockX shr 4
        val cz = echo.location.blockZ shr 4
        Bukkit.getRegionScheduler().execute(plugin, world, cx, cz) {
            if (!echoes.containsKey(echo.id)) return@execute
            val base = echo.location.clone().add(-0.3, 0.25, -0.3)
            val crystal = world.spawn(base, BlockDisplay::class.java) { d ->
                d.block = config.echoCrystalBlock.createBlockData()
                d.isGlowing = true
                d.glowColorOverride = config.echoGlowColor
                d.brightness = Display.Brightness(15, 15)
                d.viewRange = 1.5f
                d.transformation = Transformation(
                    Vector3f(0f, 0f, 0f),
                    Quaternionf(),
                    Vector3f(0.6f, 0.9f, 0.6f),
                    Quaternionf()
                )
                d.persistentDataContainer.set(markerKey, PersistentDataType.BYTE, 1)
            }
            echo.crystalDisplay = WeakReference(crystal)

            val labelLoc = echo.location.clone().add(0.0, config.echoLabelOffsetY, 0.0)
            val labelText = config.echoLabelFormat
                .replace("%owner%", echo.ownerName)
                .replace("%xp%", echo.xp.toString())
                .replace("%items%", echo.items.size.toString())
            val label = world.spawn(labelLoc, TextDisplay::class.java) { t ->
                t.text(TextUtil.colorize(labelText))
                t.billboard = Display.Billboard.CENTER
                t.brightness = Display.Brightness(15, 15)
                t.isSeeThrough = false
                t.viewRange = 1.5f
                t.persistentDataContainer.set(markerKey, PersistentDataType.BYTE, 1)
            }
            echo.labelDisplay = WeakReference(label)
        }
    }

    private fun removeDisplay(display: Display?) {
        if (display == null) return
        display.scheduler.run(plugin, { _ ->
            if (display.isValid) display.remove()
        }, null)
    }

    companion object {
        fun calculateCapturedXp(totalXp: Int, capturePercent: Double): Int {
            if (totalXp <= 0 || capturePercent <= 0.0) return 0
            return (totalXp * capturePercent.coerceIn(0.0, 1.0)).roundToInt()
        }

        fun rivalGraceRemainingSeconds(createdAtMs: Long, nowMs: Long, graceSeconds: Int): Long {
            val unlockAt = createdAtMs + graceSeconds.coerceAtLeast(0) * 1000L
            if (nowMs >= unlockAt) return 0L
            return ((unlockAt - nowMs) / 1000L + 1L).coerceAtLeast(1L)
        }
    }
}
