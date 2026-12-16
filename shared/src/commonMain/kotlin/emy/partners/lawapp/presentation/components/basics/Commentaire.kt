package emy.partners.lawapp.presentation.components.basics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import emy.partners.lawapp.domain.models.Comment
import emy.partners.lawapp.domain.models.User
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.close
import lawapp.shared.generated.resources.comment_count
import lawapp.shared.generated.resources.comment_empty
import lawapp.shared.generated.resources.comment_login
import lawapp.shared.generated.resources.comment_placeholder
import lawapp.shared.generated.resources.comment_send
import lawapp.shared.generated.resources.filter
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
@Preview(showBackground = true)
fun Comment(
    comments: List<Comment> = emptyList(),
    onClose: () -> Unit = {},
    canComment: Boolean = false,
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    onSubmitComment: (String) -> Unit = {},
    onLoginRequired: () -> Unit = {},
) {
    var draft by remember { mutableStateOf("") }
    val dark = LocalAppUiController.current.settings.darkMode
    val sheetBg = if (dark) Color(0xFF111827) else Color.White
    val onSheet = if (dark) Color(0xFFE2E8F0) else Color(0xFF0F172A)
    val muted = if (dark) Color(0xFFCBD5E1) else Color(0xFF475569)
    val fieldBg = if (dark) Color(0xFF1F2937) else Color(0xFFF8FAFC)
    val border = if (dark) Color(0xFF334155) else Color(0xFFCBD5E1)
    val colors = MaterialTheme.colorScheme

    Box {
        Surface(
            color = sheetBg,
            contentColor = onSheet,
            shape = RoundedCornerShape(
                topStart = 24.dp,
                topEnd = 24.dp
            ),
            modifier = Modifier
                .zIndex(4f)
                .fillMaxHeight(0.86f)
                .align(Alignment.BottomCenter)
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(Modifier.weight(0.1f)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            Text(
                                stringResource(Res.string.comment_count, comments.size),
                                fontWeight = FontWeight.Bold,
                                color = onSheet,
                            )
                            Icon(
                                painterResource(Res.drawable.filter),
                                contentDescription = null,
                                tint = muted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Icon(
                        painterResource(Res.drawable.close),
                        contentDescription = "Fermer",
                        tint = onSheet,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onClose)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (comments.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 8.dp),
                        ) {
                            items(comments, key = { it.id }) { comment ->
                                OneComment(
                                    comment = comment,
                                    nameColor = muted,
                                    bodyColor = onSheet,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(Res.string.comment_empty),
                            color = muted,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = Color(0xFFDC2626),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                if (canComment) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            modifier = Modifier.weight(1f),
                            placeholder = {
                                Text(
                                    stringResource(Res.string.comment_placeholder),
                                    color = muted,
                                )
                            },
                            singleLine = true,
                            enabled = !isSubmitting,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    val text = draft.trim()
                                    if (text.isNotBlank() && !isSubmitting) {
                                        onSubmitComment(text)
                                        draft = ""
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = onSheet,
                                unfocusedTextColor = onSheet,
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = border,
                                cursorColor = colors.primary,
                                focusedPlaceholderColor = muted,
                                unfocusedPlaceholderColor = muted,
                                focusedContainerColor = fieldBg,
                                unfocusedContainerColor = fieldBg,
                            ),
                            shape = RoundedCornerShape(16.dp),
                        )
                        IconButton(
                            onClick = {
                                val text = draft.trim()
                                if (text.isNotBlank() && !isSubmitting) {
                                    onSubmitComment(text)
                                    draft = ""
                                }
                            },
                            enabled = !isSubmitting && draft.isNotBlank(),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (!isSubmitting && draft.isNotBlank()) colors.primary
                                    else fieldBg,
                                ),
                            colors = IconButtonDefaults.iconButtonColors(
                                contentColor = if (!isSubmitting && draft.isNotBlank()) Color.White else muted,
                                disabledContentColor = muted,
                            ),
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = colors.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(Res.string.comment_send),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = onLoginRequired,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                        ),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(stringResource(Res.string.comment_login), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun OneComment(
    comment: Comment = Comment(0, "", User(1, "", "")),
    nameColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    bodyColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        InitialsAvatar(
            initials = commentAuthorInitials(comment.user.username),
            size = 36.dp,
        )
        Spacer(Modifier.width(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                comment.user.username,
                color = nameColor,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
            Text(
                comment.comment,
                fontSize = 13.sp,
                color = bodyColor,
            )
        }
    }
}

internal fun commentAuthorInitials(name: String): String {
    val parts = name.trim()
        .trimStart('@')
        .split(Regex("\\s+"))
        .map { part -> part.filter { it.isLetterOrDigit() } }
        .filter { it.isNotEmpty() }
    if (parts.isEmpty()) return "?"
    return if (parts.size >= 2) {
        "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
    } else {
        parts.first().take(2).uppercase()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    comments: List<Comment> = emptyList(),
    onDismiss: () -> Unit = {},
    canComment: Boolean = false,
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    onSubmitComment: (String) -> Unit = {},
    onLoginRequired: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    val dark = LocalAppUiController.current.settings.darkMode
    val sheetBg = if (dark) Color(0xFF111827) else Color.White
    val onSheet = if (dark) Color(0xFFE2E8F0) else Color(0xFF0F172A)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp
        ),
        containerColor = sheetBg,
        contentColor = onSheet,
        dragHandle = null,
        tonalElevation = 0.dp,
    ) {
        Comment(
            comments = comments,
            onClose = onDismiss,
            canComment = canComment,
            isSubmitting = isSubmitting,
            errorMessage = errorMessage,
            onSubmitComment = onSubmitComment,
            onLoginRequired = onLoginRequired,
        )
    }
}
