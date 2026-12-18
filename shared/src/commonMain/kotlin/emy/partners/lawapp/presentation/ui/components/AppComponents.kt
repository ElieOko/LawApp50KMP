package emy.partners.lawapp.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.outlined.ShortText
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.window.Dialog
import emy.partners.lawapp.presentation.ui.AppDimens
import emy.partners.lawapp.presentation.ui.CreateSelectVisual
import emy.partners.lawapp.presentation.ui.formatScoreValue
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.action_back
import lawapp.shared.generated.resources.action_cancel
import lawapp.shared.generated.resources.action_confirm
import lawapp.shared.generated.resources.action_retry
import lawapp.shared.generated.resources.badge_not_graded
import org.jetbrains.compose.resources.stringResource

@Composable
fun Modifier.appSafeDrawing(): Modifier =
    windowInsetsPadding(WindowInsets.safeDrawing)

@Composable
fun Modifier.appStatusBars(): Modifier =
    windowInsetsPadding(WindowInsets.statusBars)

@Composable
fun Modifier.appNavigationBars(): Modifier =
    windowInsetsPadding(WindowInsets.navigationBars)

@Composable
fun Modifier.appHorizontalSafeDrawing(): Modifier =
    windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))

@Composable
fun Modifier.appBottomSafeDrawing(): Modifier =
    windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(AppDimens.CardPadding),
    contentFillsHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(AppDimens.Radius12)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier.clip(shape)
                }
            ),
        shape = shape,
        color = scheme.surface,
        border = BorderStroke(AppDimens.StrokeWidth, scheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (contentFillsHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(contentPadding),
            content = content,
        )
    }
}

enum class StatusBadgeTone { Neutral, Success, Warning, Info, Error }

@Composable
fun StatusBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: StatusBadgeTone = StatusBadgeTone.Neutral,
) {
    val colors = badgeColors(tone)
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = colors.first,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(AppDimens.Radius12))
            .background(colors.second)
            .padding(horizontal = AppDimens.Space8, vertical = AppDimens.Space4),
    )
}

@Composable
private fun badgeColors(tone: StatusBadgeTone): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (tone) {
        StatusBadgeTone.Neutral -> scheme.onSurfaceVariant to scheme.surfaceVariant
        StatusBadgeTone.Success -> scheme.tertiary to scheme.tertiaryContainer
        StatusBadgeTone.Warning -> scheme.onSecondaryContainer to scheme.secondaryContainer
        StatusBadgeTone.Info -> scheme.primary to scheme.primaryContainer
        StatusBadgeTone.Error -> scheme.error to scheme.errorContainer
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    visuallyEnabled: Boolean = enabled,
    loading: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = AppDimens.MinTouch),
        shape = RoundedCornerShape(AppDimens.Radius12),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (visuallyEnabled) scheme.primary else scheme.surfaceVariant,
            contentColor = if (visuallyEnabled) scheme.onPrimary else scheme.onSurfaceVariant,
            disabledContainerColor = scheme.surfaceVariant,
            disabledContentColor = scheme.onSurfaceVariant.copy(alpha = 0.8f),
        ),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(AppDimens.IconSizeSmall),
                strokeWidth = AppDimens.StrokeWidth * 2,
                color = scheme.onPrimary,
            )
            Spacer(Modifier.width(AppDimens.Space8))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun TonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = AppDimens.MinTouch),
        shape = RoundedCornerShape(AppDimens.Radius12),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun DestructiveOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = AppDimens.MinTouch),
        shape = RoundedCornerShape(AppDimens.Radius12),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = scheme.error,
        ),
        border = BorderStroke(AppDimens.StrokeWidth, scheme.error),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = stringResource(Res.string.action_retry),
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(AppDimens.Space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppDimens.Space8),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (onAction != null && !actionLabel.isNullOrBlank()) {
            Spacer(Modifier.height(AppDimens.Space8))
            PrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = { Chevron() },
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(AppDimens.Radius12)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = AppDimens.MinTouch)
            .clip(shape)
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier
            )
            .padding(horizontal = AppDimens.Space12, vertical = AppDimens.Space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimens.Space12),
    ) {
        if (leading != null) leading()
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(AppDimens.Space4))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun Chevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(AppDimens.IconSize),
    )
}

