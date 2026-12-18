package emy.partners.lawapp

import emy.partners.lawapp.presentation.components.basics.PickedFile
import emy.partners.lawapp.presentation.components.basics.PickedFilePreviewKind
import emy.partners.lawapp.presentation.components.basics.pickedFilePreviewKind
import emy.partners.lawapp.presentation.ui.CreateSelectVisual
import emy.partners.lawapp.presentation.ui.documentTypeVisual
import emy.partners.lawapp.presentation.ui.quizTypeVisual
import emy.partners.lawapp.presentation.ui.typeContenuVisual
import kotlin.test.Test
import kotlin.test.assertEquals

class CreateSelectAndPreviewTest {

    @Test
    fun typeContenuVisualMapsKnownKinds() {
        assertEquals(CreateSelectVisual.Text, typeContenuVisual("TEXTE"))
        assertEquals(CreateSelectVisual.Image, typeContenuVisual("IMAGE"))
        assertEquals(CreateSelectVisual.Video, typeContenuVisual("VIDEO"))
        assertEquals(CreateSelectVisual.Link, typeContenuVisual("LIEN"))
        assertEquals(CreateSelectVisual.Pdf, typeContenuVisual("PDF"))
        assertEquals(CreateSelectVisual.Default, typeContenuVisual("PODCAST"))
    }

    @Test
    fun documentTypeVisualReusesLibraryKinds() {
        assertEquals(CreateSelectVisual.Pdf, documentTypeVisual("PDF"))
        assertEquals(CreateSelectVisual.Audio, documentTypeVisual("Audio"))
        assertEquals(CreateSelectVisual.Article, documentTypeVisual("Articles"))
        assertEquals(CreateSelectVisual.Book, documentTypeVisual("Droit international public"))
        assertEquals(CreateSelectVisual.File, documentTypeVisual("Code civil"))
    }

    @Test
    fun quizTypeVisualMapsQcmTrueFalseAndOpen() {
        assertEquals(CreateSelectVisual.Multiple, quizTypeVisual("QCM", "QCM (choix unique)"))
        assertEquals(CreateSelectVisual.TrueFalse, quizTypeVisual("VRAI_FAUX", "Vrai ou faux"))
        assertEquals(CreateSelectVisual.Open, quizTypeVisual("OUVERT", "Question ouverte"))
        assertEquals(CreateSelectVisual.Quiz, quizTypeVisual("QCU", "Choix unique"))
        assertEquals(CreateSelectVisual.Quiz, quizTypeVisual("OTHER", "Autre"))
    }

    @Test
    fun pickedFilePreviewKindPrefersVisualContent() {
        assertEquals(
            PickedFilePreviewKind.Image,
            pickedFilePreviewKind(PickedFile("cover.png", "file://cover.png", "image/png")),
        )
        assertEquals(
            PickedFilePreviewKind.Pdf,
            pickedFilePreviewKind(PickedFile("cours.pdf", "file://cours.pdf", "application/pdf")),
        )
        assertEquals(
            PickedFilePreviewKind.Video,
            pickedFilePreviewKind(PickedFile("clip.mp4", "file://clip.mp4", "video/mp4")),
        )
        assertEquals(
            PickedFilePreviewKind.Other,
            pickedFilePreviewKind(PickedFile("notes.txt", "file://notes.txt", "text/plain")),
        )
    }
}
