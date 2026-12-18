package emy.partners.lawapp

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.runtime.snapshots.SnapshotStateList
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.ScreenKey
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.CurrentScreen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import emy.partners.lawapp.data.Constants
import emy.partners.lawapp.data.local.AppPreferences
import emy.partners.lawapp.data.remote.AppFailureReporter
import emy.partners.lawapp.data.remote.auth.AuthRepository
import emy.partners.lawapp.data.session.UserDataScope
import emy.partners.lawapp.data.remote.evaluation.EvaluationRepository
import emy.partners.lawapp.data.remote.notification.NotificationRepository
import emy.partners.lawapp.data.remote.quiz.QuizSummary
import emy.partners.lawapp.domain.models.ContentDestination
import emy.partners.lawapp.domain.models.EvaluationDAO
import emy.partners.lawapp.domain.models.EvaluationSession
import emy.partners.lawapp.domain.models.EvaluationStatus
import emy.partners.lawapp.domain.models.UserGeneratedContent
import emy.partners.lawapp.domain.models.UserGeneratedContentDraft
import emy.partners.lawapp.presentation.components.basics.LawAppBottomBar
import emy.partners.lawapp.presentation.components.basics.LawAppBottomBarItem
import emy.partners.lawapp.presentation.components.basics.TopBarCustom
import emy.partners.lawapp.presentation.pages.ProfilPage
import emy.partners.lawapp.presentation.pages.auth.AuthActions
import emy.partners.lawapp.presentation.pages.auth.AuthMessageDialog
import emy.partners.lawapp.presentation.pages.auth.AuthRequiredPanel
import emy.partners.lawapp.presentation.pages.auth.LocalAuthActions
import emy.partners.lawapp.presentation.pages.auth.LoginPage
import emy.partners.lawapp.presentation.pages.auth.PartnerRequestPage
import emy.partners.lawapp.presentation.pages.auth.PrivacyPolicyPage
import emy.partners.lawapp.presentation.pages.auth.OtpPurpose
import emy.partners.lawapp.presentation.pages.auth.OtpVerificationPage
import emy.partners.lawapp.presentation.pages.auth.ResetPasswordPage
import emy.partners.lawapp.presentation.pages.auth.RecoveryAccountPage
import emy.partners.lawapp.presentation.pages.auth.RecoveryContactType
import emy.partners.lawapp.presentation.pages.auth.RegisterPage
import emy.partners.lawapp.presentation.pages.content.ContentCreatePage
import emy.partners.lawapp.presentation.pages.explore.ExploreDetailPage
import emy.partners.lawapp.presentation.pages.explore.ExploreDocumentPage
import emy.partners.lawapp.presentation.pages.explore.ExplorePage
import emy.partners.lawapp.presentation.pages.home.HomePage
import emy.partners.lawapp.presentation.pages.home.isHomeTabReselect
import emy.partners.lawapp.data.remote.teacher.TeacherRepository
import emy.partners.lawapp.presentation.pages.session.ClassroomPage
import emy.partners.lawapp.presentation.pages.session.EvaluationCorrectionPage
import emy.partners.lawapp.presentation.pages.session.EvaluationCreatePage
import emy.partners.lawapp.presentation.pages.session.EvaluationDetailPage
import emy.partners.lawapp.presentation.pages.session.EvaluationPage
import emy.partners.lawapp.presentation.pages.session.EvaluationTakePage
import emy.partners.lawapp.presentation.pages.session.NotificationsPage
import emy.partners.lawapp.presentation.pages.session.QuizCreatePage
import emy.partners.lawapp.presentation.pages.session.QuizPage
import emy.partners.lawapp.presentation.pages.session.QuizPlayPage
import emy.partners.lawapp.presentation.pages.session.SessionHistoryPage
import emy.partners.lawapp.presentation.settings.AppUiController
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import emy.partners.lawapp.presentation.settings.ProvideAppLocale
import emy.partners.lawapp.presentation.themes.lawAppColorScheme
import emy.partners.lawapp.presentation.themes.tekoTypography
import emy.partners.lawapp.presentation.ui.ProvideNoRipple
import emy.partners.lawapp.presentation.ui.tabChromeTopPadding
import emy.partners.lawapp.presentation.media.createAppImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.liquid
import io.github.fletchmckee.liquid.rememberLiquidState
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.discovery
import lawapp.shared.generated.resources.eval_members_only_message
import lawapp.shared.generated.resources.eval_members_only_title
import lawapp.shared.generated.resources.house
import lawapp.shared.generated.resources.justice
import lawapp.shared.generated.resources.profil
import lawapp.shared.generated.resources.quiz
import lawapp.shared.generated.resources.quiz_members_only_message
import lawapp.shared.generated.resources.quiz_members_only_title
import lawapp.shared.generated.resources.action_ok
import lawapp.shared.generated.resources.error_unexpected_title
import lawapp.shared.generated.resources.partner_become
import lawapp.shared.generated.resources.partner_required_message
import lawapp.shared.generated.resources.partner_required_pending_message
import lawapp.shared.generated.resources.partner_request_pending_title
import lawapp.shared.generated.resources.session
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource


