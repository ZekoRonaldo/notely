package com.example.notely.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.ui.theme.Chromatic
import com.example.notely.ui.theme.accentBrush
import com.example.notely.ui.theme.ChromaticPage
import com.example.notely.ui.theme.ChromaticSkin
import com.example.notely.ui.theme.GlassSurface
import com.example.notely.ui.theme.LocalIsDarkTheme
import com.example.notely.ui.theme.Poppins
import com.example.notely.ui.theme.chromaticSkin

/**
 * The frame every secondary screen in Chromatic Studio sits in: the page gradient, a glass back
 * button, the screen's title and an optional action on the right. The screens themselves are
 * unchanged; this is the chrome they are drawn inside.
 */
@Composable
fun ChromaticScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val dark = LocalIsDarkTheme.current
    val skin = chromaticSkin(dark)
    ChromaticPage(skin) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(skin.glassStrong.copy(alpha = if (dark) 0.9f else 1f))
                            .border(1.dp, skin.glassBorder, CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = skin.ink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        lineHeight = 26.sp,
                        color = skin.ink
                    )
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            fontFamily = Poppins,
                            fontSize = 11.sp,
                            color = skin.inkSoft
                        )
                    }
                }
                actions()
            }
            content(PaddingValues(0.dp))
        }
    }
}

/**
 * One group on a settings-style screen: a glass card with a title above it. It is the same surface
 * the notes list uses, so the whole app reads as one product.
 */
@Composable
fun ChromaticGroup(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = LocalIsDarkTheme.current
    val skin = chromaticSkin(dark)
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                title.uppercase(),
                fontFamily = Poppins,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.1.sp,
                color = skin.inkFaint,
                modifier = Modifier.padding(start = 6.dp, bottom = 7.dp)
            )
        }
        GlassSurface(skin = skin, shape = RoundedCornerShape(26.dp)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) { content() }
        }
    }
}

/** A row of the same look, for a label with its value or control on the right. */
@Composable
fun ChromaticRow(
    title: String,
    detail: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val dark = LocalIsDarkTheme.current
    val skin = chromaticSkin(dark)
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontFamily = Poppins,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = skin.ink
            )
            if (detail != null) {
                Text(
                    detail,
                    fontFamily = Poppins,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = skin.inkSoft
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/** A chip in the app's own language, used where the screens pick one option from a few. */
@Composable
fun ChromaticChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val dark = LocalIsDarkTheme.current
    val skin = chromaticSkin(dark)
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .clip(shape)
            .then(
                if (selected) Modifier
                    .shadow(8.dp, shape, ambientColor = Chromatic.ElectricViolet.copy(alpha = 0.45f), spotColor = Chromatic.ElectricViolet.copy(alpha = 0.45f))
                    .background(skin.accentBrush())
                else Modifier
                    .background(skin.chip.copy(alpha = if (dark) 0.6f else 1f))
                    .border(1.dp, if (dark) skin.glassBorder else Color(0xFFE9E1FF), shape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            label,
            fontFamily = Poppins,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 11.5.sp,
            color = if (selected) Color.White else skin.chipInk
        )
    }
}

/** One destination in the drawer: a rounded row, gradient tint when it is the one you are on. */
@Composable
fun ChromaticDrawerItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val dark = LocalIsDarkTheme.current
    val skin = chromaticSkin(dark)
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .clip(shape)
            .then(
                if (selected) Modifier
                    .shadow(10.dp, shape, ambientColor = Chromatic.ElectricViolet.copy(alpha = 0.4f), spotColor = Chromatic.ElectricViolet.copy(alpha = 0.4f))
                    .background(skin.accentBrush())
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) Color.White else skin.accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(14.dp))
        Text(
            label,
            fontFamily = Poppins,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 14.sp,
            color = if (selected) Color.White else skin.ink
        )
    }
}

/**
 * The app's chip, in the signature the settings screen already calls, so every choice row in the
 * app is the same pill without rewriting the screen.
 */
@Composable
fun ChromaticFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit
) {
    val dark = LocalIsDarkTheme.current
    val skin = chromaticSkin(dark)
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .clip(shape)
            .then(
                if (selected) Modifier
                    .shadow(8.dp, shape, ambientColor = Chromatic.ElectricViolet.copy(alpha = 0.45f), spotColor = Chromatic.ElectricViolet.copy(alpha = 0.45f))
                    .background(skin.accentBrush())
                else Modifier
                    .background(skin.chip.copy(alpha = if (dark) 0.6f else 1f))
                    .border(1.dp, if (dark) skin.glassBorder else Color(0xFFE9E1FF), shape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides (if (selected) Color.White else skin.chipInk)
        ) { label() }
    }
}