@Composable
fun AppBackToolbar(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = AppDimens.MinTouch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.action_back),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (!title.isNullOrBlank()) {
            Column(
                Modifier
                    .weight(1f)
                    .padding(end = AppDimens.Space8),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun BrandHeader(
    title: String,
    stats: String,
    modifier: Modifier = Modifier,
) {
    PageHeader(title = title, stats = stats, modifier = modifier)
}

@Composable
fun PageHeader(
    title: String,
    stats: String,
    modifier: Modifier = Modifier,
    action: @Composable (RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(AppDimens.Space4))
            Text(
                text = stats,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (action != null) {
            Spacer(Modifier.width(AppDimens.Space8))
            Row(content = action)
        }
    }
}

data class AppSelectOption(
    val id: Long,
    val label: String,
    val visual: CreateSelectVisual = CreateSelectVisual.Default,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSelectField(
    label: String,
    options: List<AppSelectOption>,
    selectedId: Long?,
    onSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    emptyLabel: String = "",
    isError: Boolean = false,
    loading: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = options.firstOrNull { it.id == selectedId }
    val canOpen = !loading && options.isNotEmpty()
    val displayValue = when {
        loading -> placeholder
        selected != null -> selected.label
        else -> ""
    }
    val scheme = MaterialTheme.colorScheme
    val resolvedLeading = leadingIcon ?: selected?.let { option ->
        { CreateSelectGlyph(visual = option.visual) }
    }
    ExposedDropdownMenuBox(
        expanded = expanded && canOpen,
        onExpandedChange = { next -> if (canOpen) expanded = next },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = displayValue,
            onValueChange = {},
            readOnly = true,
            enabled = !loading,
            singleLine = true,
            label = { Text(label) },
            placeholder = {
                if (placeholder.isNotBlank()) {
                    Text(placeholder)
                }
            },
            leadingIcon = resolvedLeading,
            trailingIcon = {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(AppDimens.Space16),
                        strokeWidth = AppDimens.ProgressHeight,
                    )
                } else {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && canOpen)
                }
            },
            isError = isError,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(
                    type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                    enabled = canOpen,
                ),
            shape = RoundedCornerShape(AppDimens.Radius16),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = scheme.onSurface,
                unfocusedTextColor = scheme.onSurface,
                focusedBorderColor = scheme.primary,
                unfocusedBorderColor = scheme.outline,
                errorBorderColor = scheme.error,
                cursorColor = scheme.primary,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedLabelColor = scheme.primary,
                unfocusedLabelColor = scheme.onSurfaceVariant,
            ),
        )
        ExposedDropdownMenu(
            expanded = expanded && canOpen,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = AppDimens.Space16 * 18),
        ) {
            if (options.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = emptyLabel.ifBlank { label },
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant,
                        )
                    },
                    onClick = { expanded = false },
                    enabled = false,
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            } else {
                options.forEach { option ->
                    val isSelected = option.id == selectedId
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) scheme.primary else scheme.onSurface,
                            )
                        },
                        onClick = {
                            onSelected(option.id)
                            expanded = false
                        },
                        leadingIcon = {
                            CreateSelectGlyph(visual = option.visual, selected = isSelected)
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                )
                            }
                        } else {
                            null
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateSelectGlyph(
    visual: CreateSelectVisual,
    selected: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(AppDimens.Space32)
            .clip(RoundedCornerShape(AppDimens.Radius12))
            .background(
                if (selected) {
                    scheme.primary.copy(alpha = 0.16f)
                } else {
                    scheme.surfaceVariant.copy(alpha = 0.85f)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = createSelectIcon(visual),
            contentDescription = null,
            tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
            modifier = Modifier.size(AppDimens.Space16 + AppDimens.Space4),
        )
    }
}

internal fun createSelectIcon(visual: CreateSelectVisual): ImageVector = when (visual) {
    CreateSelectVisual.Text -> Icons.AutoMirrored.Outlined.Notes
    CreateSelectVisual.Image -> Icons.Outlined.Image
    CreateSelectVisual.Video -> Icons.Outlined.Movie
    CreateSelectVisual.Audio -> Icons.Outlined.Headphones
    CreateSelectVisual.Link -> Icons.Outlined.Link
    CreateSelectVisual.Story -> Icons.Outlined.AutoStories
    CreateSelectVisual.Live -> Icons.Outlined.LiveTv
    CreateSelectVisual.Pdf -> Icons.Outlined.PictureAsPdf
    CreateSelectVisual.Book -> Icons.AutoMirrored.Outlined.MenuBook
    CreateSelectVisual.Article -> Icons.AutoMirrored.Outlined.Article
    CreateSelectVisual.File -> Icons.AutoMirrored.Outlined.InsertDriveFile
    CreateSelectVisual.Currency -> Icons.Outlined.Payments
    CreateSelectVisual.Quiz -> Icons.Outlined.Quiz
    CreateSelectVisual.TrueFalse -> Icons.Outlined.CheckCircle
    CreateSelectVisual.Open -> Icons.AutoMirrored.Outlined.ShortText
    CreateSelectVisual.Multiple -> Icons.Outlined.Checklist
    CreateSelectVisual.Notion -> Icons.AutoMirrored.Outlined.Label
    CreateSelectVisual.Default -> Icons.Outlined.Category
}

@Composable
fun appFilterChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceVariant,
    labelColor = MaterialTheme.colorScheme.onSurface,
    iconColor = MaterialTheme.colorScheme.onSurface,
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
    selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimary,
)

