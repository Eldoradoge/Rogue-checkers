package com.example.game

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.BloodRose
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BurnishedCrimson
import com.example.ui.theme.EclipseMagenta
import com.example.ui.theme.RoyalArmorGold
import com.example.ui.theme.SakuraBlush
import com.example.ui.theme.SakuraRose
import com.example.ui.theme.SapphireShield

enum class RivalSide(val label: String) {
    PLAYER("Your Knight"),
    OPPONENT("Rival Knight"),
}

enum class CutInDisplayMode(val label: String, val subtitle: String) {
    OFF("Off", "Hide battle cut-in banners"),
    HIGHLIGHTS("Highlights", "Combos, crowns & match finishes"),
    FULL("Full", "Show on every rivalry capture"),
}

data class RivalSkin(
    val id: String,
    val name: String,
    val title: String,
    val personality: String,
    val side: RivalSide,
    val tier: SkinTier,
    val price: Long,
    @DrawableRes val portraitRes: Int,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val description: String,
    val sampleLine: String,
    val isYandereExclusive: Boolean = false,
    val isLewdVariant: Boolean = false,
)

object RivalSkinCatalog {
    const val DEFAULT_PLAYER_RIVAL_ID = "aurelia_paladin"
    const val DEFAULT_OPPONENT_RIVAL_ID = "carmilla_crimson"