private data class TopLevelDestination(
    val kind: TopLevelDestinationKind,
    val name: String,
    val icon: ImageVector,
)

private enum class TopLevelDestinationKind {
    Home,
    Explore,
    Evaluation,
    Quiz,
    Profile,
}

private class LawAppNavigationContext(
    val contentPadding: PaddingValues,
    val state: LawAppState,
    val returnToTab: (TopLevelDestinationKind) -> Unit,
) {
    val evaluations: List<EvaluationSession>
        get() {
            val remote = EvaluationRepository.cachedSessions()
            val remoteIds = remote.map { it.id }.toSet()
            return remote + state.createdEvaluations.filter { it.id !in remoteIds }
        }
    val createdContents: List<UserGeneratedContent>
        get() = state.createdContents
}

private val LocalLawAppNavigationContext = staticCompositionLocalOf<LawAppNavigationContext> {
    error("No LawAppNavigationContext provided")
}

private class LawAppState(
    val createdEvaluations: SnapshotStateList<EvaluationSession>,
    val createdContents: SnapshotStateList<UserGeneratedContent>,
) {
    private val pageScrollStates = mutableStateMapOf<String, ScrollState>()
    val tabScreens: Map<TopLevelDestinationKind, LawAppScreen> = mapOf(
        TopLevelDestinationKind.Home to HomeScreen(),
        TopLevelDestinationKind.Explore to ExploreScreen(),
        TopLevelDestinationKind.Evaluation to EvaluationScreen(),
        TopLevelDestinationKind.Quiz to QuizScreen(),
        TopLevelDestinationKind.Profile to ProfileScreen(),
    )
    val visitedTabs = mutableStateListOf(TopLevelDestinationKind.Home)

    var currentPageState by mutableStateOf<LawAppPageState?>(null)
    var homeRefreshTick by mutableStateOf(0)
        private set

    fun requestHomeRefresh() {
        homeRefreshTick += 1
    }

    fun scrollStateFor(pageKey: String): ScrollState =
        pageScrollStates.getOrPut(pageKey) { ScrollState(initial = 0) }

    fun screenFor(kind: TopLevelDestinationKind): LawAppScreen = tabScreens.getValue(kind)

    fun isTabRoot(screen: Screen): Boolean = tabScreens.values.any { it === screen }

    fun visit(kind: TopLevelDestinationKind) {
        if (kind !in visitedTabs) visitedTabs.add(kind)
    }
}

private data class LawAppPageState(
    val key: String,
    val topLevelDestinationKind: TopLevelDestinationKind,
    val scrollState: ScrollState,
)

private interface LawAppScreen : Screen {
    val topLevelDestinationKind: TopLevelDestinationKind
    val pageStateKey: String
    val showsAppChrome: Boolean get() = true
    val locksAppNavigation: Boolean get() = false
}

private abstract class UniqueLawAppScreen : LawAppScreen {
    override val key: ScreenKey = uniqueScreenKey
}

private class HomeScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Home
    override val pageStateKey: String = "home"

    @Composable
    override fun Content() {
        val context = LocalLawAppNavigationContext.current
        val navigator = LocalNavigator.currentOrThrow
        rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        HomePage(
            modifier = Modifier.padding(bottom = context.contentPadding.calculateBottomPadding()),
            isActive = navigator.lastItem === this,
            createdContents = context.createdContents,
            homeRefreshTick = context.state.homeRefreshTick,
        )
    }
}

private class ExploreScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Explore
    override val pageStateKey: String = "explore"

    @Composable
    override fun Content() {
        ExploreRootContent(pageStateKey)
    }
}

private data class ContentCreateScreen(
    val initialDestination: ContentDestination
) : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind =
        if (initialDestination == ContentDestination.Home) {
            TopLevelDestinationKind.Home
        } else {
            TopLevelDestinationKind.Explore
        }
    override val pageStateKey: String = "content/create/${initialDestination.name.lowercase()}"
    // Page individuelle : pas de topbar / bottombar / fond justice.
    override val showsAppChrome: Boolean = false

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalLawAppNavigationContext.current
        rememberPageScrollState(pageStateKey, topLevelDestinationKind)

        ContentCreatePage(
            modifier = Modifier.fillMaxSize(),
            initialDestination = initialDestination,
            onBack = { navigator.pop() },
            onRequestPartnership = { navigator.replace(PartnerRequestScreen()) },
            onCreateQuiz = { navigator.push(QuizCreateScreen()) },
            onPublish = { draft ->
                // Pas d'ajout local : le contenu apparait sur Home apres pull-to-refresh.
                context.returnToTab(
                    if (draft.destination == ContentDestination.Home) {
                        TopLevelDestinationKind.Home
                    } else {
                        TopLevelDestinationKind.Explore
                    }
                )
            }
        )
    }
}

private data class ExploreDocumentScreen(val documentId: Long) : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Explore
    override val pageStateKey: String = "explore/document/$documentId"
    override val showsAppChrome: Boolean = false

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        ExploreDocumentPage(
            documentId = documentId,
            modifier = Modifier.fillMaxSize(),
            onBack = { navigator.pop() },
        )
    }
}

