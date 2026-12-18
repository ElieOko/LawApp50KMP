package emy.partners.lawapp.presentation.ui

import emy.partners.lawapp.presentation.pages.explore.ExploreCardLayout
import emy.partners.lawapp.presentation.pages.explore.LibraryTypeKind

enum class CreateSelectVisual {
    Text,
    Image,
    Video,
    Audio,
    Link,
    Story,
    Live,
    Pdf,
    Book,
    Article,
    File,
    Currency,
    Quiz,
    TrueFalse,
    Open,
    Multiple,
    Notion,
    Default,
}

internal fun typeContenuVisual(name: String?): CreateSelectVisual {
    return when (name.orEmpty().trim().uppercase()) {
        "TEXTE", "TEXT" -> CreateSelectVisual.Text
        "IMAGE" -> CreateSelectVisual.Image
        "VIDEO" -> CreateSelectVisual.Video
        "AUDIO" -> CreateSelectVisual.Audio
        "LIEN", "LINK" -> CreateSelectVisual.Link
        "STORY" -> CreateSelectVisual.Story
        "LIVE" -> CreateSelectVisual.Live
        "PDF" -> CreateSelectVisual.Pdf
        else -> CreateSelectVisual.Default
    }
}

internal fun documentTypeVisual(title: String?): CreateSelectVisual {
    return when (ExploreCardLayout.typeKind(title)) {
        LibraryTypeKind.All -> CreateSelectVisual.File
        LibraryTypeKind.Pdf -> CreateSelectVisual.Pdf
        LibraryTypeKind.Audio -> CreateSelectVisual.Audio
        LibraryTypeKind.Article -> CreateSelectVisual.Article
        LibraryTypeKind.Video -> CreateSelectVisual.Video
        LibraryTypeKind.Image -> CreateSelectVisual.Image
        LibraryTypeKind.Book -> CreateSelectVisual.Book
        LibraryTypeKind.File -> CreateSelectVisual.File
    }
}

internal fun quizTypeVisual(code: String?, label: String?): CreateSelectVisual {
    val normalizedCode = code.orEmpty().trim().uppercase()
    when (normalizedCode) {
        "QCM" -> return CreateSelectVisual.Multiple
        "QCU" -> return CreateSelectVisual.Quiz
        "VRAI_FAUX", "VRAIFAUX", "TRUE_FALSE", "TRUEFALSE", "TF" -> return CreateSelectVisual.TrueFalse
        "OUVERT", "OPEN", "LIBRE" -> return CreateSelectVisual.Open
    }
    val haystack = "${code.orEmpty()} ${label.orEmpty()}".lowercase()
    return when {
        "vrai" in haystack || "faux" in haystack || "true" in haystack || "false" in haystack ->
            CreateSelectVisual.TrueFalse
        "ouvert" in haystack || "open" in haystack || "libre" in haystack -> CreateSelectVisual.Open
        "qcm" in haystack || "multi" in haystack || "plusieurs" in haystack -> CreateSelectVisual.Multiple
        "qcu" in haystack || "unique" in haystack -> CreateSelectVisual.Quiz
        else -> CreateSelectVisual.Quiz
    }
}
