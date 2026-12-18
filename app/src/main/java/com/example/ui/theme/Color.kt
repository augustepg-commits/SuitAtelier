package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Giulia Modisteria Brand Palette — Derived from #A89076 (Taupe), #BAAB9C (Stone), #FEFDFB (Cream)
val GiuliaTaupeBrand = Color(0xFFA89076)
val GiuliaStoneBrand = Color(0xFFBAAB9C)
val GiuliaCreamWhite = Color(0xFFFEFDFB)

// Light Scheme Tokens
val GiuliaPrimaryLight = Color(0xFF786049)
val GiuliaOnPrimaryLight = Color(0xFFFEFDFB)
val GiuliaPrimaryContainerLight = Color(0xFFEFE4D8)
val GiuliaOnPrimaryContainerLight = Color(0xFF332417)

val GiuliaSecondaryLight = Color(0xFF8C755E)
val GiuliaOnSecondaryLight = Color(0xFFFEFDFB)
val GiuliaSecondaryContainerLight = Color(0xFFE9DFD3)
val GiuliaOnSecondaryContainerLight = Color(0xFF3B2E22)

val GiuliaTertiaryLight = Color(0xFF564333)
val GiuliaOnTertiaryLight = Color(0xFFFEFDFB)
val GiuliaTertiaryContainerLight = Color(0xFFF3E9DE)
val GiuliaOnTertiaryContainerLight = Color(0xFF2E2116)

val GiuliaBackgroundLight = Color(0xFFF8F4EE)
val GiuliaSurfaceLight = Color(0xFFFEFDFB)
val GiuliaSurfaceVariantLight = Color(0xFFECE3D8)
val GiuliaSurfaceHighLight = Color(0xFFE4D9CB)
val GiuliaOnBackgroundLight = Color(0xFF261E17)
val GiuliaOnSurfaceVariantLight = Color(0xFF64574B)
val GiuliaOutlineLight = Color(0xFFCBBDAE)
val GiuliaOutlineVariantLight = Color(0xFFE3D8CC)

// Dark Scheme Tokens
val GiuliaPrimaryDark = Color(0xFFD5BFA9)
val GiuliaOnPrimaryDark = Color(0xFF3A2B1D)
val GiuliaPrimaryContainerDark = Color(0xFF574433)
val GiuliaOnPrimaryContainerDark = Color(0xFFF4EAE0)

val GiuliaSecondaryDark = Color(0xFFC8B4A0)
val GiuliaOnSecondaryDark = Color(0xFF33271B)
val GiuliaSecondaryContainerDark = Color(0xFF4A3D30)
val GiuliaOnSecondaryContainerDark = Color(0xFFEFE5DA)

val GiuliaTertiaryDark = Color(0xFFE3D0BC)
val GiuliaOnTertiaryDark = Color(0xFF382A1E)
val GiuliaTertiaryContainerDark = Color(0xFF4D3C2E)
val GiuliaOnTertiaryContainerDark = Color(0xFFF7EFE6)

val GiuliaBackgroundDark = Color(0xFF1A1511)
val GiuliaSurfaceDark = Color(0xFF241E19)
val GiuliaSurfaceVariantDark = Color(0xFF322A23)
val GiuliaSurfaceHighDark = Color(0xFF3D342C)
val GiuliaOnBackgroundDark = Color(0xFFF6F1EA)
val GiuliaOnSurfaceVariantDark = Color(0xFFCBBFB2)
val GiuliaOutlineDark = Color(0xFF52473D)
val GiuliaOutlineVariantDark = Color(0xFF3D342B)

// Semantic Workshop Status Colors
val StatusPendingRed = Color(0xFFC62828)
val StatusPendingRedContainer = Color(0xFFFDEAEA)
val StatusReadyGreen = Color(0xFF2E7D32)
val StatusReadyGreenContainer = Color(0xFFE6F4EA)
val StatusWarningAmber = Color(0xFFB26A00)
val StatusWarningAmberContainer = Color(0xFFFFF4E0)