private data class ExploreDetailScreen(val blogId: Long) : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Explore
    override val pageStateKey: String = "explore/detail/$blogId"

    @Composable
    override fun Content() {
        val context = LocalLawAppNavigationContext.current
        val navigator = LocalNavigator.currentOrThrow
        val blog = Constants.blog.firstOrNull { it.id == blogId }

        if (blog == null) {
            ExploreRootContent("explore")
            return
        }

        val scrollVertical = rememberPageScrollState(pageStateKey, topLevelDestinationKind)

        ExploreDetailPage(
            blog = blog,
            modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
            onBack = { navigator.pop() },
            scrollVertical = scrollVertical,
        )
    }
}

private class EvaluationScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Evaluation
    override val pageStateKey: String = "evaluation"

    @Composable
    override fun Content() {
        EvaluationRootContent(pageStateKey)
    }
}

private data class EvaluationDetailScreen(val evaluationId: Long) : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Evaluation
    override val pageStateKey: String = "evaluation/detail/$evaluationId"

    @Composable
    override fun Content() {
        val context = LocalLawAppNavigationContext.current
        val navigator = LocalNavigator.currentOrThrow
        val evaluation = context.evaluations.firstOrNull { it.id == evaluationId }

        if (evaluation == null) {
            EvaluationRootContent("evaluation")
            return
        }

        val scrollVertical = rememberPageScrollState(pageStateKey, topLevelDestinationKind)

        EvaluationDetailPage(
            evaluation = evaluation,
            modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
            isTeacher = AuthRepository.currentSession?.profile?.isTeacher == true,
            onBack = { navigator.pop() },
            onContinue = { navigator.replaceAll(EvaluationTakeScreen(evaluationId)) },
            onCorrect = { navigator.push(EvaluationCorrectionScreen(evaluationId)) },
            scrollVertical = scrollVertical,
        )
    }
}

private class EvaluationCreateScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Evaluation
    override val pageStateKey: String = "evaluation/create"

    @Composable
    override fun Content() {
        val context = LocalLawAppNavigationContext.current
        val navigator = LocalNavigator.currentOrThrow
        val scrollVertical = rememberPageScrollState(pageStateKey, topLevelDestinationKind)

        EvaluationCreatePage(
            modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
            onBack = { navigator.pop() },
            onSave = { evaluation ->
                context.state.createdEvaluations.add(evaluation.toSession(context.state.createdEvaluations.size))
                navigator.pop()
            },
            scrollVertical = scrollVertical,
        )
    }
}

private class QuizCreateScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Quiz
    override val pageStateKey: String = "quiz/create"

    @Composable
    override fun Content() {
        val context = LocalLawAppNavigationContext.current
        val navigator = LocalNavigator.currentOrThrow
        val scrollVertical = rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        if (AuthRepository.currentSession?.profile?.canCreateQuizzes != true) {
            QuizPage(
                modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
                onQuizClick = { quiz: QuizSummary -> navigator.replace(QuizPlayScreen(quiz.id)) },
                canCreateQuizzes = false,
                scrollVertical = scrollVertical,
            )
            return
        }
        QuizCreatePage(
            modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
            onBack = { navigator.pop() },
            onCreated = { navigator.pop() },
            scrollVertical = scrollVertical,
        )
    }
}

private class ClassroomScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Evaluation
    override val pageStateKey: String = "evaluation/classrooms"

    @Composable
    override fun Content() {
        val context = LocalLawAppNavigationContext.current
        val navigator = LocalNavigator.currentOrThrow
        val scrollVertical = rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        if (!TeacherRepository.isTeacherAuthorized()) {
            EvaluationRootContent("evaluation")
            return
        }
        ClassroomPage(
            modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
            onBack = { navigator.pop() },
            scrollVertical = scrollVertical,
        )
    }
}

private class SessionHistoryScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Evaluation
    override val pageStateKey: String = "evaluation/history"

    @Composable
    override fun Content() {
        val context = LocalLawAppNavigationContext.current
        val navigator = LocalNavigator.currentOrThrow
        val scrollVertical = rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        SessionHistoryPage(
            modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
            onBack = { navigator.pop() },
            onEvaluationClick = { navigator.push(EvaluationDetailScreen(it.id)) },
            onQuizClick = { navigator.push(QuizPlayScreen(it)) },
            scrollVertical = scrollVertical,
        )
    }
}

private data class EvaluationCorrectionScreen(val evaluationId: Long) : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Evaluation
    override val pageStateKey: String = "evaluation/correction/$evaluationId"

    @Composable
    override fun Content() {
        val context = LocalLawAppNavigationContext.current
        val navigator = LocalNavigator.currentOrThrow
        val evaluation = context.evaluations.firstOrNull { it.id == evaluationId }
        if (evaluation == null || !TeacherRepository.isTeacherAuthorized()) {
            EvaluationRootContent("evaluation")
            return
        }
        val scrollVertical = rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        EvaluationCorrectionPage(
            evaluation = evaluation,
            modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
            onBack = { navigator.pop() },
            scrollVertical = scrollVertical,
        )
    }
}

