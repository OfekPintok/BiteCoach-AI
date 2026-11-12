package com.ofekpintok.bitecoach.feature.auth.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachCookieLogo
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachIcons
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachTheme
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_continue_with_google
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_create_account_cta
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_email_label
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_email_placeholder
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_error_generic
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_error_invalid_email
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_error_password_too_short
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_forgot_password
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_legal_footer
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_log_in_cta
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_or_continue_with_email
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_password_hint
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_password_label
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_password_placeholder
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_tab_log_in
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_tab_sign_up
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_welcome_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.auth_welcome_title
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_toggle_password_visibility
import com.ofekpintok.bitecoach.core.navigation.AuthTab
import com.ofekpintok.bitecoach.feature.auth.presentation.AuthAction
import com.ofekpintok.bitecoach.feature.auth.presentation.AuthEffect
import com.ofekpintok.bitecoach.feature.auth.presentation.AuthErrorCode
import com.ofekpintok.bitecoach.feature.auth.presentation.AuthUiState
import com.ofekpintok.bitecoach.feature.auth.presentation.AuthViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val StitchBackground = Color(0xFFFAF8FF)
private val StitchSurfaceContainerLow = Color(0xFFF2F3FF)
private val StitchSurfaceContainerHigh = Color(0xFFE2E7FF)
private val StitchPrimaryDarkGreen = Color(0xFF006C49)
private val StitchOnSurface = Color(0xFF131B2E)
private val StitchOnSurfaceVariant = Color(0xFF3C4A42)
private val StitchOutline = Color(0xFF6C7A71)
private val StitchError = Color(0xFFBA1A1A)

@Composable
public fun AuthRoute(
    onNavigateToOnboardingProfile: () -> Unit,
    onNavigateToMain: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                AuthEffect.NavigateToOnboardingProfile -> onNavigateToOnboardingProfile()
                AuthEffect.NavigateToMain -> onNavigateToMain()
            }
        }
    }

    AuthScreen(
        state = state,
        onAction = viewModel::onAction,
        modifier = modifier,
    )
}

