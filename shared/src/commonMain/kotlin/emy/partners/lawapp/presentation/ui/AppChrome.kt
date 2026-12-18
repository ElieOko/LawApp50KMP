package emy.partners.lawapp.presentation.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Hauteurs de chrome partagées entre la top bar overlay et le padding des pages. */
internal object AppChrome {
    const val HomeBarHeightDp = 92
    const val CompactBarHeightDp = 64
    const val TuckDp = 4

    fun topContentPaddingDp(
        isHome: Boolean,
        statusBarDp: Int,
        barDp: Int = CompactBarHeightDp,
        tuckDp: Int = TuckDp,
    ): Int {
        if (isHome) return 0
        return (statusBarDp + barDp - tuckDp).coerceAtLeast(0)
    }
}

internal fun tabChromeTopPadding(isHome: Boolean, statusBar: Dp): Dp =
    AppChrome.topContentPaddingDp(
        isHome = isHome,
        statusBarDp = statusBar.value.toInt(),
    ).dp