private class QuizScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Quiz
    override val pageStateKey: String = "quiz"

    @Composable
    override fun Content() {
        val context = LocalLawAppNavigationContext.current
        val navigator = LocalNavigator.currentOrThrow
        val authActions = LocalAuthActions.current
        val scrollVertical = rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        val session = AuthRepository.currentSession
        val isLoggedIn = !session?.accessToken.isNullOrBlank()

        if (!isLoggedIn) {
            AuthRequiredPanel(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = context.contentPadding.calculateTopPadding())
                    .padding(horizontal = 14.dp),
                title = stringResource(Res.string.quiz_members_only_title),
                message = stringResource(Res.string.quiz_members_only_message),
                onLogin = authActions.openLogin,
            )
        } else {
            QuizPage(
                modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
                onQuizClick = { quiz: QuizSummary -> navigator.push(QuizPlayScreen(quiz.id)) },
                onCreateClick = {
                    if (session.profile?.canCreateQuizzes == true) {
                        navigator.push(QuizCreateScreen())
                    }
                },
                canCreateQuizzes = session.profile?.canCreateQuizzes == true,
                scrollVertical = scrollVertical,
            )
        }
    }
}

private class NotificationsScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Home
    override val pageStateKey: String = "notifications"
    override val showsAppChrome: Boolean = false

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scrollVertical = rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        NotificationsPage(
            modifier = Modifier.fillMaxSize(),
            onBack = { navigator.pop() },
            onOpenEvaluation = { evaluationId -> navigator.push(EvaluationDetailScreen(evaluationId)) },
            onOpenQuiz = { quizId -> navigator.push(QuizPlayScreen(quizId)) },
            onOpenPartner = { navigator.push(PartnerRequestScreen()) },
            scrollVertical = scrollVertical,
        )
    }
}

private data class QuizPlayScreen(val quizId: Long) : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Quiz
    override val pageStateKey: String = "quiz/play/$quizId"

    @Composable
    override fun Content() {
        val context = LocalLawAppNavigationContext.current
        val navigator = LocalNavigator.currentOrThrow
        val scrollVertical = rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        QuizPlayPage(
            quizId = quizId,
            modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
            onBack = { navigator.pop() },
            scrollVertical = scrollVertical,
        )
    }
}

private data class EvaluationTakeScreen(val evaluationId: Long) : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Evaluation
    override val pageStateKey: String = "evaluation/take/$evaluationId"
    override val showsAppChrome: Boolean = false
    override val locksAppNavigation: Boolean = true

    @Composable
    override fun Content() {
        val context = LocalLawAppNavigationContext.current
        val navigator = LocalNavigator.currentOrThrow
        val scrollVertical = rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        EvaluationTakePage(
            evaluationId = evaluationId,
            modifier = Modifier.fillMaxSize(),
            onExitAllowed = {
                if (navigator.canPop) navigator.pop() else context.returnToTab(TopLevelDestinationKind.Evaluation)
            },
            onSubmitted = {
                context.returnToTab(TopLevelDestinationKind.Evaluation)
            },
            scrollVertical = scrollVertical,
        )
    }
}

private class ProfileScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Profile
    override val pageStateKey: String = "profile"

    @Composable
    override fun Content() {
        val context = LocalLawAppNavigationContext.current
        val authActions = LocalAuthActions.current
        val navigator = LocalNavigator.currentOrThrow
        val scrollVertical = rememberPageScrollState(pageStateKey, topLevelDestinationKind)

        val sessionEpoch by UserDataScope.epoch.collectAsState()
        val session = remember(sessionEpoch.generation) { AuthRepository.currentSession }
        ProfilPage(
            modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
            scrollVertical = scrollVertical,
            session = session,
            onConnectClick = authActions.openLogin,
            onOpenSecurityEngagement = { navigator.push(SecurityEngagementScreen()) },
            onOpenPartnerRequest = { navigator.push(PartnerRequestScreen()) },
        )
    }
}

private class PartnerRequestScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Profile
    override val pageStateKey: String = "settings/partner-request"
    override val showsAppChrome: Boolean = false

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        PartnerRequestPage(onBack = { navigator.pop() })
    }
}

private class SecurityEngagementScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Profile
    override val pageStateKey: String = "settings/security-engagement"
    override val showsAppChrome: Boolean = false

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        PrivacyPolicyPage(onBack = { navigator.pop() })
    }
}

private class LoginScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Profile
    override val pageStateKey: String = "auth/login"
    override val showsAppChrome: Boolean = false

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        rememberPageScrollState(pageStateKey, topLevelDestinationKind)

        val context = LocalLawAppNavigationContext.current
        LoginPage(
            onBack = { navigator.pop() },
            onRegisterClick = { navigator.push(RegisterScreen()) },
            onForgotPasswordClick = { navigator.push(RecoveryAccountScreen()) },
            onGoogleClick = { context.returnToTab(TopLevelDestinationKind.Home) },
            onLoginSuccess = { context.returnToTab(TopLevelDestinationKind.Home) },
        )
    }
}

