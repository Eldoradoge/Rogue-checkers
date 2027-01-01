package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ActiveEncounter
import com.example.game.EncounterType
import com.example.game.ForgeActionKind
import com.example.game.ForgeActionOption
import com.example.game.MerchantOffer
import com.example.game.MerchantOfferKind
import com.example.game.RogueRealm
import com.example.game.RouteForkOption
import com.example.game.ShrinePactOption
import com.example.ui.GameUiState
import com.example.ui.components.CoinPill
import com.example.ui.components.GothicDivider
import com.example.ui.components.gothicCryptBackdrop
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright

private data class RealmPalette(
    val accent: Color,
    val secondaryAccent: Color,
    val cardSurface: Color,
    val riskSurface: Color,
    val backdropRes: Int?,
    val crestRes: Int?,
    val overlayGradient: List<Color>,
)

private fun paletteForRealm(realm: RogueRealm): RealmPalette = when (realm) {
    RogueRealm.HELL -> RealmPalette(
        accent = Color(0xFFFF7A3D),
        secondaryAccent = Color(0xFFFF4500),
        cardSurface = Color(0xE824110D),
        riskSurface = Color(0xFF47160C),
        backdropRes = R.drawable.img_hell_descent_bg_1798677282344,
        crestRes = R.drawable.img_hell_crest_1798677282785,
        overlayGradient = listOf(Color(0xBB190604), Color(0xD81B0905), Color(0xEC100403)),
    )
    RogueRealm.VALHALLA -> RealmPalette(
        accent = Color(0xFFFFD86B),
        secondaryAccent = Color(0xFF67E8F9),
        cardSurface = Color(0xE6112035),
        riskSurface = Color(0xFF1A324E),
        backdropRes = R.drawable.img_valhalla_realm_bg_1798677282868,
        crestRes = R.drawable.img_valhalla_crest_1798677283911,
        overlayGradient = listOf(Color(0xB8091322), Color(0xD40D1B2E), Color(0xEC060E1B)),
    )
    RogueRealm.TOWER -> RealmPalette(
        accent = BrassGoldBright,
        secondaryAccent = BrassGold,
        cardSurface = Color(0xE617141C),
        riskSurface = Color(0xFF2B1C28),
        backdropRes = null,
        crestRes = null,
        overlayGradient = listOf(Color(0x00000000), Color(0x00000000)),
    )
}

