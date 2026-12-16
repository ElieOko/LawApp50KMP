package emy.partners.lawapp.presentation.pages.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import emy.partners.lawapp.data.local.AccountSecurityEngagementCopy
import emy.partners.lawapp.data.local.AppLanguage
import emy.partners.lawapp.data.remote.userFacingMessage
import emy.partners.lawapp.presentation.settings.LocalAppUiController
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import emy.partners.lawapp.presentation.themes.BlueDark
import lawapp.shared.generated.resources.Res
import lawapp.shared.generated.resources.google_g
import org.jetbrains.compose.resources.painterResource

internal object AuthColors {
    val Panel = Color(0xFFF8FAFC)
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val Field = Color.White
    val Border = Color(0xFFCBD5E1)
    val AccentBright = Color(0xFF2563EB)
    val Error = Color(0xFFDC2626)
}

internal data class AuthPalette(
    val page: Color,
    val panel: Color,
    val field: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val menu: Color,
    val accent: Color,
    val onAccent: Color,
    val error: Color,
) {
    companion object {
        val Light = AuthPalette(
            page = Color(0xFFE8EEF7),
            panel = AuthColors.Panel,
            field = AuthColors.Field,
            textPrimary = AuthColors.TextPrimary,
            textSecondary = AuthColors.TextSecondary,
            border = AuthColors.Border,
            menu = Color.White,
            accent = AuthColors.AccentBright,
            onAccent = Color.White,
            error = AuthColors.Error,
        )
        val Dark = AuthPalette(
            page = Color(0xFF0B1220),
            panel = Color(0xFF111827),
            field = Color(0xFF1F2937),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFCBD5E1),
            border = Color(0xFF334155),
            menu = Color(0xFF1E293B),
            accent = Color(0xFF60A5FA),
            onAccent = Color(0xFF0B1220),
            error = Color(0xFFF87171),
        )
    }
}

@Composable
internal fun rememberAuthPalette(): AuthPalette {
    val dark = LocalAppUiController.current.settings.darkMode
    return if (dark) AuthPalette.Dark else AuthPalette.Light
}

private val ButtonShape = RoundedCornerShape(18.dp)
private val FieldShape = RoundedCornerShape(16.dp)
private val ChipShape = RoundedCornerShape(16.dp)
private val PanelShape = RoundedCornerShape(28.dp)