private class RegisterScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Profile
    override val pageStateKey: String = "auth/register"
    override val showsAppChrome: Boolean = false

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        rememberPageScrollState(pageStateKey, topLevelDestinationKind)

        val context = LocalLawAppNavigationContext.current
        RegisterPage(
            onBack = { navigator.pop() },
            onLoginClick = { navigator.pop() },
            onGoogleClick = { context.returnToTab(TopLevelDestinationKind.Home) },
            onRegisterSuccess = { email ->
                navigator.replace(
                    OtpVerificationScreen(
                        contactType = RecoveryContactType.Email,
                        contactValue = email,
                    )
                )
            },
        )
    }
}

private class RecoveryAccountScreen : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Profile
    override val pageStateKey: String = "auth/recovery"
    override val showsAppChrome: Boolean = false

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        rememberPageScrollState(pageStateKey, topLevelDestinationKind)

        RecoveryAccountPage(
            onBack = { navigator.pop() },
            onContinueClick = { contactType, value ->
                navigator.push(
                    OtpVerificationScreen(
                        contactType = contactType,
                        contactValue = value,
                        purpose = OtpPurpose.PasswordReset,
                    )
                )
            },
        )
    }
}

private data class OtpVerificationScreen(
    val contactType: RecoveryContactType,
    val contactValue: String,
    val purpose: OtpPurpose = OtpPurpose.Account,
) : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Profile
    override val pageStateKey: String = "auth/otp/${purpose.name.lowercase()}/${contactType.name.lowercase()}"
    override val showsAppChrome: Boolean = false

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        val destinationLabel = contactValue

        OtpVerificationPage(
            identifier = contactValue,
            destinationLabel = destinationLabel,
            purpose = purpose,
            onBack = { navigator.pop() },
            onVerifySuccess = { code ->
                if (purpose == OtpPurpose.PasswordReset) {
                    navigator.push(ResetPasswordScreen(identifier = contactValue, code = code))
                } else {
                    navigator.popUntil { it is LoginScreen || it is ProfileScreen }
                }
            },
        )
    }
}

private data class ResetPasswordScreen(
    val identifier: String,
    val code: String,
) : UniqueLawAppScreen() {
    override val topLevelDestinationKind: TopLevelDestinationKind = TopLevelDestinationKind.Profile
    override val pageStateKey: String = "auth/reset-password"
    override val showsAppChrome: Boolean = false

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        rememberPageScrollState(pageStateKey, topLevelDestinationKind)
        ResetPasswordPage(
            identifier = identifier,
            code = code,
            onBack = { navigator.pop() },
            onResetSuccess = {
                navigator.popUntil { it is LoginScreen }
                if (navigator.lastItem !is LoginScreen) {
                    navigator.replaceAll(LoginScreen())
                }
            },
        )
    }
}

@Composable
private fun ExploreRootContent(pageStateKey: String) {
    val context = LocalLawAppNavigationContext.current
    val navigator = LocalNavigator.currentOrThrow
    val scrollVertical = rememberPageScrollState(pageStateKey, TopLevelDestinationKind.Explore)

    ExplorePage(
        modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
        scrollVertical = scrollVertical,
        createdContents = context.createdContents,
        onBlogClick = { navigator.push(ExploreDetailScreen(it.id)) },
        onDocumentClick = { navigator.push(ExploreDocumentScreen(it.id)) },
    )
}

@Composable
private fun EvaluationRootContent(pageStateKey: String) {
    val context = LocalLawAppNavigationContext.current
    val navigator = LocalNavigator.currentOrThrow
    val authActions = LocalAuthActions.current
    val scrollVertical = rememberPageScrollState(pageStateKey, TopLevelDestinationKind.Evaluation)
    val session = AuthRepository.currentSession
    val isLoggedIn = !session?.accessToken.isNullOrBlank()
    val isTeacher = session?.profile?.isTeacher == true
    val canCreate = isLoggedIn && isTeacher

    if (!isLoggedIn) {
        AuthRequiredPanel(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = context.contentPadding.calculateTopPadding())
                .padding(horizontal = 14.dp),
                title = stringResource(Res.string.eval_members_only_title),
                message = stringResource(Res.string.eval_members_only_message),
            onLogin = authActions.openLogin,
        )
    } else {
        EvaluationPage(
            modifier = Modifier.padding(top = context.contentPadding.calculateTopPadding()),
            onEvaluationClick = { navigator.push(EvaluationDetailScreen(it.id)) },
            onCreateClick = {
                if (isTeacher) navigator.push(EvaluationCreateScreen())
            },
            onOpenClassrooms = {
                if (isTeacher) navigator.push(ClassroomScreen())
            },
            onOpenHistory = { navigator.push(SessionHistoryScreen()) },
            canCreateEvaluations = canCreate,
            scrollVertical = scrollVertical,
        )
    }
}

