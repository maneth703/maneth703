package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Premium Gen Z Cyber Dark Theme Palette
val DeepMidnight = Color(0xFF0A0A12) // Almost total black, perfect dark AMOLED
val CyberSlate = Color(0xFF0F172A)    // High contrast slate card background
val GlassyCard = Color(0x3D1E1E38)    // 24% opacity deep indigo glassmorphism surface
val GlassyHeader = Color(0x730F172A)  // Semi-transparent header blur

// Radiant Accents
val NeonPurple = Color(0xFF8B5CF6)    // Hot Violet
val ElectricIndigo = Color(0xFF6366F1) // Cobalt Indigo
val CyberBlue = Color(0xFF3B82F6)     // High-intensity Digital Blue
val NeonTeal = Color(0xFF14B8A6)      // Cyber Mint
val SweetPink = Color(0xFFEC4899)     // Soft Confession Pink
val SoftCoral = Color(0xFFF43F5E)     // Support Heart Red
val WarningOrange = Color(0xFFF59E0B)  // Caution Amber

// Text Colors
val TextPrimary = Color(0xFFF8FAFC)   // Crisp Ice White
val TextSecondary = Color(0xFF94A3B8) // Muted Slate Grey
val TextMuted = Color(0xFF64748B)     // Faded Cyber Border Grey
val GridBorder = Color(0x1F8B5CF6)    // Glowing Purple grid lines

// Gradients
val SpaceGradient = listListOf(
    Color(0xFF030712),
    Color(0xFF0D0E25),
    Color(0xFF1E1B4B)
)

val GlowGradient = listListOf(
    Color(0xFF8B5CF6),
    Color(0xFF3B82F6)
)

val HotGradient = listListOf(
    Color(0xFFEC4899),
    Color(0xFF8B5CF6)
)

// Helper for Kotlin compatibility
private fun <T> listListOf(vararg elements: T): List<T> = listOf(*elements)
