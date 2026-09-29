package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ===========================================================================
// OFFICIAL APP THEME PALETTE — Canonical 5-Color System
// HEX: #061A24 #0B3A53 #0FA3B1 #B5E2FA #F3FAFF
// ===========================================================================

// 1. Midnight Navy (#061A24) - Deep Obsidian Navy / Dark Theme Canvas & High-Contrast Text
val MidnightNavy = Color(0xFF061A24)
val MidnightNavyDefault = MidnightNavy
val MidnightNavy100 = Color(0xFF02090D)
val MidnightNavy200 = Color(0xFF04121A)
val MidnightNavy300 = Color(0xFF061A24) // Canonical Base (#061A24)
val MidnightNavy400 = Color(0xFF0A2635)
val MidnightNavy500 = Color(0xFF0F354A)
val MidnightNavy600 = Color(0xFF144763)
val MidnightNavy700 = Color(0xFF1B5B7E)
val MidnightNavy800 = Color(0xFF23739E)
val MidnightNavy900 = Color(0xFF2C8BC0)

// 2. Deep Ocean (#0B3A53) - Rich Secondary Marine Blue / Deep Surface & Headers
val DeepOcean = Color(0xFF0B3A53)
val DeepOceanDefault = DeepOcean
val DeepOcean100 = Color(0xFF041721)
val DeepOcean200 = Color(0xFF072738)
val DeepOcean300 = Color(0xFF0B3A53) // Canonical Base (#0B3A53)
val DeepOcean400 = Color(0xFF104D6E)
val DeepOcean500 = Color(0xFF16638C)
val DeepOcean600 = Color(0xFF1C7BAE)
val DeepOcean700 = Color(0xFF2C96CE)
val DeepOcean800 = Color(0xFF5AB1DF)
val DeepOcean900 = Color(0xFF94CFED)

// 3. Vibrant Teal (#0FA3B1) - Primary Brand Color / Accent & Highlights
val VibrantTeal = Color(0xFF0FA3B1)
val VibrantTealDefault = VibrantTeal
val VibrantTeal100 = Color(0xFF04282C)
val VibrantTeal200 = Color(0xFF07484F)
val VibrantTeal300 = Color(0xFF0B6D77)
val VibrantTeal400 = Color(0xFF0D8894)
val VibrantTeal500 = Color(0xFF0FA3B1) // Canonical Base (#0FA3B1)
val VibrantTeal600 = Color(0xFF28B9C7)
val VibrantTeal700 = Color(0xFF53CCDA)
val VibrantTeal800 = Color(0xFF8FE0EA)
val VibrantTeal900 = Color(0xFFCFF3F7)

// 4. Ice Sky (#B5E2FA) - Soft Sky Accent / Secondary Container & Highlight Badges
val IceSky = Color(0xFFB5E2FA)
val IceSkyDefault = IceSky
val IceSky100 = Color(0xFF1A3B4D)
val IceSky200 = Color(0xFF33627A)
val IceSky300 = Color(0xFF558CA8)
val IceSky400 = Color(0xFF82B8D6)
val IceSky500 = Color(0xFFB5E2FA) // Canonical Base (#B5E2FA)
val IceSky600 = Color(0xFFC7E9FB)
val IceSky700 = Color(0xFFD8F0FC)
val IceSky800 = Color(0xFFE6F5FD)
val IceSky900 = Color(0xFFF2F9FE)

// 5. Ice White (#F3FAFF) - Crisp Airy Light Canvas & High-Purity Surfaces
val IceWhite = Color(0xFFF3FAFF)
val IceWhiteDefault = IceWhite
val IceWhite100 = MidnightNavy300   // #061A24 - Deep text
val IceWhite200 = DeepOcean300      // #0B3A53 - Secondary text
val IceWhite300 = Color(0xFF1A516E) // Muted text
val IceWhite400 = Color(0xFF9BCBE5) // Subtle borders
val IceWhite500 = Color(0xFFD6EEFF) // Tonal surfaces
val IceWhite600 = Color(0xFFE5F4FF) // Card hover
val IceWhite700 = Color(0xFFEEF8FF) // Card background
val IceWhite800 = Color(0xFFF3FAFF) // Canonical Canvas (#F3FAFF)
val IceWhite900 = Color(0xFFFFFFFF) // Pure White Surface

// ---------------------------------------------------------------------------
// Semantic Bindings & Backward-Compatibility Aliases
// ---------------------------------------------------------------------------

// Primary: Vibrant Teal (#0FA3B1)
val StormyTealDefault = VibrantTealDefault
val StormyTeal100 = MidnightNavy300
val StormyTeal200 = DeepOcean200
val StormyTeal300 = DeepOcean300
val StormyTeal400 = VibrantTeal400
val StormyTeal500 = VibrantTeal500
val StormyTeal600 = VibrantTeal600
val StormyTeal700 = VibrantTeal700
val StormyTeal800 = IceSky500
val StormyTeal900 = VibrantTeal900

val DeepEmeraldPrimary = VibrantTeal500
val DeepEmeraldDark = DeepOcean300
val DeepEmeraldLight = VibrantTeal600
val DeepEmeraldContainerLight = IceSky800
val DeepEmeraldContainerDark = DeepOcean200