@Composable
private fun rememberPageScrollState(
    pageStateKey: String,
    topLevelDestinationKind: TopLevelDestinationKind,
): ScrollState {
    val context = LocalLawAppNavigationContext.current
    val navigator = LocalNavigator.currentOrThrow
    val scrollState = remember(pageStateKey) {
        context.state.scrollStateFor(pageStateKey)
    }
    val isActivePage = (navigator.lastItem as? LawAppScreen)?.pageStateKey == pageStateKey

    DisposableEffect(isActivePage, context.state, pageStateKey, topLevelDestinationKind, scrollState) {
        if (isActivePage) {
            context.state.currentPageState = LawAppPageState(
                key = pageStateKey,
                topLevelDestinationKind = topLevelDestinationKind,
                scrollState = scrollState,
            )
        }
        onDispose {
            if (context.state.currentPageState?.key == pageStateKey) {
                context.state.currentPageState = null
            }
        }
    }

    return scrollState
}

@Composable
private fun RedirectIfEvaluationLocked(navigator: Navigator) {
    val lockedEvaluationId = EvaluationRepository.activeAttemptEvaluationId()
    val current = navigator.lastItem
    LaunchedEffect(lockedEvaluationId, current) {
        if (lockedEvaluationId == null) return@LaunchedEffect
        val alreadyOnLockedExam = current is EvaluationTakeScreen &&
            current.evaluationId == lockedEvaluationId
        if (!alreadyOnLockedExam) {
            navigator.replaceAll(EvaluationTakeScreen(lockedEvaluationId))
        }
    }
}

