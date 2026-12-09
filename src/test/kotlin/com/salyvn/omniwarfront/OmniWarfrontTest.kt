package com.salyvn.omniwarfront

import com.salyvn.omniwarfront.aura.PvpAuraModule
import com.salyvn.omniwarfront.boss.BossContributionModule
import com.salyvn.omniwarfront.config.AuraTierDefinition
import com.salyvn.omniwarfront.config.BossRewardTierDefinition
import com.salyvn.omniwarfront.config.WardCaptureMode
import com.salyvn.omniwarfront.echo.DeathEchoModule
import com.salyvn.omniwarfront.util.TextUtil
import com.salyvn.omniwarfront.ward.ControlWardModule
import org.bukkit.Material
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.UUID

class OmniWarfrontTest {

    @Test
    fun controlWardCaptureAdvancesAndDecaysWithinBounds() {
        val step1 = ControlWardModule.advanceCaptureProgress(0.0, contested = true, stepSeconds = 2.0, captureSeconds = 8.0)
        assertEquals(0.25, step1, 1e-6)
        val full = ControlWardModule.advanceCaptureProgress(0.9, contested = true, stepSeconds = 2.0, captureSeconds = 8.0)
        assertEquals(1.0, full, 1e-6)
        val decayed = ControlWardModule.advanceCaptureProgress(0.5, contested = false, stepSeconds = 2.0, captureSeconds = 8.0)
        assertEquals(0.375, decayed, 1e-6)
        assertEquals(WardCaptureMode.DESTROY, WardCaptureMode.parse("destroy"))
        assertEquals(WardCaptureMode.FLIP, WardCaptureMode.parse("unknown"))
    }

    @Test
    fun deathEchoCapturesXpSliceAndEnforcesRivalGrace() {
        assertEquals(150, DeathEchoModule.calculateCapturedXp(300, 0.50))
        assertEquals(0, DeathEchoModule.calculateCapturedXp(0, 0.50))
        assertEquals(300, DeathEchoModule.calculateCapturedXp(300, 1.5))

        val createdAt = 100_000L
        assertEquals(31L, DeathEchoModule.rivalGraceRemainingSeconds(createdAt, 130_000L, 60))
        assertEquals(0L, DeathEchoModule.rivalGraceRemainingSeconds(createdAt, 160_000L, 60))
    }

    @Test
    fun pvpAuraResolvesFourEnglishTiersInOrder() {
        val tiers = listOf(
            AuraTierDefinition("novice", "Novice", "&7", Material.WOODEN_SWORD, 0, 0.0, 0.0, 0.0),
            AuraTierDefinition("vanguard", "Vanguard", "&a", Material.IRON_SWORD, 150, 2.0, 0.5, 5.0),
            AuraTierDefinition("warlord", "Warlord", "&6", Material.DIAMOND_SWORD, 350, 4.0, 1.5, 15.0),
            AuraTierDefinition("sovereign", "Sovereign", "&c", Material.NETHERITE_SWORD, 700, 6.0, 3.0, 30.0)
        )
        assertEquals("Novice", PvpAuraModule.resolveTier(0, tiers).displayName)
        assertEquals("Novice", PvpAuraModule.resolveTier(149, tiers).displayName)
        assertEquals("Vanguard", PvpAuraModule.resolveTier(150, tiers).displayName)
        assertEquals("Warlord", PvpAuraModule.resolveTier(420, tiers).displayName)
        assertEquals("Sovereign", PvpAuraModule.resolveTier(900, tiers).displayName)
    }

    @Test
    fun bossContributionRanksDamageAndMatchesRewardTiers() {
        val alice = UUID.randomUUID()
        val bob = UUID.randomUUID()
        val ranks = BossContributionModule.rankContributions(
            damageByPlayer = mapOf(alice to 600.0, bob to 400.0),
            namesByPlayer = mapOf(alice to "Alice", bob to "Bob")
        )
        assertEquals(2, ranks.size)
        assertEquals("Alice", ranks[0].playerName)
        assertEquals(0.60, ranks[0].share, 1e-6)
        assertEquals("Bob", ranks[1].playerName)
        assertEquals(0.40, ranks[1].share, 1e-6)

        val rewardTiers = listOf(
            BossRewardTierDefinition("champion", "Top Contributor", 0.35, 500, emptyList()),
            BossRewardTierDefinition("vanguard", "Major Contributor", 0.15, 250, emptyList()),
            BossRewardTierDefinition("participant", "Participant", 0.01, 40, emptyList())
        )
        assertEquals("champion", BossContributionModule.matchRewardTier(0.40, rewardTiers)?.id)
        assertEquals("vanguard", BossContributionModule.matchRewardTier(0.20, rewardTiers)?.id)
        assertNull(BossContributionModule.matchRewardTier(0.005, rewardTiers))
    }

    @Test
    fun textUtilStripsLegacyAndFormatsDecimal() {
        assertEquals("Sovereign", TextUtil.strip("&cSovereign"))
        assertEquals("14", TextUtil.formatDecimal(14.0))
        assertEquals("35.5", TextUtil.formatDecimal(35.5))
    }
}