@Composable
fun RealmEncounterScreen(
    state: GameUiState,
    encounter: ActiveEncounter,
    playerCoins: Long,
    onSelectRoute: (EncounterType?) -> Unit,
    onPurchaseMerchantOffer: (String) -> Unit,
    onAcceptShrinePact: (String) -> Unit,
    onApplyForgeAction: (String) -> Unit,
    onContinue: () -> Unit,
    onBackHome: () -> Unit,
) {
    BackHandler { onBackHome() }

    val palette = paletteForRealm(encounter.realm)
    val nextFloor = encounter.floorCleared + 1
    val scroll = rememberScrollState()

    val rootModifier = if (palette.backdropRes == null) {
        Modifier
            .fillMaxSize()
            .gothicCryptBackdrop()
    } else {
        Modifier.fillMaxSize()
    }

    Box(modifier = rootModifier) {
        if (palette.backdropRes != null) {
            Image(
                painter = painterResource(palette.backdropRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(palette.overlayGradient)),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBackHome,
                        modifier = Modifier.testTag("encounter_home_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Return Home",
                            tint = palette.accent,
                        )
                    }
                    Surface(
                        color = palette.cardSurface,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = "${encounter.realm.displayName.uppercase()} • FLOOR $nextFloor",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                CoinPill(coins = playerCoins)
            }

            Spacer(Modifier.height(10.dp))

            // Scrollable encounter body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Hero header card
                Surface(
                    color = palette.cardSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, palette.accent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (palette.crestRes != null) {
                            Image(
                                painter = painterResource(palette.crestRes),
                                contentDescription = "${encounter.realm.displayName} Crest",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            Surface(
                                color = palette.accent.copy(alpha = 0.16f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                                modifier = Modifier.size(56.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = encounterIcon(encounter.type),
                                        contentDescription = encounter.type.displayName,
                                        tint = palette.accent,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = palette.accent.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = encounter.type.shortBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = encounter.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFDF8EE),
                            )
                            Text(
                                text = encounter.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD5CBD8),
                            )
                        }
                    }
                }

                // Active run status chips (pacts, army bonuses, modifiers count)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RunStatPill(
                        label = "Relics",
                        value = "${state.activeModifiers.values.sum()}",
                        accent = palette.accent,
                        bg = palette.cardSurface,
                        modifier = Modifier.weight(1f),
                    )
                    RunStatPill(
                        label = "Army Ward",
                        value = "+${state.startingArmyWardBonus}",
                        accent = Color(0xFF60A5FA),
                        bg = palette.cardSurface,
                        modifier = Modifier.weight(1f),
                    )
                    RunStatPill(
                        label = "Loot Boost",
                        value = "+${state.activeBoardBonusPct()}%",
                        accent = Color(0xFF4ADE80),
                        bg = palette.cardSurface,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (encounter.summaryNote != null) {
                    Surface(
                        color = Color(0xFF143123),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF4ADE80),
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = encounter.summaryNote,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFE7FFF0),
                            )
                        }
                    }
                }

                GothicDivider(modifier = Modifier.fillMaxWidth())

                when (encounter.type) {
                    EncounterType.ROUTE_FORK -> {
                        encounter.forkOptions.forEachIndexed { idx, opt ->
                            RouteForkCard(
                                option = opt,
                                palette = palette,
                                index = idx,
                                onClick = { onSelectRoute(opt.encounterType) },
                            )
                        }
                    }

                    EncounterType.MERCHANT -> {
                        encounter.merchantOffers.forEach { offer ->
                            MerchantOfferCard(
                                offer = offer,
                                playerCoins = playerCoins,
                                palette = palette,
                                onBuy = { onPurchaseMerchantOffer(offer.id) },
                            )
                        }
                    }

                    EncounterType.SHRINE -> {
                        encounter.shrineOptions.forEach { option ->
                            ShrineOptionCard(
                                option = option,
                                resolved = encounter.resolved,
                                palette = palette,
                                onAccept = { onAcceptShrinePact(option.id) },
                            )
                        }
                    }

                    EncounterType.FORGE -> {
                        encounter.forgeOptions.forEach { option ->
                            ForgeOptionCard(
                                option = option,
                                resolved = encounter.resolved,
                                palette = palette,
                                onForge = { onApplyForgeAction(option.id) },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }

            // Bottom action bar for non-fork encounters
            if (encounter.type != EncounterType.ROUTE_FORK) {
                Spacer(Modifier.height(8.dp))
                val ctaLabel = when {
                    encounter.type == EncounterType.MERCHANT -> "Leave Shop • Floor $nextFloor"
                    encounter.resolved -> "Continue to Floor $nextFloor"
                    else -> "Skip & Enter Floor $nextFloor"
                }
                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = Color(0xFF1A100B),
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("encounter_continue_button"),
                ) {
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RunStatPill(
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFBDB4C4),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RouteForkCard(
    option: RouteForkOption,
    palette: RealmPalette,
    index: Int,
    onClick: () -> Unit,
) {
    val isSpecial = option.encounterType != null
    val cardAccent = if (isSpecial) palette.accent else Color(0xFF93C5FD)
    val icon = if (option.encounterType == null) Icons.Filled.AutoAwesome else encounterIcon(option.encounterType)
    Surface(
        onClick = onClick,
        color = palette.cardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, cardAccent.copy(alpha = if (isSpecial) 0.7f else 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .testTag("encounter_fork_option_$index"),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                color = cardAccent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = option.title,
                        tint = cardAccent,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    color = cardAccent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = option.riskBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = cardAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = option.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFDF8EE),
                )
                Text(
                    text = option.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD5CBD8),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = cardAccent,
            )
        }
    }
}

@Composable
private fun MerchantOfferCard(
    offer: MerchantOffer,
    playerCoins: Long,
    palette: RealmPalette,
    onBuy: () -> Unit,
) {
    val canAfford = playerCoins >= offer.costCoins && !offer.purchased
    val icon = when (offer.kind) {
        MerchantOfferKind.BUY_MODIFIER -> Icons.Filled.AutoAwesome
        MerchantOfferKind.REMOVE_CURSE -> Icons.Filled.LocalFireDepartment
        MerchantOfferKind.ARMY_WARD -> Icons.Filled.Shield
        MerchantOfferKind.REROLL_TOKEN -> Icons.Filled.Storefront
    }
    Surface(
        color = palette.cardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (offer.purchased) Color(0xFF4ADE80).copy(alpha = 0.45f)
            else palette.accent.copy(alpha = 0.4f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = palette.accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = icon, contentDescription = null, tint = palette.accent)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = offer.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDF8EE),
                    )
                    Text(
                        text = offer.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD5CBD8),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                if (offer.purchased) {
                    Surface(
                        color = Color(0xFF143123),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Purchased",
                                tint = Color(0xFF4ADE80),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "PURCHASED",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4ADE80),
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onBuy,
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = Color(0xFF1A100B),
                            disabledContainerColor = Color(0xFF3A343E),
                            disabledContentColor = Color(0xFF9C94A3),
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("merchant_buy_${offer.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (canAfford) "Buy • ${offer.costCoins}" else "Need ${offer.costCoins}",
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShrineOptionCard(
    option: ShrinePactOption,
    resolved: Boolean,
    palette: RealmPalette,
    onAccept: () -> Unit,
) {
    val isRisky = option.tempPact != null
    Surface(
        color = if (isRisky) palette.riskSurface else palette.cardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.2.dp,
            if (isRisky) palette.secondaryAccent.copy(alpha = 0.65f) else palette.accent.copy(alpha = 0.4f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = option.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFDF8EE),
                )
                if (isRisky) {
                    Surface(
                        color = palette.secondaryAccent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = palette.secondaryAccent,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "RISK PACT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.secondaryAccent,
                            )
                        }
                    }
                }
            }
            Text(
                text = "Gain: ${option.upside}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFBBF7D0),
            )
            Text(
                text = "Cost: ${option.riskText}",
                style = MaterialTheme.typography.bodySmall,
                color = if (isRisky) Color(0xFFFECACA) else Color(0xFFBDB4C4),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (isRisky) {
                    Button(
                        onClick = onAccept,
                        enabled = !resolved,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.secondaryAccent,
                            contentColor = Color(0xFF1A100B),
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("shrine_accept_${option.id}"),
                    ) {
                        Text(
                            text = if (resolved) "Sealed" else "Seal Pact",
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onAccept,
                        enabled = !resolved,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("shrine_accept_${option.id}"),
                    ) {
                        Text(
                            text = if (resolved) "Done" else "Accept Blessing",
                            color = if (resolved) Color(0xFF9C94A3) else palette.accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgeOptionCard(
    option: ForgeActionOption,
    resolved: Boolean,
    palette: RealmPalette,
    onForge: () -> Unit,
) {
    val icon = when (option.kind) {
        ForgeActionKind.UPGRADE_MODIFIER -> Icons.Filled.AutoAwesome
        ForgeActionKind.TEMPER_WARD -> Icons.Filled.Shield
        ForgeActionKind.TEMPER_THORNS -> Icons.Filled.LocalFireDepartment
        ForgeActionKind.REFORGE_TWO_TO_HIGHER -> Icons.Filled.Build
    }
    Surface(
        color = palette.cardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = palette.accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = icon, contentDescription = null, tint = palette.accent)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFDF8EE),
                    )
                    Text(
                        text = option.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD5CBD8),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = onForge,
                    enabled = !resolved,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = Color(0xFF1A100B),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("forge_apply_${option.id}"),
                ) {
                    Text(
                        text = if (resolved) "Forged" else "Forge",
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

private fun encounterIcon(type: EncounterType): ImageVector = when (type) {
    EncounterType.ROUTE_FORK -> Icons.Filled.Route
    EncounterType.MERCHANT -> Icons.Filled.Storefront
    EncounterType.SHRINE -> Icons.Filled.AutoAwesome
    EncounterType.FORGE -> Icons.Filled.Build
}