@Composable
@Preview(showBackground = true)
fun App() {
    setSingletonImageLoaderFactory { context -> createAppImageLoader(context) }
    val liquidState = rememberLiquidState()
    val createdEvaluations = remember { mutableStateListOf<EvaluationSession>() }
    val createdContents = remember { mutableStateListOf<UserGeneratedContent>() }
    val sessionEpoch by UserDataScope.epoch.collectAsState()
    LaunchedEffect(sessionEpoch.generation) {
        createdEvaluations.clear()
        createdContents.clear()
    }
    val appState = remember(createdEvaluations, createdContents) {
        LawAppState(createdEvaluations, createdContents)
    }
    var uiSettings by remember { mutableStateOf(AppPreferences.load()) }
    val uiController = remember(uiSettings) {
        AppUiController(
            settings = uiSettings,
            updateSettings = { next ->
                AppPreferences.save(next)
                uiSettings = next
            }
        )
    }
    val colorScheme = lawAppColorScheme(uiSettings.darkMode)
    val defaultTopBarScrollState = rememberScrollState()
    var partnerGateVisible by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalAppUiController provides uiController) {
        ProvideAppLocale(uiSettings.language) {
        val partnerTitle = stringResource(Res.string.partner_become)
        val partnerMessage = stringResource(Res.string.partner_required_message)
        val partnerPendingTitle = stringResource(Res.string.partner_request_pending_title)
        val partnerPendingMessage = stringResource(Res.string.partner_required_pending_message)
        val actionOk = stringResource(Res.string.action_ok)
        val unexpectedTitle = stringResource(Res.string.error_unexpected_title)
        val unexpectedError by AppFailureReporter.message.collectAsState()
        val topLevelDestinations = listOf(
            TopLevelDestination(TopLevelDestinationKind.Home, stringResource(Res.string.house), Icons.Outlined.Home),
            TopLevelDestination(TopLevelDestinationKind.Explore, stringResource(Res.string.discovery), Icons.Outlined.Explore),
            TopLevelDestination(TopLevelDestinationKind.Evaluation, stringResource(Res.string.session), Icons.Outlined.FactCheck),
            TopLevelDestination(TopLevelDestinationKind.Quiz, stringResource(Res.string.quiz), Icons.Outlined.Quiz),
            TopLevelDestination(TopLevelDestinationKind.Profile, stringResource(Res.string.profil), Icons.Outlined.Person),
        )
        MaterialTheme(
            colorScheme = colorScheme,
            typography = tekoTypography()
        ) {
            ProvideNoRipple {
            Navigator(
                remember {
                    EvaluationRepository.activeAttemptEvaluationId()
                        ?.let { EvaluationTakeScreen(it) }
                        ?: appState.screenFor(TopLevelDestinationKind.Home)
                },
                onBackPressed = { screen ->
                    (screen as? LawAppScreen)?.locksAppNavigation != true
                },
            ) { navigator ->
                var pendingPartnerRequest by remember {
                    mutableStateOf(AuthRepository.cachedPartnerRequest()?.isPending == true)
                }
                LaunchedEffect(partnerGateVisible) {
                    if (partnerGateVisible) {
                        pendingPartnerRequest =
                            AuthRepository.cachedPartnerRequest()?.isPending == true
                        AuthRepository.loadPartnerRequest(forceRefresh = true).onSuccess { current ->
                            pendingPartnerRequest = current?.isPending == true
                        }
                    }
                }
                val lastScreen = navigator.lastItem as? LawAppScreen
                val selectedTopLevel = lastScreen?.topLevelDestinationKind ?: TopLevelDestinationKind.Home
                val showingTabRoot = appState.isTabRoot(navigator.lastItem)
                val isFullScreenOverlay = lastScreen != null &&
                    (!lastScreen.showsAppChrome || lastScreen.locksAppNavigation)
                val topBarScrollState = appState.currentPageState?.scrollState ?: defaultTopBarScrollState
                val isHomeChrome = selectedTopLevel == TopLevelDestinationKind.Home
                val notifications by NotificationRepository.items.collectAsState()
                val unreadNotifications = notifications.count {
                    !it.read && !it.id.startsWith("partner-pending-")
                }
                var scaffoldPadding by remember { mutableStateOf(PaddingValues()) }
                val goToTab: (TopLevelDestinationKind) -> Unit = { kind ->
                    appState.visit(kind)
                    navigator.goToKeptTab(appState.screenFor(kind))
                }
                val openCreate = {
                    if (lastScreen?.locksAppNavigation != true) {
                        val session = AuthRepository.currentSession
                        val loggedIn = !session?.accessToken.isNullOrBlank()
                        if (!loggedIn) {
                            navigator.push(LoginScreen())
                        } else if (session.profile?.canPublishContent != true) {
                            partnerGateVisible = true
                        } else {
                            navigator.push(
                                ContentCreateScreen(
                                    initialDestination = selectedTopLevel.toDestination()
                                )
                            )
                        }
                    }
                }
                val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val chromeTop = tabChromeTopPadding(
                    isHome = isHomeChrome,
                    statusBar = statusTop,
                )
                val navigationContext = LawAppNavigationContext(
                    contentPadding = PaddingValues(
                        top = chromeTop,
                        bottom = scaffoldPadding.calculateBottomPadding(),
                    ),
                    state = appState,
                    returnToTab = goToTab,
                )
                val authActions = remember(navigator) {
                    AuthActions(
                        openLogin = { navigator.push(LoginScreen()) },
                        openRegister = { navigator.push(RegisterScreen()) },
                    )
                }
                CompositionLocalProvider(
                    LocalLawAppNavigationContext provides navigationContext,
                    LocalAuthActions provides authActions,
                ) {
                    RedirectIfEvaluationLocked(navigator)
                    Box(Modifier.fillMaxSize()) {
                        Scaffold(
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = {
                                LawAppBottomBar(
                                    items = topLevelDestinations.map { destination ->
                                        LawAppBottomBarItem(
                                            id = destination.kind.name,
                                            label = destination.name,
                                            icon = destination.icon,
                                        )
                                    },
                                    selectedId = selectedTopLevel.name,
                                    onItemClick = { item ->
                                        if (lastScreen?.locksAppNavigation != true) {
                                            topLevelDestinations
                                                .firstOrNull { it.kind.name == item.id }
                                                ?.let { destination ->
                                                    if (isHomeTabReselect(
                                                            selectedId = selectedTopLevel.name,
                                                            clickedId = destination.kind.name,
                                                            onTabRoot = showingTabRoot,
                                                        )
                                                    ) {
                                                        appState.requestHomeRefresh()
                                                    } else {
                                                        goToTab(destination.kind)
                                                    }
                                                }
                                        }
                                    },
                                )
                            },
                        ) { padding ->
                            SideEffect { scaffoldPadding = padding }
                            Box(Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .liquefiable(liquidState)
                            ) {
                                val hideJusticeBackground =
                                    selectedTopLevel == TopLevelDestinationKind.Profile ||
                                        selectedTopLevel == TopLevelDestinationKind.Explore ||
                                        selectedTopLevel == TopLevelDestinationKind.Quiz ||
                                        selectedTopLevel == TopLevelDestinationKind.Evaluation
                                if (!hideJusticeBackground) {
                                    Image(
                                        painter = painterResource(Res.drawable.justice),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize(),
                                        colorFilter = ColorFilter.colorMatrix(
                                            ColorMatrix().apply {
                                                setToSaturation(0.7f)
                                            }
                                        )
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .background(
                                                if (uiSettings.darkMode) Color(0xFF0B1220) else Color(0xFFE8EEF7)
                                            )
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .liquid(liquidState)
                                        .background(
                                            if (hideJusticeBackground) {
                                                Color.Transparent
                                            } else {
                                                Color.White.copy(alpha = 0.15f)
                                            }
                                        )
                                )
                                Box(Modifier.fillMaxSize()) {
                                    appState.visitedTabs.forEach { kind ->
                                        val isSelected = kind == selectedTopLevel
                                        key(kind) {
                                            val tabAlpha by animateFloatAsState(
                                                targetValue = if (isSelected) 1f else 0f,
                                                animationSpec = tween(
                                                    durationMillis = 280,
                                                    easing = FastOutSlowInEasing,
                                                ),
                                                label = "tabAlpha-$kind",
                                            )
                                            val tabOffset by animateFloatAsState(
                                                targetValue = if (isSelected) 0f else 18f,
                                                animationSpec = tween(
                                                    durationMillis = 280,
                                                    easing = FastOutSlowInEasing,
                                                ),
                                                label = "tabOffset-$kind",
                                            )
                                            Box(
                                                Modifier
                                                    .fillMaxSize()
                                                    .zIndex(if (isSelected) 1f else 0f)
                                                    .graphicsLayer {
                                                        alpha = tabAlpha
                                                        translationY = tabOffset
                                                    }
                                            ) {
                                                appState.screenFor(kind).Content()
                                            }
                                        }
                                    }
                                    if (!showingTabRoot && !isFullScreenOverlay) {
                                        Box(
                                            Modifier
                                                .fillMaxSize()
                                                .zIndex(2f)
                                        ) {
                                            CurrentScreen()
                                        }
                                    }
                                }
                            }
                            if (!isFullScreenOverlay) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .zIndex(5f)
                                ) {
                                    if (isHomeChrome) {
                                        TopBarCustom(
                                            scrollState = topBarScrollState,
                                            frosted = false,
                                            compact = false,
                                            onActionClick = openCreate,
                                            onNotificationsClick = { navigator.push(NotificationsScreen()) },
                                            unreadNotifications = unreadNotifications,
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
                                                .liquid(liquidState)
                                                .background(Color.Transparent)
                                        ) {
                                            TopBarCustom(
                                                scrollState = topBarScrollState,
                                                frosted = true,
                                                compact = true,
                                                onActionClick = openCreate,
                                                onNotificationsClick = { navigator.push(NotificationsScreen()) },
                                                unreadNotifications = unreadNotifications,
                                            )
                                        }
                                    }
                                }
                            }
                            }
                        }
                        if (isFullScreenOverlay) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .zIndex(10f)
                            ) {
                                CurrentScreen()
                            }
                        }
                    }
                }
                if (partnerGateVisible) {
                    AuthMessageDialog(
                        title = if (pendingPartnerRequest) partnerPendingTitle else partnerTitle,
                        message = if (pendingPartnerRequest) partnerPendingMessage else partnerMessage,
                        confirmLabel = actionOk,
                        onConfirm = {
                            partnerGateVisible = false
                            if (!pendingPartnerRequest) {
                                navigator.push(PartnerRequestScreen())
                            }
                        },
                        onDismiss = { partnerGateVisible = false },
                        compact = true,
                    )
                }
                unexpectedError?.let { message ->
                    AuthMessageDialog(
                        title = unexpectedTitle,
                        message = message,
                        confirmLabel = actionOk,
                        onConfirm = { AppFailureReporter.consume() },
                        onDismiss = { AppFailureReporter.consume() },
                    )
                }
            }
            }
        }
        }
    }
}