    val rivalSkins: List<RivalSkin> = listOf(
        RivalSkin(
            id = "aurelia_paladin",
            name = "Ser Aurelia",
            title = "Gilded Rose Paladin",
            personality = "Devoted & Teasing",
            side = RivalSide.PLAYER,
            tier = SkinTier.MASTERWORK,
            price = 0L,
            portraitRes = R.drawable.img_rival_aurelia_1798339319506,
            primaryAccent = RoyalArmorGold,
            secondaryAccent = SakuraRose,
            description = "Royal paladin sworn to your command who refuses to let anyone else hold your gaze.",
            sampleLine = "Eyes on me, Commander... I polished this armor just for you!",
        ),
        RivalSkin(
            id = "celeste_valkyrie",
            name = "Celeste",
            title = "Starlight Valkyrie",
            personality = "Smug & Affectionate",
            side = RivalSide.PLAYER,
            tier = SkinTier.LEGENDARY,
            price = 600L,
            portraitRes = R.drawable.img_rival_celeste_1798339321482,
            primaryAccent = SapphireShield,
            secondaryAccent = SakuraBlush,
            description = "Winged moonlit knight who charms every turn and dares you not to stare.",
            sampleLine = "Careful now—keep looking at me like that and I might skip the tactics.",
        ),
        RivalSkin(
            id = "carmilla_crimson",
            name = "Lady Carmilla",
            title = "Crimson Rose Knight",
            personality = "Bold & Flirty",
            side = RivalSide.OPPONENT,
            tier = SkinTier.MASTERWORK,
            price = 0L,
            portraitRes = R.drawable.img_rival_carmilla_1798339320294,
            primaryAccent = BloodRose,
            secondaryAccent = BrassGoldBright,
            description = "Velvet-cloaked rival duelist eager to steal both your pieces and your attention.",
            sampleLine = "Oh, you're still playing against me? Admit it—you just love the view.",
        ),
        RivalSkin(
            id = "vespera_eclipse",
            name = "Vespera",
            title = "Eclipse Enchantress",
            personality = "Jealous & Possessive",
            side = RivalSide.OPPONENT,
            tier = SkinTier.MYTHIC,
            price = 750L,
            portraitRes = R.drawable.img_rival_vespera_1798339320063,
            primaryAccent = EclipseMagenta,
            secondaryAccent = SakuraRose,
            description = "Obsessed amethyst dark knight whose glowing gaze locks onto every tap you make.",
            sampleLine = "Did you just tap another knight? Cute... I'll win you back right now.",
        ),
        // --- 4 High-Cost Yandere-Exclusive Lewd Rival Variations (Unlock Lewd Anime Cut-In Frames!) ---
        RivalSkin(
            id = "aurelia_boudoir",
            name = "Ser Aurelia • Boudoir",
            title = "Velvet Satin Paladin",
            personality = "Breathless & Devoted",
            side = RivalSide.PLAYER,
            tier = SkinTier.ASCENDANT,
            price = 32000L,
            portraitRes = R.drawable.img_rival_aurelia_1798339319506,
            primaryAccent = Color(0xFFFF4D8D),
            secondaryAccent = Color(0xFFFFD6E7),
            description = "Aurelia sheds her stiff parade cape for crimson silk lace & rose ribbons. Transforms battle cut-ins into animated lewd anime frames!",
            sampleLine = "I traded my plate for satin just for you... don't you dare look away now, Commander~",
            isYandereExclusive = true,
            isLewdVariant = true,
        ),
        RivalSkin(
            id = "celeste_velvet",
            name = "Celeste • Moonlit Lace",
            title = "Midnight Silk Valkyrie",
            personality = "Teasing & Uninhibited",
            side = RivalSide.PLAYER,
            tier = SkinTier.ASCENDANT,
            price = 45000L,
            portraitRes = R.drawable.img_rival_celeste_1798339321482,
            primaryAccent = Color(0xFFFF66B2),
            secondaryAccent = Color(0xFFFFE5F2),
            description = "Celeste slips into shimmering orchid-and-ivory boudoir lace lit by starlight blush. Upgrades cut-ins to full-color animated lewd anime frames!",
            sampleLine = "Mmm, staring so hard? Win this floor and I'll let you come a little closer~",
            isYandereExclusive = true,
            isLewdVariant = true,
        ),
        RivalSkin(
            id = "carmilla_temptress",
            name = "Carmilla • Temptress",
            title = "Crimson Velvet Rose",
            personality = "Sultry & Playful",
            side = RivalSide.OPPONENT,
            tier = SkinTier.ASCENDANT,
            price = 36000L,
            portraitRes = R.drawable.img_rival_carmilla_1798339320294,
            primaryAccent = Color(0xFFE11D48),
            secondaryAccent = Color(0xFFFFB3C6),
            description = "Carmilla arrives in corset velvet & glossy scarlet lipstick kisses. Upgrades battle cut-ins to vibrant animated lewd anime frames!",
            sampleLine = "Careful, darling—every piece I steal earns me another kiss mark on your collar~",
            isYandereExclusive = true,
            isLewdVariant = true,
        ),
        RivalSkin(
            id = "vespera_siren",
            name = "Vespera • Abyssal Siren",
            title = "Forbidden Satin Sovereign",
            personality = "Obsessive & Seductive",
            side = RivalSide.OPPONENT,
            tier = SkinTier.ETERNAL,
            price = 60000L,
            portraitRes = R.drawable.img_rival_vespera_1798339320063,
            primaryAccent = Color(0xFFFF007F),
            secondaryAccent = Color(0xFFFFC7EA),
            description = "Vespera's ultimate dark-romance siren form wrapped in glowing magenta lace & heart aura. Transforms cut-ins into animated lewd anime frames!",
            sampleLine = "You unlocked my favorite attire... so now you belong completely to me, forever~",
            isYandereExclusive = true,
            isLewdVariant = true,
        ),
    )

    val playerRivals: List<RivalSkin> get() = rivalSkins.filter { it.side == RivalSide.PLAYER }
    val opponentRivals: List<RivalSkin> get() = rivalSkins.filter { it.side == RivalSide.OPPONENT }

    fun getRivalSkin(id: String): RivalSkin =
        rivalSkins.firstOrNull { it.id == id } ?: rivalSkins.first()

    fun getPlayerRival(id: String): RivalSkin =
        playerRivals.firstOrNull { it.id == id } ?: playerRivals.first()

    fun getOpponentRival(id: String): RivalSkin =
        opponentRivals.firstOrNull { it.id == id } ?: opponentRivals.first()
}
