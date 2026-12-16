package emy.partners.lawapp.presentation.share

const val LAWAPP_PLAY_STORE_URL =
    "https://play.google.com/store/apps/details?id=emy.partners.lawapp&pcampaignid=web_share"

fun lawAppInviteShareText(): String = """
Découvrez LAWAPP50 !

Rejoignez LAWAPP50, votre plateforme dédiée à l’évaluation, à la documentation académique et à l’information juridique.

Testez vos connaissances, accédez à des ressources documentaires de différentes facultés et explorez de nouvelles possibilités d’apprentissage.

Téléchargez gratuitement LAWAPP50 et invitez vos amis à rejoindre la communauté !

📲 $LAWAPP_PLAY_STORE_URL
""".trimIndent()

expect fun shareLawAppInvite(logoPng: ByteArray?)
