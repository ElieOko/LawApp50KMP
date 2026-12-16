package emy.partners.lawapp.presentation.share

const val LAWAPP_PLAY_STORE_URL =
    "https://play.google.com/store/apps/details?id=emy.partners.lawapp&pcampaignid=web_share"

fun lawAppInviteShareText(): String = """
Découvrez LawApp50 !

Téléchargez LawApp50, votre application pour apprendre, vous former et suivre vos activités en toute simplicité.

Rejoignez-nous dès maintenant et profitez de toutes les fonctionnalités de l'application !

Téléchargez gratuitement l'application ici :
$LAWAPP_PLAY_STORE_URL
""".trimIndent()

expect fun shareLawAppInvite(logoPng: ByteArray?)
