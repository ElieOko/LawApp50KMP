package emy.partners.lawapp.presentation.pages.explore

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import emy.partners.lawapp.data.Constants
import emy.partners.lawapp.domain.models.Blog
import emy.partners.lawapp.presentation.ui.LawAppPreview
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.explore_about
import lawapp.shared.generated.resources.explore_back
import lawapp.shared.generated.resources.explore_level_clear
import lawapp.shared.generated.resources.explore_metric_level
import lawapp.shared.generated.resources.explore_metric_reading
import lawapp.shared.generated.resources.explore_metric_theme
import lawapp.shared.generated.resources.explore_reading_time
import lawapp.shared.generated.resources.explore_start_reading
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ExploreDetailPage(
    blog: Blog,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState()
) {
    ExploreDetailBuild(
        blog = blog,
        modifier = modifier,
        onBack = onBack,
        scrollVertical
    )
}

@Composable
fun ExploreDetailBuild(
    blog: Blog,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    scrollVertical: ScrollState = rememberScrollState()
) {
    val liquidState = rememberLiquidState()
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollVertical)
    ) {
        Column(
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            TextButton(onClick = onBack) {
                Text(stringResource(Res.string.explore_back))
            }
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(330.dp)
                    .clip(RoundedCornerShape(34.dp))
            ) {
                Image(
                    painter = painterResource(blog.background),
                    contentDescription = blog.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(
                        ColorMatrix().apply { setToSaturation(0.62f) }
                    ),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .liquefiable(liquidState)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                )
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = blog.type,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(30.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = blog.title,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 31.sp,
                        lineHeight = 34.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Par ${blog.author.username}",
                        color = Color.White.copy(alpha = 0.74f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(18.dp)
            ) {
                Text(
                    stringResource(Res.string.explore_about),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = blog.description.ifBlank {
                        "Un contenu selectionne pour apprendre le droit avec une approche simple, pratique et orientee cas concrets."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExploreDetailMetric(
                        stringResource(Res.string.explore_metric_reading),
                        stringResource(Res.string.explore_reading_time),
                        Modifier.weight(1f),
                    )
                    ExploreDetailMetric(
                        stringResource(Res.string.explore_metric_level),
                        stringResource(Res.string.explore_level_clear),
                        Modifier.weight(1f),
                    )
                    ExploreDetailMetric(
                        stringResource(Res.string.explore_metric_theme),
                        blog.type,
                        Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            ) {
                Text(stringResource(Res.string.explore_start_reading), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(90.dp))
        }
    }
}

@Composable
private fun ExploreDetailMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
        )
        Text(
            label,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
            fontSize = 11.sp,
        )
    }
}

@Composable
@Preview(showBackground = true)
fun ExploreDetailPreview() {
    LawAppPreview { ExploreDetailBuild(Constants.blog.first()) }
}
