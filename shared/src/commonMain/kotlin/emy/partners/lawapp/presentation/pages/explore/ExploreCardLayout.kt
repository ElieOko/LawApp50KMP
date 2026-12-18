package emy.partners.lawapp.presentation.pages.explore

internal enum class LibraryTypeKind {
    All,
    Pdf,
    Audio,
    Article,
    Video,
    Image,
    Book,
    File,
}

internal object ExploreCardLayout {
    const val MaxWidthDp = 180
    const val FeaturedWidthDp = 148
    const val GapDp = 8
    const val MinColumns = 2

    fun columns(availableWidthDp: Int): Int {
        val usable = availableWidthDp.coerceAtLeast(0)
        val computed = (usable + GapDp) / (152 + GapDp)
        return computed.coerceAtLeast(MinColumns)
    }

    fun cardWidthDp(availableWidthDp: Int, columnCount: Int = columns(availableWidthDp)): Int {
        if (columnCount <= 0) return MaxWidthDp
        val gaps = GapDp * (columnCount - 1)
        return ((availableWidthDp - gaps) / columnCount).coerceAtLeast(0)
    }

    fun typeKind(title: String?): LibraryTypeKind {
        val value = title.orEmpty().lowercase()
        if (value.isBlank() || "tous" in value || value == "all") return LibraryTypeKind.All
        return when {
            "pdf" in value -> LibraryTypeKind.Pdf
            "audio" in value || "son" in value || "podcast" in value -> LibraryTypeKind.Audio
            "article" in value || "texte" in value || "text" in value -> LibraryTypeKind.Article
            "video" in value || "film" in value -> LibraryTypeKind.Video
            "image" in value || "photo" in value -> LibraryTypeKind.Image
            "livre" in value || "book" in value || "droit" in value -> LibraryTypeKind.Book
            else -> LibraryTypeKind.File
        }
    }
}
