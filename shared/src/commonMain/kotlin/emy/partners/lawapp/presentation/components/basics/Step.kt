package emy.partners.lawapp.presentation.components.basics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.verify
import org.jetbrains.compose.resources.painterResource

@Composable
fun StepPager(
    steps: List<String>,
    currentStep: Int,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val lastIndex = steps.lastIndex
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            steps.forEachIndexed { index, _ ->
                val active = index == currentStep
                val completed = index < currentStep
                StepItem(
                    number = index + 1,
                    active = active,
                    completed = completed,
                )
                if (index != lastIndex) {
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(
                                if (index < currentStep) {
                                    scheme.primary
                                } else {
                                    scheme.outlineVariant
                                }
                            )
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            steps.forEachIndexed { index, label ->
                val active = index == currentStep
                val completed = index < currentStep
                Text(
                    text = label,
                    color = if (active || completed) scheme.onBackground else scheme.onSurfaceVariant,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                    textAlign = when (index) {
                        0 -> TextAlign.Start
                        lastIndex -> TextAlign.End
                        else -> TextAlign.Center
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun StepItem(
    number: Int = 1,
    active: Boolean = false,
    completed: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val bgColor = when {
        completed -> scheme.primary
        active -> scheme.onBackground
        else -> scheme.surfaceVariant
    }
    val textColor = when {
        completed -> scheme.onPrimary
        active -> scheme.background
        else -> scheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        if (completed) {
            Icon(
                painter = painterResource(Res.drawable.verify),
                contentDescription = null,
                tint = scheme.onPrimary
            )
        } else {
            Text(
                text = number.toString(),
                color = textColor,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
@Preview(showBackground = true)
private fun StepPagerPreview() {
    StepPager(
        steps = listOf("Infos", "Questions", "Validation"),
        currentStep = 1
    )
}
