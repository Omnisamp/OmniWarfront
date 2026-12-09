package com.salyvn.omniwarfront.boss

import com.salyvn.omniwarfront.config.BossRewardTierDefinition
import com.salyvn.omniwarfront.config.WarfrontConfig
import com.salyvn.omniwarfront.store.WarfrontPlayerStore
import com.salyvn.omniwarfront.util.TextUtil
import net.kyori.adventure.bossbar.BossBar
import org.bukkit.Bukkit
import org.bukkit.attribute.Attribute
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.entity.Projectile
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

data class ContributionRank(
    val playerUuid: UUID,
    val playerName: String,
    val damage: Double,
    val share: Double
)

class BossFightState(
    val entityId: UUID,
    val bossName: String,
    val bossBar: BossBar,
    val damageByPlayer: ConcurrentHashMap<UUID, Double> = ConcurrentHashMap(),
    val namesByPlayer: ConcurrentHashMap<UUID, String> = ConcurrentHashMap(),
    val viewers: MutableSet<UUID> = ConcurrentHashMap.newKeySet()
)

class BossContributionModule(
    private val plugin: JavaPlugin,
    private val config: WarfrontConfig,
    private val store: WarfrontPlayerStore
) : Listener {

    private val activeFights = ConcurrentHashMap<UUID, BossFightState>()

    fun activeFightCount(): Int = activeFights.size

    fun shutdown() {
        for (fight in activeFights.values) {
            clearBossBar(fight)
        }
        activeFights.clear()
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBossDamage(event: EntityDamageByEntityEvent) {
        if (!config.bossContributionEnabled) return
        val victim = event.entity as? LivingEntity ?: return
        if (victim is Player || event.finalDamage <= 0.0) return
        if (!isTrackedBoss(victim)) return

        val attacker = resolveAttacker(event.damager) ?: return
        val fight = activeFights.computeIfAbsent(victim.uniqueId) {
            val name = victim.customName()?.let { TextUtil.plain(it) }?.takeIf { it.isNotBlank() }
                ?: victim.type.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
            val bar = BossBar.bossBar(
                TextUtil.colorize(name),
                1.0f,
                config.bossBarColor,
                BossBar.Overlay.PROGRESS
            )
            BossFightState(victim.uniqueId, name, bar)
        }

        fight.damageByPlayer.merge(attacker.uniqueId, event.finalDamage, Double::plus)
        fight.namesByPlayer[attacker.uniqueId] = attacker.name

        val maxHp = victim.getAttribute(Attribute.MAX_HEALTH)?.value?.coerceAtLeast(1.0) ?: 100.0
        val remaining = (victim.health - event.finalDamage).coerceAtLeast(0.0)
        val progress = (remaining / maxHp).toFloat().coerceIn(0.0f, 1.0f)
        updateBossBar(victim, fight, progress)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBossDeath(event: EntityDeathEvent) {
        val fight = activeFights.remove(event.entity.uniqueId) ?: return
        clearBossBar(fight)
        if (!config.bossContributionEnabled) return

        val rankings = rankContributions(fight.damageByPlayer, fight.namesByPlayer)
        if (rankings.isEmpty()) return

        for ((index, entry) in rankings.withIndex()) {
            val profile = store.get(entry.playerUuid)
            profile.bossKills += 1
            profile.totalBossDamage += entry.damage
            if (index == 0) profile.topFinishes += 1
            store.markDirty(entry.playerUuid)

            val rewardTier = matchRewardTier(entry.share, config.bossRewardTiers) ?: continue
            val online = Bukkit.getPlayer(entry.playerUuid)
            if (online != null && online.isOnline) {
                online.scheduler.run(plugin, { _ ->
                    if (!online.isOnline) return@run
                    if (rewardTier.xpReward > 0) online.giveExp(rewardTier.xpReward)
                    val pctText = TextUtil.formatDecimal(entry.share * 100.0)
                    val msg = config.prefix() + config.message("boss-reward")
                        .replace("%percent%", pctText)
                        .replace("%tier%", rewardTier.displayName)
                        .replace("%xp%", rewardTier.xpReward.toString())
                    online.sendMessage(TextUtil.colorize(msg))
                }, null)
            }
            if (rewardTier.commands.isNotEmpty()) {
                val playerName = entry.playerName
                Bukkit.getGlobalRegionScheduler().execute(plugin) {
                    val console = Bukkit.getConsoleSender()
                    for (raw in rewardTier.commands) {
                        val cmd = raw.replace("%player%", playerName).trim()
                        if (cmd.isNotEmpty()) Bukkit.dispatchCommand(console, cmd)
                    }
                }
            }
        }
    }

    private fun isTrackedBoss(entity: LivingEntity): Boolean {
        if (entity.type in config.bossTrackedTypes) return true
        val maxHp = entity.getAttribute(Attribute.MAX_HEALTH)?.value ?: 0.0
        return maxHp >= config.bossMinMaxHealth
    }

    private fun resolveAttacker(damager: org.bukkit.entity.Entity): Player? {
        if (damager is Player) return damager
        if (damager is Projectile) {
            val shooter = damager.shooter
            if (shooter is Player) return shooter
        }
        return null
    }

    private fun updateBossBar(boss: LivingEntity, fight: BossFightState, progress: Float) {
        val top = rankContributions(fight.damageByPlayer, fight.namesByPlayer).take(3)
        val leaderboard = top.mapIndexed { idx, r ->
            "#${idx + 1} ${r.playerName} ${(r.share * 100.0).roundToInt()}%"
        }.joinToString(" | ").ifEmpty { "Waiting for damage" }

        val title = config.bossBarTitle
            .replace("%boss%", fight.bossName)
            .replace("%leaderboard%", leaderboard)
        fight.bossBar.name(TextUtil.colorize(title))
        fight.bossBar.progress(progress)

        val nearbyIds = HashSet<UUID>()
        for (p in boss.world.getNearbyPlayers(boss.location, config.bossBarRadius)) {
            nearbyIds.add(p.uniqueId)
            if (fight.viewers.add(p.uniqueId)) {
                p.showBossBar(fight.bossBar)
            }
        }
        val toRemove = fight.viewers.filter { it !in nearbyIds }
        for (uuid in toRemove) {
            fight.viewers.remove(uuid)
            Bukkit.getPlayer(uuid)?.hideBossBar(fight.bossBar)
        }
    }

    private fun clearBossBar(fight: BossFightState) {
        for (uuid in fight.viewers.toList()) {
            Bukkit.getPlayer(uuid)?.hideBossBar(fight.bossBar)
        }
        fight.viewers.clear()
    }

    companion object {
        fun rankContributions(
            damageByPlayer: Map<UUID, Double>,
            namesByPlayer: Map<UUID, String>
        ): List<ContributionRank> {
            val total = damageByPlayer.values.sum()
            if (total <= 0.0) return emptyList()
            return damageByPlayer.entries
                .sortedByDescending { it.value }
                .map { (uuid, dmg) ->
                    ContributionRank(
                        playerUuid = uuid,
                        playerName = namesByPlayer[uuid] ?: uuid.toString().substring(0, 8),
                        damage = dmg,
                        share = (dmg / total).coerceIn(0.0, 1.0)
                    )
                }
        }

        fun matchRewardTier(
            share: Double,
            sortedTiersDescending: List<BossRewardTierDefinition>
        ): BossRewardTierDefinition? {
            for (tier in sortedTiersDescending) {
                if (share + 1e-9 >= tier.minPercent) return tier
            }
            return null
        }
    }
}