val EmeraldPrimary = DeepEmeraldPrimary
val EmeraldPrimaryDark = DeepEmeraldDark
val EmeraldLight = DeepEmeraldLight
val EmeraldContainerLight = DeepEmeraldContainerLight
val EmeraldContainerDark = DeepEmeraldContainerDark

// Secondary: Deep Ocean (#0B3A53) & Ice Sky (#B5E2FA)
val PacificBlueDefault = DeepOceanDefault
val PacificBlue100 = MidnightNavy300
val PacificBlue200 = DeepOcean200
val PacificBlue300 = DeepOcean300
val PacificBlue400 = DeepOcean400
val PacificBlue500 = DeepOcean300
val PacificBlue600 = DeepOcean600
val PacificBlue700 = DeepOcean700
val PacificBlue800 = IceSky500
val PacificBlue900 = IceSky800

val SageGreenSecondary = DeepOcean300
val SageGreenSecondaryLight = DeepOcean600
val SageGreenSecondaryDark = MidnightNavy300
val SageGreenContainerLight = IceSky700
val SageGreenContainerDark = DeepOcean200

// Tertiary / Highlights: Ice Sky (#B5E2FA)
val SkyBlueDefault = IceSkyDefault
val SkyBlue100 = MidnightNavy300
val SkyBlue200 = DeepOcean300
val SkyBlue300 = IceSky300
val SkyBlue400 = IceSky400
val SkyBlue500 = IceSky500
val SkyBlue600 = IceSky600
val SkyBlue700 = IceSky700
val SkyBlue800 = IceSky800
val SkyBlue900 = IceSky900

// Neutral Surfaces & Canvas: Ice White (#F3FAFF) & Midnight Navy (#061A24)
val ParchmentDefault = IceWhiteDefault
val Parchment100 = MidnightNavy300
val Parchment200 = DeepOcean300
val Parchment300 = IceWhite300
val Parchment400 = IceWhite400
val Parchment500 = IceSky800
val Parchment600 = IceWhite600
val Parchment700 = IceWhite700
val Parchment800 = IceWhiteDefault
val Parchment900 = IceWhite900

// Accent: Vibrant Teal & Ice Sky
val AmberGlowDefault = VibrantTeal500
val AmberGlow100 = MidnightNavy300
val AmberGlow200 = DeepOcean300
val AmberGlow300 = VibrantTeal300
val AmberGlow400 = VibrantTeal400
val AmberGlow500 = VibrantTeal500
val AmberGlow600 = VibrantTeal600
val AmberGlow700 = IceSky500
val AmberGlow800 = IceSky700
val AmberGlow900 = IceSky900

val GoldenrodAccent = VibrantTeal500
val GoldenrodAccentDark = VibrantTeal300
val GoldenrodAccentLight = VibrantTeal600
val GoldenrodContainer = IceSky800
val GoldenrodContainerDark = DeepOcean200

val GoldAccent = GoldenrodAccent
val GoldAccentDark = GoldenrodAccentDark
val GoldAccentLight = GoldenrodAccentLight
val GoldContainer = GoldenrodContainer

// Background & Surfaces
val LightGrayBackground = IceWhiteDefault // #F3FAFF
val SoftWhiteSurface = IceWhite900         // Pure White
val LightCanvas = IceWhiteDefault          // #F3FAFF
val LightSurface = IceWhite900             // Pure White
val LightSurfaceCard = IceWhite900         // Pure White
val LightBorder = IceSky500.copy(alpha = 0.6f)

// Text: Ultra-clear contrast with Midnight Navy & Deep Ocean
val CharcoalText = MidnightNavy300         // #061A24
val CharcoalTextSecondary = DeepOcean300   // #0B3A53
val CharcoalTextTertiary = Color(0xFF4A6B82)
val CharcoalTextMuted = Color(0xFF6B8B9E)

// Dark Theme Canvas & Surfaces (#061A24 & #0B3A53)
val DarkCanvas = MidnightNavy300           // #061A24
val DarkSurface = Color(0xFF092230)
val DarkSurfaceCard = DeepOcean300         // #0B3A53
val DarkBorder = Color(0xFF144763)

// Financial Semantic Colors
val IncomeGreen = VibrantTeal500           // #0FA3B1
val IncomeGreenSoft = IceSky800
val ExpenseRed = Color(0xFFD32F2F)
val ExpenseRedSoft = Color(0xFFFFEBEE)
val TransferBlue = DeepOcean300            // #0B3A53
val TransferBlueSoft = IceSky700
val AssetPurple = DeepOcean400
val AssetPurpleSoft = IceSky800
val LiabilityOrange = Color(0xFFE65100)
val OrangeSoft = Color(0xFFFFF3E0)
val BalanceTeal = VibrantTeal500           // #0FA3B1

// Theme Gradients based strictly on the 5-color palette
val HeroGradientPrimary = listOf(DeepOcean300, VibrantTeal500, IceSky500)
val HeroGradientDark = listOf(MidnightNavy300, DeepOcean300, Color(0xFF104D6E))
val FabGradient = listOf(DeepOcean300, VibrantTeal500)
