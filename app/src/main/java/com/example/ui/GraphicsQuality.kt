package com.example.ui

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Global rendering tier selectable via the Graphics Quality slider (Low -> Ultra 2.5D).
 * Every renderer (board tiles, 2.5D sculpted pieces, frame plinth, backdrops, cards,
 * ambient animations, combo bursts, and ability effects) scales to this tier.
 */
enum class GraphicsQuality(
    val level: Int,
    val label: String,
    val shortLabel: String,
    val description: String,
) {
    LOW(
        level = 0,
        label = "Low",
        shortLabel = "LOW",
        description = "Flat crisp visuals • Max battery & speed",
    ),
    MEDIUM(
        level = 1,
        label = "Medium",
        shortLabel = "MED",
        description = "Subtle bevels & shadows • Balanced",
    ),
    HIGH(
        level = 2,
        label = "High",
        shortLabel = "HIGH",
        description = "Rich textures, lighting & animations",
    ),
    ULTRA(
        level = 3,
        label = "Ultra 2.5D",
        shortLabel = "ULTRA",
        description = "Sculpted 2.5D depth, shading & bloom",
    );

    /** Draw procedural wood/marble/stone/magma/heart tile grain and motifs. */
    val enableTileTextures: Boolean get() = this >= MEDIUM

    /** Draw full multi-layer tile detailing (secondary strokes, glows, veins). */
    val enableRichTileDetail: Boolean get() = this >= HIGH

    /** Run infinite ambient shimmer, pulsing aura, and candlelight animations. */
    val enableAmbientAnimations: Boolean get() = this >= HIGH

    /** Draw animated living board theme overlays (vines, rain, embers, hearts). */
    val enableLivingOverlays: Boolean get() = this >= MEDIUM

    /** Draw layered directional cast shadows & ambient occlusion. */
    val enableRichShadows: Boolean get() = this >= HIGH

    /** Render true 2.5D extruded board plinth, taller cylinder pieces & double-stack Kings. */
    val enable25DDepth: Boolean get() = this == ULTRA

    /** Render atmospheric light shafts, lacquer specular crescents, and bloom halos. */
    val enableSpecularBloom: Boolean get() = this == ULTRA

    /** Scales particle counts across heart fountains, combo bursts, and overlays. */
    val particleScale: Float
        get() = when (this) {
            LOW -> 0.35f
            MEDIUM -> 0.65f
            HIGH -> 1.0f
            ULTRA -> 1.35f
        }

    companion object {
        const val PREF_KEY = "graphics_quality"
        val DEFAULT: GraphicsQuality = ULTRA

        fun fromLevel(level: Int): GraphicsQuality =
            entries.firstOrNull { it.level == level } ?: DEFAULT

        fun fromPref(name: String?): GraphicsQuality =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: DEFAULT
    }
}

val LocalGraphicsQuality = staticCompositionLocalOf { GraphicsQuality.DEFAULT }