// Distinct Editorial Accent Palettes for Pending Order Cards
data class OrderCardAccent(
    val accent: Color,
    val headerBg: Color,
    val border: Color,
    val itemBg: Color,
    val onHeader: Color
)

val PendingOrderLightAccents = listOf(
    OrderCardAccent(
        accent = Color(0xFFA6543A),      // Terracota
        headerBg = Color(0xFFF6E6DF),
        border = Color(0xFFD5A999),
        itemBg = Color(0xFFFCF4F0),
        onHeader = Color(0xFF3E1C12)
    ),
    OrderCardAccent(
        accent = Color(0xFF355C7D),      // Azul Pizarra
        headerBg = Color(0xFFE2ECF4),
        border = Color(0xFF9CB7CE),
        itemBg = Color(0xFFF1F6FA),
        onHeader = Color(0xFF132A3E)
    ),
    OrderCardAccent(
        accent = Color(0xFF3F6F4E),      // Salvia Oliva
        headerBg = Color(0xFFE2F0E6),
        border = Color(0xFF9EC2A9),
        itemBg = Color(0xFFF2F8F4),
        onHeader = Color(0xFF163220)
    ),
    OrderCardAccent(
        accent = Color(0xFF7A4465),      // Ciruela Vino
        headerBg = Color(0xFFF2E5ED),
        border = Color(0xFFCDA7BE),
        itemBg = Color(0xFFFAF3F7),
        onHeader = Color(0xFF35182A)
    ),
    OrderCardAccent(
        accent = Color(0xFF8C6621),      // Ocre Dorado
        headerBg = Color(0xFFF7EEDF),
        border = Color(0xFFD8BE8F),
        itemBg = Color(0xFFFDF8EE),
        onHeader = Color(0xFF3A2909)
    ),
    OrderCardAccent(
        accent = Color(0xFF28696E),      // Verde Petróleo
        headerBg = Color(0xFFDFEFEF),
        border = Color(0xFF94C2C5),
        itemBg = Color(0xFFF0F8F8),
        onHeader = Color(0xFF0E2F32)
    )
)

val PendingOrderDarkAccents = listOf(
    OrderCardAccent(
        accent = Color(0xFFE49A83),      // Terracota
        headerBg = Color(0xFF3B2620),
        border = Color(0xFF7D4B3B),
        itemBg = Color(0xFF2C1E1A),
        onHeader = Color(0xFFFCE9E3)
    ),
    OrderCardAccent(
        accent = Color(0xFF8FB8DC),      // Azul Pizarra
        headerBg = Color(0xFF1F2D3A),
        border = Color(0xFF476988),
        itemBg = Color(0xFF19222B),
        onHeader = Color(0xFFE4EFFA)
    ),
    OrderCardAccent(
        accent = Color(0xFF8EC59E),      // Salvia Oliva
        headerBg = Color(0xFF1E3024),
        border = Color(0xFF447052),
        itemBg = Color(0xFF19251D),
        onHeader = Color(0xFFE3F5E8)
    ),
    OrderCardAccent(
        accent = Color(0xFFD89BC0),      // Ciruela Vino
        headerBg = Color(0xFF33212C),
        border = Color(0xFF754764),
        itemBg = Color(0xFF271B22),
        onHeader = Color(0xFFF8E7F1)
    ),
    OrderCardAccent(
        accent = Color(0xFFDFB86E),      // Ocre Dorado
        headerBg = Color(0xFF352B1B),
        border = Color(0xFF7A6132),
        itemBg = Color(0xFF282116),
        onHeader = Color(0xFFFBF0D9)
    ),
    OrderCardAccent(
        accent = Color(0xFF82C8CD),      // Verde Petróleo
        headerBg = Color(0xFF1B3032),
        border = Color(0xFF3E7074),
        itemBg = Color(0xFF162426),
        onHeader = Color(0xFFE0F5F6)
    )
)

