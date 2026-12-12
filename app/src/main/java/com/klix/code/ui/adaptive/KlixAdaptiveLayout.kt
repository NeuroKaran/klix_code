package com.klix.code.ui.adaptive

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class KlixWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

enum class KlixHeightClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

@Immutable
data class KlixWindowSpec(
    val widthDp: Dp,
    val heightDp: Dp,
    val widthClass: KlixWidthClass,
    val heightClass: KlixHeightClass
) {
    val isLandscape: Boolean get() = widthDp > heightDp
    val isCompactWidth: Boolean get() = widthClass == KlixWidthClass.COMPACT
    val isCompactHeight: Boolean get() = heightClass == KlixHeightClass.COMPACT
    val useTwoPane: Boolean get() = widthClass != KlixWidthClass.COMPACT
    val useSplitWorkspace: Boolean get() = widthClass == KlixWidthClass.EXPANDED
    val isTabletViewport: Boolean get() = widthClass != KlixWidthClass.COMPACT && !isCompactHeight

    companion object {
        fun fromDimensions(widthDp: Dp, heightDp: Dp): KlixWindowSpec {
            val wClass = when {
                widthDp < 600.dp -> KlixWidthClass.COMPACT
                widthDp < 840.dp -> KlixWidthClass.MEDIUM
                else -> KlixWidthClass.EXPANDED
            }
            val hClass = when {
                heightDp < 480.dp -> KlixHeightClass.COMPACT
                heightDp < 900.dp -> KlixHeightClass.MEDIUM
                else -> KlixHeightClass.EXPANDED
            }
            return KlixWindowSpec(
                widthDp = widthDp,
                heightDp = heightDp,
                widthClass = wClass,
                heightClass = hClass
            )
        }
    }
}

val LocalKlixWindowSpec = compositionLocalOf<KlixWindowSpec?> { null }

@Composable
fun rememberKlixWindowSpec(): KlixWindowSpec {
    LocalKlixWindowSpec.current?.let { return it }
    val config = LocalConfiguration.current
    return KlixWindowSpec.fromDimensions(
        widthDp = config.screenWidthDp.dp,
        heightDp = config.screenHeightDp.dp
    )
}

@Composable
fun KlixAdaptiveRoot(
    modifier: Modifier = Modifier,
    content: @Composable (KlixWindowSpec) -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val spec = KlixWindowSpec.fromDimensions(
            widthDp = maxWidth,
            heightDp = maxHeight
        )
        CompositionLocalProvider(LocalKlixWindowSpec provides spec) {
            content(spec)
        }
    }
}