@Composable
public fun AuthScreen(
    state: AuthUiState,
    onAction: (AuthAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = StitchBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Brand Header
            BiteCoachCookieLogo(size = 80.dp)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(Res.string.auth_welcome_title),
                color = StitchOnSurface,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.auth_welcome_subtitle),
                color = StitchOnSurfaceVariant,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Segmented Mode Toggle (Sign Up / Log In)
            AuthSegmentedToggle(
                selectedTab = state.selectedTab,
                onSelectTab = { onAction(AuthAction.SelectTab(it)) },
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Google SSO Button (Apple button hidden on Android per Q13)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !state.isSubmitting) {
                        onAction(AuthAction.ContinueWithGoogle)
                    },
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 1.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = BiteCoachIcons.GoogleLogo,
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Text(
                        text = stringResource(Res.string.auth_continue_with_google),
                        color = StitchOnSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Divider: "OR CONTINUE WITH EMAIL"
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                HorizontalDivider(color = StitchSurfaceContainerHigh, thickness = 1.dp)
                Text(
                    text = stringResource(Res.string.auth_or_continue_with_email),
                    color = StitchOutline,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(StitchBackground)
                        .padding(horizontal = 12.dp),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Email Field
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.auth_email_label),
                    color = StitchOnSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                OutlinedTextField(
                    value = state.email,
                    onValueChange = { onAction(AuthAction.UpdateEmail(it)) },
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.auth_email_placeholder),
                            color = StitchOutline,
                            fontSize = 14.sp,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = BiteCoachIcons.Mail,
                            contentDescription = null,
                            tint = StitchOutline,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = StitchSurfaceContainerLow,
                        focusedBorderColor = StitchPrimaryDarkGreen,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = StitchOnSurface,
                        unfocusedTextColor = StitchOnSurface,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Password Field
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.auth_password_label),
                        color = StitchOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (state.selectedTab == AuthTab.LOG_IN) {
                        Text(
                            text = stringResource(Res.string.auth_forgot_password),
                            color = StitchPrimaryDarkGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                OutlinedTextField(
                    value = state.password,
                    onValueChange = { onAction(AuthAction.UpdatePassword(it)) },
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.auth_password_placeholder),
                            color = StitchOutline,
                            fontSize = 14.sp,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = BiteCoachIcons.Lock,
                            contentDescription = null,
                            tint = StitchOutline,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { onAction(AuthAction.TogglePasswordVisibility) }) {
                            Icon(
                                imageVector = if (state.isPasswordVisible) {
                                    BiteCoachIcons.VisibilityOff
                                } else {
                                    BiteCoachIcons.Visibility
                                },
                                contentDescription = stringResource(Res.string.cd_toggle_password_visibility),
                                tint = StitchOutline,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    visualTransformation = if (state.isPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = StitchSurfaceContainerLow,
                        focusedBorderColor = StitchPrimaryDarkGreen,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = StitchOnSurface,
                        unfocusedTextColor = StitchOnSurface,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                val errorCode = state.errorCode
                if (errorCode != null) {
                    val errorText = when (errorCode) {
                        AuthErrorCode.INVALID_EMAIL -> stringResource(Res.string.auth_error_invalid_email)
                        AuthErrorCode.PASSWORD_TOO_SHORT -> stringResource(Res.string.auth_error_password_too_short)
                        AuthErrorCode.SUBMISSION_FAILED -> state.serverErrorMessage
                            ?: stringResource(Res.string.auth_error_generic)
                    }
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = BiteCoachIcons.Info,
                            contentDescription = null,
                            tint = StitchError,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = errorText,
                            color = StitchError,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else if (state.selectedTab == AuthTab.SIGN_UP) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = BiteCoachIcons.Info,
                            contentDescription = null,
                            tint = StitchOutline,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(Res.string.auth_password_hint),
                            color = StitchOutline,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Primary Submit CTA
            Button(
                onClick = { onAction(AuthAction.SubmitEmailAuth) },
                enabled = !state.isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StitchPrimaryDarkGreen,
                    contentColor = Color.White,
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (state.selectedTab == AuthTab.SIGN_UP) {
                            stringResource(Res.string.auth_create_account_cta)
                        } else {
                            stringResource(Res.string.auth_log_in_cta)
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = BiteCoachIcons.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Legal Footer
            Text(
                text = stringResource(Res.string.auth_legal_footer),
                color = StitchOutline,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun AuthSegmentedToggle(
    selectedTab: AuthTab,
    onSelectTab: (AuthTab) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(999.dp),
        color = StitchSurfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
        ) {
            AuthSegmentPill(
                label = stringResource(Res.string.auth_tab_sign_up),
                selected = selectedTab == AuthTab.SIGN_UP,
                onClick = { onSelectTab(AuthTab.SIGN_UP) },
                modifier = Modifier.weight(1f),
            )
            AuthSegmentPill(
                label = stringResource(Res.string.auth_tab_log_in),
                selected = selectedTab == AuthTab.LOG_IN,
                onClick = { onSelectTab(AuthTab.LOG_IN) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AuthSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) Color.White else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = if (selected) StitchOnSurface else StitchOutline,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Preview
@Composable
private fun AuthScreenSignUpPreview() {
    BiteCoachTheme {
        AuthScreen(
            state = AuthUiState(selectedTab = AuthTab.SIGN_UP),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun AuthScreenLogInPreview() {
    BiteCoachTheme {
        AuthScreen(
            state = AuthUiState(
                selectedTab = AuthTab.LOG_IN,
                email = "alex@bitecoach.ai",
                password = "password123",
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun AuthScreenValidationErrorPreview() {
    BiteCoachTheme {
        AuthScreen(
            state = AuthUiState(
                selectedTab = AuthTab.SIGN_UP,
                email = "alex@bitecoach.ai",
                password = "short",
                errorCode = AuthErrorCode.PASSWORD_TOO_SHORT,
            ),
            onAction = {},
        )
    }
}
