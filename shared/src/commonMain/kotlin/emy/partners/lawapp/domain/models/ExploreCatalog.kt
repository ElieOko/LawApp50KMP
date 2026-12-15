package emy.partners.lawapp.domain.models

data class ExploreTopic(
    val id: Int,
    val name: String,
    val keywords: List<String> = emptyList(),
)

private const val DefaultPreviewLimit = 3

fun defaultExploreTopics(): List<ExploreTopic> = listOf(
    ExploreTopic(0, "Tous"),
    ExploreTopic(2, "Droit Civil", listOf("civil", "moderne", "rdc")),
    ExploreTopic(3, "Numerique", listOf("numerique", "données", "donnees", "electron")),
    ExploreTopic(4, "LawApp50", listOf("lawapp")),
    ExploreTopic(5, "Articles", listOf("article")),
)

fun isPlaceholderExploreStory(title: String): Boolean {
    val normalized = title.lowercase()
        .replace('é', 'e')
        .replace('è', 'e')
        .replace('ê', 'e')
        .trim()
    return normalized.contains("droit du numerique") ||
        normalized.contains("droit moderne en rdc") ||
        normalized.contains("lawapp50") ||
        normalized.contains("2.50") ||
        normalized.contains("2,50")
}

fun matchesExploreQuery(blog: Blog, query: String): Boolean {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return true
    val haystack = listOf(
        blog.title,
        blog.description,
        blog.type,
        blog.author.username,
    ).joinToString(" ").lowercase()
    return haystack.contains(needle)
}

fun filterExploreBlogs(
    blogs: List<Blog>,
    topic: ExploreTopic,
    query: String,
): List<Blog> {
    val byTopic = if (topic.id == 0 || topic.keywords.isEmpty()) {
        blogs
    } else {
        blogs.filter { item ->
            val haystack = "${item.title} ${item.description} ${item.type}".lowercase()
            topic.keywords.any { key -> haystack.contains(key.lowercase()) }
        }
    }
    return byTopic.filter { matchesExploreQuery(it, query) }
}

data class ExploreCatalogModel(
    val featured: List<Blog>,
    val list: List<Blog>,
    val hiddenCount: Int,
    val total: Int,
)

fun buildExploreCatalog(
    blogs: List<Blog>,
    topic: ExploreTopic,
    query: String,
    expanded: Boolean = false,
    previewLimit: Int = DefaultPreviewLimit,
): ExploreCatalogModel {
    val filtered = filterExploreBlogs(
        blogs.filterNot { isPlaceholderExploreStory(it.title) },
        topic,
        query,
    )
    val featuredLimit = 2
    val featured = filtered.take(featuredLimit)
    val rest = filtered.drop(featuredLimit)
    val visibleRest = if (expanded) rest else rest.take(previewLimit.coerceAtLeast(1))
    return ExploreCatalogModel(
        featured = featured,
        list = visibleRest,
        hiddenCount = (rest.size - visibleRest.size).coerceAtLeast(0),
        total = filtered.size,
    )
}