private fun Navigator.goToKeptTab(root: Screen) {
    if (lastItem === root) return
    if (items.any { it === root }) {
        popUntil { it === root }
    } else {
        replaceAll(root)
    }
}

@Composable
expect fun PlatformVideoPlayer(
    url: String,
    modifier: Modifier = Modifier,
    isPlaying: Boolean,
    isLooping: Boolean = true,
    showControls: Boolean = true,
    fillCrop: Boolean = false,
    onProgress: ((Float) -> Unit)? = null,
    seekToRatio: Float? = null,
)

private fun EvaluationDAO.toSession(index: Int) = EvaluationSession(
    id = id ?: (1_000L + index),
    title = title,
    domain = if (audienceMode?.contains("CODE", ignoreCase = true) == true) "Code requis" else "Brouillon",
    description = description,
    status = EvaluationStatus.InProgress,
    progress = 0f,
    score = null,
    questionCount = (option?.size ?: 0) + (ouverte?.size ?: 0) + (caseStudy?.size ?: 0),
    completedQuestions = 0,
    duration = compteur?.let(::formatDurationFromMinutes) ?: "A definir",
    updatedAt = "Cree maintenant",
    level = "Personnalise",
    publicationScope = publicationScope,
    audienceMode = audienceMode,
    accessCode = accessCode,
    classroomId = classroomId,
    requiresCode = audienceMode?.contains("CODE", ignoreCase = true) == true,
    unlocked = true,
    isPrivate = publicationScope?.contains("PRIV", ignoreCase = true) == true,
)

private fun formatDurationFromMinutes(totalMinutes: Long): String {
    val safeMinutes = totalMinutes.coerceAtLeast(0L)
    val hours = safeMinutes / 60
    val minutes = safeMinutes % 60
    return if (hours > 0) {
        "${hours}h ${minutes.toString().padStart(2, '0')}m"
    } else {
        "${minutes} min"
    }
}

private fun TopLevelDestinationKind.toDestination(): ContentDestination =
    if (this == TopLevelDestinationKind.Explore) {
        ContentDestination.Explore
    } else {
        ContentDestination.Home
    }

private fun UserGeneratedContentDraft.toContent(index: Int): UserGeneratedContent = UserGeneratedContent(
    id = 20_000L + index,
    destination = destination,
    title = title,
    description = description,
    author = author,
    link = link,
    attachment = attachment,
    createdAt = "Maintenant"
)