@Composable
fun appFilterChipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = MaterialTheme.colorScheme.outline,
    selectedBorderColor = MaterialTheme.colorScheme.primary,
    disabledBorderColor = MaterialTheme.colorScheme.outline,
    disabledSelectedBorderColor = MaterialTheme.colorScheme.primary,
    borderWidth = AppDimens.StrokeWidth,
    selectedBorderWidth = AppDimens.StrokeWidth,
)

@Composable
fun AppFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = AppDimens.MinTouch),
        label = {
            val text = if (count != null) "$label ($count)" else label
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        },
        shape = RoundedCornerShape(AppDimens.Radius12),
        border = appFilterChipBorder(selected),
        colors = appFilterChipColors(),
    )
}

@Composable
fun SkeletonList(
    modifier: Modifier = Modifier,
    count: Int = 3,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppDimens.Space12),
    ) {
        repeat(count) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(AppDimens.SkeletonCard)
                    .clip(RoundedCornerShape(AppDimens.Radius16))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}

@Composable
fun AppConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = stringResource(Res.string.action_confirm),
    cancelLabel: String = stringResource(Res.string.action_cancel),
    destructive: Boolean = false,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(AppDimens.Radius16),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(Modifier.padding(AppDimens.Space20)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(AppDimens.Space8))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(AppDimens.Space16))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = AppDimens.MinTouch),
                    ) {
                        Text(cancelLabel)
                    }
                    Spacer(Modifier.width(AppDimens.Space8))
                    if (destructive) {
                        OutlinedButton(
                            onClick = onConfirm,
                            modifier = Modifier.heightIn(min = AppDimens.MinTouch),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                        ) {
                            Text(confirmLabel)
                        }
                    } else {
                        Button(
                            onClick = onConfirm,
                            modifier = Modifier.heightIn(min = AppDimens.MinTouch),
                        ) {
                            Text(confirmLabel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScoreBlock(
    score: Int?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = formatScoreValue(score),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (score == null) {
            Spacer(Modifier.height(AppDimens.Space8))
            StatusBadge(
                text = stringResource(Res.string.badge_not_graded),
                tone = StatusBadgeTone.Warning,
            )
        }
    }
}

@Composable
fun AppProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val fraction = progress.coerceIn(0f, 1f)
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier
            .fillMaxWidth()
            .height(AppDimens.ProgressHeight)
            .clip(shape)
            .background(trackColor),
    ) {
        if (fraction > 0f) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .background(color),
            )
        }
    }
}

@Composable
fun HiddenProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    if (progress <= 0f) return
    AppProgressBar(progress = progress, modifier = modifier)
}

@Composable
fun StatusDot(
    tone: StatusBadgeTone,
    modifier: Modifier = Modifier,
) {
    val color = when (tone) {
        StatusBadgeTone.Success -> MaterialTheme.colorScheme.tertiary
        StatusBadgeTone.Warning -> MaterialTheme.colorScheme.secondary
        StatusBadgeTone.Error -> MaterialTheme.colorScheme.error
        StatusBadgeTone.Info -> MaterialTheme.colorScheme.primary
        StatusBadgeTone.Neutral -> MaterialTheme.colorScheme.outline
    }
    Box(
        modifier
            .size(AppDimens.StatusDot)
            .clip(CircleShape)
            .background(color)
            .border(AppDimens.StrokeWidth, color, CircleShape)
    )
}

@Composable
fun FieldError(text: String?) {
    if (text.isNullOrBlank()) return
    Spacer(Modifier.height(AppDimens.Space4))
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}
