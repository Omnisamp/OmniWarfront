package com.salyvn.omniwarfront.aura

import com.salyvn.omniwarfront.config.AuraTierDefinition
import com.salyvn.omniwarfront.config.WarfrontConfig
import com.salyvn.omniwarfront.store.WarfrontPlayerStore
import com.salyvn.omniwarfront.util.AttributeUtil
import com.salyvn.omniwarfront.util.TextUtil
import org.bukkit.Bukkit
import org.bukkit.attribute.AttributeModifier
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerRespawnEvent
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class PvpAuraModule(
    private val plugin: JavaPlugin,
    private val config: WarfrontConfig,
    private val store: WarfrontPlayerStore
) : Listener {

    private val pairCooldowns = ConcurrentHashMap<String, Long>()

    fun auraOf(uuid: UUID): Int = store.get(uuid).aura

    fun killsOf(uuid: UUID): Int = store.get(uuid).kills

    fun deathsOf(uuid: UUID): Int = store.get(uuid).deaths

    fun tierForAura(aura: Int): AuraTierDefinition = resolveTier(aura, config.orderedAuraTiers)

    fun tierOf(uuid: UUID): AuraTierDefinition = tierForAura(auraOf(uuid))

    fun adjustAura(player: Player, delta: Int, notify: Boolean = true): Int {
        val profile = store.get(player.uniqueId)
        val updated = (profile.aura + delta).coerceAtLeast(config.auraMinPoints)
        profile.aura = updated
        store.markDirty(player.uniqueId)

        val tier = tierForAura(updated)
        evaluateMilestones(player, updated)
        refreshPlayer(player)

        if (notify) {
            player.scheduler.run(plugin, { _ ->
                if (!player.isOnline) return@run
                val msgKey = if (delta >= 0) "aura-gain" else "aura-loss"
                val msg = config.prefix() + config.message(msgKey)
                    .replace("%delta%", kotlin.math.abs(delta).toString())
                    .replace("%aura%", updated.toString())
                    .replace("%tier%", tier.coloredName())
                player.sendMessage(TextUtil.colorize(msg))
            }, null)
        }
        return updated
    }

    fun refreshPlayer(player: Player) {
        player.scheduler.run(plugin, { _ ->
            if (!player.isOnline) return@run
            AttributeUtil.stripByPrefix(player, MODIFIER_PREFIX)
            if (!config.pvpAuraEnabled) return@run
            val tier = tierOf(player.uniqueId)
            if (tier.maxHealthBonus != 0.0) {
                AttributeUtil.applyModifier(
                    player = player,
                    attributeName = "max_health",
                    keySuffix = "${MODIFIER_PREFIX}max_health",
                    amount = tier.maxHealthBonus,
                    operation = AttributeModifier.Operation.ADD_NUMBER,
                    plugin = plugin
                )
            }
            if (tier.damageBonus != 0.0) {
                AttributeUtil.applyModifier(
                    player = player,
                    attributeName = "attack_damage",
                    keySuffix = "${MODIFIER_PREFIX}attack_damage",
                    amount = tier.damageBonus,
                    operation = AttributeModifier.Operation.ADD_NUMBER,
                    plugin = plugin
                )
            }
        }, null)
    }

    fun stripAllOnline() {
        for (player in Bukkit.getOnlinePlayers()) {
            player.scheduler.run(plugin, { _ ->
                if (player.isOnline) AttributeUtil.stripByPrefix(player, MODIFIER_PREFIX)
            }, null)
        }
    }

    fun refreshAllOnline() {
        for (player in Bukkit.getOnlinePlayers()) {
            refreshPlayer(player)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPvpDeath(event: PlayerDeathEvent) {
        if (!config.pvpAuraEnabled) return
        val victim = event.entity
        val killer = victim.killer ?: return
        if (killer.uniqueId == victim.uniqueId) return

        val now = System.currentTimeMillis()
        val pairKey = "${killer.uniqueId}:${victim.uniqueId}"
        val nextAllowed = pairCooldowns[pairKey] ?: 0L
        if (now < nextAllowed) return
        pairCooldowns[pairKey] = now + config.auraAntiFarmCooldownSeconds * 1000L

        val victimProfile = store.get(victim.uniqueId)
        val killerProfile = store.get(killer.uniqueId)
        val victimTier = tierForAura(victimProfile.aura)

        victimProfile.deaths += 1
        killerProfile.kills += 1

        val bonus = if (victimTier.minAura > 0) config.auraEliminationBonus else 0
        val totalGain = config.auraKillGain + bonus

        adjustAura(killer, totalGain, notify = true)
        adjustAura(victim, -config.auraDeathLoss, notify = true)
    }

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        refreshPlayer(event.player)
    }

    @EventHandler
    fun onRespawn(event: PlayerRespawnEvent) {
        refreshPlayer(event.player)
    }

    private fun evaluateMilestones(player: Player, newAura: Int) {
        val profile = store.get(player.uniqueId)
        for (ms in config.auraMilestones) {
            if (newAura < ms.auraThreshold) continue
            if (!profile.claimedMilestones.add(ms.id)) continue
            store.markDirty(player.uniqueId)

            if (ms.broadcastMessage.isNotBlank()) {
                val formatted = config.prefix() + ms.broadcastMessage.replace("%player%", player.name)
                Bukkit.broadcast(TextUtil.colorize(formatted))
            }
            if (ms.rewardCommands.isNotEmpty()) {
                Bukkit.getGlobalRegionScheduler().execute(plugin) {
                    val console = Bukkit.getConsoleSender()
                    for (rawCmd in ms.rewardCommands) {
                        val cmd = rawCmd.replace("%player%", player.name).trim()
                        if (cmd.isNotEmpty()) Bukkit.dispatchCommand(console, cmd)
                    }
                }
            }
        }
    }

    companion object {
        const val MODIFIER_PREFIX = "aura_"

        fun resolveTier(aura: Int, orderedTiers: List<AuraTierDefinition>): AuraTierDefinition {
            var matched = orderedTiers.first()
            for (tier in orderedTiers) {
                if (aura >= tier.minAura) matched = tier
            }
            return matched
        }
    }
}
