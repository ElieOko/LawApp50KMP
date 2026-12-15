package emy.partners.lawapp.presentation.pages.explore

internal object ExploreCardLayout {
    const val MaxWidthDp = 152
    const val FeaturedWidthDp = 148
    const val GapDp = 12
    const val MinColumns = 2

    fun columns(availableWidthDp: Int): Int {
        val usable = availableWidthDp.coerceAtLeast(0)
        val computed = (usable + GapDp) / (MaxWidthDp + GapDp)
        return computed.coerceAtLeast(MinColumns)
    }

    fun cardWidthDp(availableWidthDp: Int, columnCount: Int = columns(availableWidthDp)): Int {
        if (columnCount <= 0) return MaxWidthDp
        val gaps = GapDp * (columnCount - 1)
        val raw = ((availableWidthDp - gaps) / columnCount).coerceAtLeast(0)
        return minOf(raw, MaxWidthDp)
    }
}