@Composable
internal fun AuthBrandHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(PanelShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        BlueDark.copy(alpha = 0.96f),
                        Color(0xFF08092B).copy(alpha = 0.94f)
                    )
                )
            )
            .padding(18.dp)
    ) {
        if (onBack != null) {
            Text(
                text = "Retour",
                color = Color.White.copy(alpha = 0.9f),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            )
            Spacer(Modifier.height(14.dp))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "LA",
                    color = BlueDark,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }
            Column {
                Text(
                    text = "LawApp50",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Evaluation et contenus juridiques",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 14.sp,
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
internal fun AuthFormPanel(content: @Composable () -> Unit) {
    val palette = rememberAuthPalette()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(PanelShape)
            .background(palette.panel)
            .border(1.dp, palette.border, PanelShape)
            .padding(18.dp)
    ) {
        content()
    }
}

@Composable
internal fun GoogleSignInButton(
    text: String = "Continuer avec Google",
    onClick: () -> Unit = {},
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = ButtonShape,
        border = BorderStroke(1.dp, AuthColors.Border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White,
            contentColor = AuthColors.TextPrimary
        )
    ) {
        Image(
            painter = painterResource(Res.drawable.google_g),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(text = text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun AuthOrDivider() {
    val palette = rememberAuthPalette()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = palette.border)
        Text("ou", color = palette.textSecondary, fontSize = 13.sp)
        HorizontalDivider(modifier = Modifier.weight(1f), color = palette.border)
    }
}

@Composable
internal fun AuthPrimaryButton(
    text: String,
    onClick: () -> Unit = {},
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = AuthColors.AccentBright,
            contentColor = Color.White,
            disabledContainerColor = AuthColors.AccentBright.copy(alpha = 0.45f),
            disabledContentColor = Color.White.copy(alpha = 0.9f),
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
    ) {
        Text(text = text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun AuthSecondaryButton(
    text: String,
    onClick: () -> Unit = {},
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = rememberAuthPalette()
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = ButtonShape,
        border = BorderStroke(1.dp, palette.border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = palette.field,
            contentColor = palette.textPrimary,
        ),
    ) {
        Text(text = text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun AuthRequiredPanel(
    title: String,
    message: String,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
    loginLabel: String = "Se connecter",
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(PanelShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            BlueDark.copy(alpha = 0.96f),
                            Color(0xFF08092B).copy(alpha = 0.94f),
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = BlueDark,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            ) {
                Text(text = loginLabel, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun AuthLoadingDialog(
    visible: Boolean,
    message: String = "Envoi en cours...",
) {
    if (!visible) return
    val palette = rememberAuthPalette()
    androidx.compose.ui.window.Dialog(onDismissRequest = {}) {
        Column(
            modifier = Modifier
                .clip(PanelShape)
                .background(palette.panel)
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            androidx.compose.material3.CircularProgressIndicator(color = palette.accent)
            Text(
                text = message,
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
internal fun AuthMessageDialog(
    title: String,
    message: String,
    confirmLabel: String = "OK",
    onConfirm: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    onDismiss: () -> Unit = onConfirm,
    compact: Boolean = false,
) {
    val displayMessage = userFacingMessage(message)
    val palette = rememberAuthPalette()
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(PanelShape)
                .background(palette.panel)
                .padding(if (compact) 16.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontWeight = if (compact) FontWeight.SemiBold else FontWeight.ExtraBold,
                fontSize = if (compact) 16.sp else 18.sp
            )
            Text(
                text = displayMessage,
                color = palette.textSecondary,
                fontSize = if (compact) 13.sp else 14.sp,
                lineHeight = if (compact) 18.sp else 19.sp
            )
            if (compact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!secondaryLabel.isNullOrBlank() && onSecondary != null) {
                        TextButton(onClick = onSecondary) {
                            Text(
                                text = secondaryLabel,
                                color = palette.textSecondary,
                                fontSize = 14.sp,
                            )
                        }
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.heightIn(min = 40.dp),
                        shape = ButtonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuthColors.AccentBright,
                            contentColor = Color.White,
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    ) {
                        Text(text = confirmLabel, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                AuthPrimaryButton(
                    text = confirmLabel,
                    onClick = onConfirm
                )
                if (!secondaryLabel.isNullOrBlank() && onSecondary != null) {
                    AuthSecondaryButton(
                        text = secondaryLabel,
                        onClick = onSecondary,
                    )
                }
            }
        }
    }
}

@Composable
internal fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    error: String? = null,
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val showPassword = isPassword && passwordVisible
    val hasError = !error.isNullOrBlank()
    val palette = rememberAuthPalette()

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = hasError,
        supportingText = error?.takeIf { it.isNotBlank() }?.let { message ->
            {
                Text(
                    text = message,
                    color = palette.error,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        },
        shape = FieldShape,
        visualTransformation = if (isPassword && !showPassword) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isPassword) KeyboardType.Password else keyboardType
        ),
        trailingIcon = if (isPassword) {
            {
                Text(
                    text = if (passwordVisible) "Cacher" else "Voir",
                    color = palette.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clickable(
                            interactionSource = null,
                            indication = null,
                        ) { passwordVisible = !passwordVisible }
                        .padding(horizontal = 8.dp)
                )
            }
        } else {
            null
        },
        colors = authFieldColors(),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
internal fun AuthErrorText(text: String?) {
    if (text.isNullOrBlank()) return
    val palette = rememberAuthPalette()
    Spacer(Modifier.height(6.dp))
    Text(
        text = text,
        color = palette.error,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AuthCityField(
    value: String,
    onValueChange: (String) -> Unit,
    error: String? = null,
    label: String = "Ville",
) {
    var expanded by remember { mutableStateOf(false) }
    val suggestions = remember(value) { RegisterForm.filterCities(value) }
    val hasError = !error.isNullOrBlank()
    val palette = rememberAuthPalette()
    val selectedCity = RegisterForm.resolveCity(value)

    ExposedDropdownMenuBox(
        expanded = expanded && suggestions.isNotEmpty(),
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            label = { Text(label) },
            singleLine = true,
            isError = hasError,
            supportingText = error?.takeIf { it.isNotBlank() }?.let { message ->
                {
                    Text(
                        text = message,
                        color = palette.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            },
            trailingIcon = {
                CompositionLocalProvider(LocalContentColor provides palette.textSecondary) {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            },
            shape = FieldShape,
            colors = authFieldColors(palette),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(
                    type = ExposedDropdownMenuAnchorType.PrimaryEditable,
                    enabled = true,
                ),
        )
        ExposedDropdownMenu(
            expanded = expanded && suggestions.isNotEmpty(),
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 240.dp),
            containerColor = palette.menu,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
        ) {
            suggestions.take(12).forEach { city ->
                val isSelected = selectedCity?.name.equals(city.name, ignoreCase = true)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = city.label,
                            color = if (isSelected) palette.accent else palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    onClick = {
                        onValueChange(city.name)
                        expanded = false
                    },
                    modifier = if (isSelected) {
                        Modifier.background(palette.accent.copy(alpha = 0.16f))
                    } else {
                        Modifier
                    },
                    colors = MenuDefaults.itemColors(
                        textColor = palette.textPrimary,
                    ),
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
private fun authFieldColors(palette: AuthPalette = rememberAuthPalette()) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = palette.textPrimary,
    unfocusedTextColor = palette.textPrimary,
    focusedBorderColor = palette.accent,
    unfocusedBorderColor = palette.border,
    cursorColor = palette.accent,
    focusedLabelColor = palette.accent,
    unfocusedLabelColor = palette.textSecondary,
    focusedPlaceholderColor = palette.textSecondary,
    unfocusedPlaceholderColor = palette.textSecondary,
    focusedContainerColor = palette.field,
    unfocusedContainerColor = palette.field,
    errorBorderColor = palette.error,
    errorLabelColor = palette.error,
    errorCursorColor = palette.error,
    errorSupportingTextColor = palette.error,
    errorTrailingIconColor = palette.error,
    focusedTrailingIconColor = palette.textSecondary,
    unfocusedTrailingIconColor = palette.textSecondary,
)

@Composable
internal fun AuthChoiceChips(
    label: String,
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit,
) {
    AuthChoiceChips(
        label = label,
        options = options,
        selected = setOf(selected),
        onToggle = onSelected,
        multiSelect = false,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AuthChoiceChips(
    label: String,
    options: List<String>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    multiSelect: Boolean = true,
) {
    val palette = rememberAuthPalette()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (multiSelect) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                options.forEach { option ->
                    AuthChoiceChip(
                        option = option,
                        selected = selected.any { it.equals(option, ignoreCase = true) },
                        onClick = { onToggle(option) },
                        modifier = Modifier.defaultMinSize(minWidth = 96.dp),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                options.forEach { option ->
                    val isSelected = selected.any { it.equals(option, ignoreCase = true) }
                    AuthChoiceChip(
                        option = option,
                        selected = isSelected,
                        onClick = { if (!isSelected) onToggle(option) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthChoiceChip(
    option: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = rememberAuthPalette()
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(ChipShape)
            .background(
                if (selected) palette.accent.copy(alpha = 0.16f)
                else palette.field
            )
            .border(
                width = 1.dp,
                color = if (selected) palette.accent else palette.border,
                shape = ChipShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = option,
            color = if (selected) palette.accent else palette.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun AuthPrivacyConsentRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onSeeMore: () -> Unit,
) {
    val language = LocalAppUiController.current.settings.language
    val french = language != AppLanguage.English
    val copy = AccountSecurityEngagementCopy
    val palette = rememberAuthPalette()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.Start,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = palette.accent,
                uncheckedColor = palette.border,
                checkmarkColor = Color.White,
            ),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 12.dp),
        ) {
            Text(
                text = if (french) copy.CheckboxFr else copy.CheckboxEn,
                color = palette.textPrimary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(
                    interactionSource = null,
                    indication = null,
                ) { onCheckedChange(!checked) },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (french) copy.SeeMoreFr else copy.SeeMoreEn,
                color = palette.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = onSeeMore,
                ),
            )
        }
    }
}

@Composable
internal fun AuthFooterLink(
    prefix: String,
    action: String,
    onClick: () -> Unit = {},
) {
    val palette = rememberAuthPalette()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        Text(text = prefix, color = palette.textSecondary, fontSize = 14.sp)
        Spacer(Modifier.width(4.dp))
        Text(
            text = action,
            color = palette.accent,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick,
            )
        )
    }
}

@Composable
internal fun AuthOtpInput(
    value: String,
    onValueChange: (String) -> Unit,
    length: Int = 6,
) {
    val digits = value.filter { it.isDigit() }.take(length)
    val palette = rememberAuthPalette()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(length) { index ->
                val digit = digits.getOrNull(index)?.toString().orEmpty()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(FieldShape)
                        .background(palette.field)
                        .border(
                            width = 1.dp,
                            color = if (digit.isNotEmpty()) palette.accent else palette.border,
                            shape = FieldShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = digit,
                        color = palette.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        OutlinedTextField(
            value = digits,
            onValueChange = { incoming ->
                onValueChange(incoming.filter { it.isDigit() }.take(length))
            },
            label = { Text("Code OTP") },
            singleLine = true,
            shape = FieldShape,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            colors = authFieldColors(palette),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
