package com.salyvn.omniwarfront

import com.salyvn.omniwarfront.aura.PvpAuraModule
import com.salyvn.omniwarfront.boss.BossContributionModule
import com.salyvn.omniwarfront.command.WarfrontCommand
import com.salyvn.omniwarfront.config.WarfrontConfig
import com.salyvn.omniwarfront.echo.DeathEchoModule
import com.salyvn.omniwarfront.gui.WarfrontGuiModule
import com.salyvn.omniwarfront.hook.WarfrontPlaceholderExpansion
import com.salyvn.omniwarfront.store.WarfrontPlayerStore
import com.salyvn.omniwarfront.update.UpdateChecker
import com.salyvn.omniwarfront.ward.ControlWardModule
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.Bukkit
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.plugin.java.JavaPlugin
import java.util.concurrent.TimeUnit

class OmniWarfrontPlugin : JavaPlugin(), Listener {

    lateinit var suiteConfig: WarfrontConfig
        private set
    lateinit var playerStore: WarfrontPlayerStore
        private set
    lateinit var controlWards: ControlWardModule
        private set
    lateinit var deathEchoes: DeathEchoModule
        private set
    lateinit var pvpAura: PvpAuraModule
        private set
    lateinit var bossContribution: BossContributionModule
        private set
    lateinit var gui: WarfrontGuiModule
        private set
    lateinit var updateChecker: UpdateChecker
        private set

    private var autosaveTask: ScheduledTask? = null

    override fun onEnable() {
        saveDefaultConfig()
        suiteConfig = WarfrontConfig(this)
        suiteConfig.load()

        playerStore = WarfrontPlayerStore(this, suiteConfig)
        controlWards = ControlWardModule(this, suiteConfig)
        deathEchoes = DeathEchoModule(this, suiteConfig)
        pvpAura = PvpAuraModule(this, suiteConfig, playerStore)
        bossContribution = BossContributionModule(this, suiteConfig, playerStore)
        gui = WarfrontGuiModule(this, suiteConfig)
        updateChecker = UpdateChecker(this, suiteConfig)

        controlWards.sweepOrphans()
        deathEchoes.sweepOrphans()
        controlWards.start()
        deathEchoes.start()
        startAutosave()

        val pm = server.pluginManager
        pm.registerEvents(this, this)
        pm.registerEvents(deathEchoes, this)
        pm.registerEvents(pvpAura, this)
        pm.registerEvents(bossContribution, this)
        pm.registerEvents(gui, this)
        pm.registerEvents(updateChecker, this)

        registerPlaceholders()
        WarfrontCommand(this).register()
        updateChecker.checkAsync()

        logger.info(
            "OmniWarfront v${pluginMeta.version} enabled: " +
                "${suiteConfig.orderedAuraTiers.size} aura tiers, " +
                "${suiteConfig.auraMilestones.size} milestones, " +
                "${suiteConfig.bossRewardTiers.size} boss reward tiers."
        )
    }

    override fun onDisable() {
        autosaveTask?.cancel()
        autosaveTask = null
        if (::controlWards.isInitialized) controlWards.shutdown()
        if (::deathEchoes.isInitialized) deathEchoes.shutdown()
        if (::bossContribution.isInitialized) bossContribution.shutdown()
        if (::playerStore.isInitialized) playerStore.saveAll()
        logger.info("OmniWarfront disabled.")
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        val uuid = event.player.uniqueId
        Bukkit.getAsyncScheduler().runNow(this) { _ ->
            playerStore.saveAndUnload(uuid)
        }
    }

    fun reload() {
        suiteConfig.load()
        pvpAura.refreshAllOnline()
        logger.info("OmniWarfront reloaded.")
    }

    fun toggleModule(moduleKey: String, enabled: Boolean) {
        suiteConfig.setModuleEnabled(moduleKey, enabled)
        when (moduleKey.lowercase()) {
            "control-wards" -> if (!enabled) controlWards.removeAll()
            "death-echo" -> if (!enabled) deathEchoes.removeAll()
            "pvp-aura" -> if (enabled) pvpAura.refreshAllOnline() else pvpAura.stripAllOnline()
            "boss-contribution" -> if (!enabled) bossContribution.shutdown()
        }
    }

    private fun startAutosave() {
        val period = suiteConfig.autosaveIntervalSeconds
        autosaveTask = Bukkit.getAsyncScheduler().runAtFixedRate(
            this,
            { _ -> playerStore.saveAll() },
            period,
            period,
            TimeUnit.SECONDS
        )
    }

    private fun registerPlaceholders() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) return
        runCatching {
            WarfrontPlaceholderExpansion(this).register()
            logger.info("Registered PlaceholderAPI expansion 'omniwarfront'.")
        }.onFailure {
            logger.warning("Failed to register PlaceholderAPI expansion: ${it.message}")
        }
    }
}
