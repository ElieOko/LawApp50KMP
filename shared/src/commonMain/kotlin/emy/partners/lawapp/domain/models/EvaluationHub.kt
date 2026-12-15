package emy.partners.lawapp.domain.models

enum class EvaluationHubFilter {
    ForYou,
    InProgress,
    Completed,
    Created,
}

data class EvaluationHubSection(
    val filter: EvaluationHubFilter,
    val titleFr: String,
    val titleEn: String,
    val subtitleFr: String,
    val subtitleEn: String,
    val items: List<EvaluationSession>,
    val hiddenCount: Int,
)

data class EvaluationHubModel(
    val query: String,
    val selected: EvaluationHubFilter,
    val defaultFilter: EvaluationHubFilter,
    val availableFilters: List<EvaluationHubFilter>,
    val visibleItems: List<EvaluationSession>,
    val hiddenCount: Int,
    val total: Int,
    val forYouCount: Int,
    val inProgressCount: Int,
    val completedCount: Int,
    val createdCount: Int,
)

private const val DefaultPreviewLimit = 4

fun matchesEvaluationQuery(session: EvaluationSession, query: String): Boolean {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return true
    val haystack = listOf(
        session.title,
        session.description,
        session.domain,
        session.level,
        session.publicationScope.orEmpty(),
        session.audienceMode.orEmpty(),
        session.typeEvaluationName.orEmpty(),
    ).joinToString(" ").lowercase()
    return haystack.contains(needle)
}

fun classifyEvaluationHubBucket(
    session: EvaluationSession,
    forMeIds: Set<Long>,
    mineIds: Set<Long>,
): EvaluationHubFilter {
    if (session.fromMine || mineIds.contains(session.id)) return EvaluationHubFilter.Created
    if (session.alreadySubmitted || session.status == EvaluationStatus.Completed) {
        return EvaluationHubFilter.Completed
    }
    val hasAttempt = session.completedQuestions > 0 || session.progress > 0f
    if (hasAttempt) return EvaluationHubFilter.InProgress
    return EvaluationHubFilter.ForYou
}

fun buildEvaluationHub(
    sessions: List<EvaluationSession>,
    query: String = "",
    selected: EvaluationHubFilter? = null,
    forMeIds: Set<Long> = emptySet(),
    mineIds: Set<Long> = emptySet(),
    expanded: Boolean = false,
    previewLimit: Int = DefaultPreviewLimit,
): EvaluationHubModel {
    val searched = sessions.filter { matchesEvaluationQuery(it, query) }
    val created = searched.filter { it.fromMine || mineIds.contains(it.id) }
    val remaining = searched.filterNot { it.fromMine || mineIds.contains(it.id) }
    val completed = remaining.filter {
        it.alreadySubmitted || it.status == EvaluationStatus.Completed
    }
    val inProgress = remaining.filter { session ->
        val done = session.alreadySubmitted || session.status == EvaluationStatus.Completed
        !done && (session.completedQuestions > 0 || session.progress > 0f)
    }
    val forYou = remaining.filter { session ->
        val done = session.alreadySubmitted || session.status == EvaluationStatus.Completed
        val attempting = session.completedQuestions > 0 || session.progress > 0f
        if (done || attempting) return@filter false
        val locked = session.requiresCode && !session.unlocked
        if (locked) return@filter false
        forMeIds.isEmpty() || forMeIds.contains(session.id) || session.canAnswer
    }

    val defaultFilter = when {
        forYou.isNotEmpty() -> EvaluationHubFilter.ForYou
        inProgress.isNotEmpty() -> EvaluationHubFilter.InProgress
        completed.isNotEmpty() -> EvaluationHubFilter.Completed
        created.isNotEmpty() -> EvaluationHubFilter.Created
        else -> EvaluationHubFilter.ForYou
    }
    val requested = selected ?: defaultFilter
    val requestedPool = when (requested) {
        EvaluationHubFilter.ForYou -> forYou
        EvaluationHubFilter.InProgress -> inProgress
        EvaluationHubFilter.Completed -> completed
        EvaluationHubFilter.Created -> created
    }
    val active = if (query.isNotBlank() && requestedPool.isEmpty()) defaultFilter else requested
    val pool = when (active) {
        EvaluationHubFilter.ForYou -> forYou
        EvaluationHubFilter.InProgress -> inProgress
        EvaluationHubFilter.Completed -> completed
        EvaluationHubFilter.Created -> created
    }
    val visible = if (expanded) pool else pool.take(previewLimit.coerceAtLeast(1))
    val available = buildList {
        add(EvaluationHubFilter.ForYou)
        add(EvaluationHubFilter.InProgress)
        add(EvaluationHubFilter.Completed)
        if (mineIds.isNotEmpty() || created.isNotEmpty()) add(EvaluationHubFilter.Created)
    }
    return EvaluationHubModel(
        query = query,
        selected = active,
        defaultFilter = defaultFilter,
        availableFilters = available,
        visibleItems = visible,
        hiddenCount = (pool.size - visible.size).coerceAtLeast(0),
        total = searched.size,
        forYouCount = forYou.size,
        inProgressCount = inProgress.size,
        completedCount = completed.size,
        createdCount = created.size,
    )
}
