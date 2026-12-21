package com.example.presentation.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.localization.LocalArthoStrings
import com.example.data.remote.GoogleAuthHelper
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.presentation.components.GoogleSignInButton
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarmIvory

@Composable
fun OnboardingScreen(
    currentLanguage: ArthoLanguage,
    currentCurrencyMode: CurrencyDisplayMode,
    onSelectLanguage: (ArthoLanguage) -> Unit,
    onSelectCurrencyMode: (CurrencyDisplayMode) -> Unit,
    onAuthSuccess: () -> Unit,
    onComplete: () -> Unit
) {
    val strings = LocalArthoStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepEmerald),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top emerald hero brand section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 48.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_artho_brand_logo),
                    contentDescription = strings.appTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(
                            width = 1.dp,
                            color = PureWhite.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(22.dp)
                        )
                )

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = PureWhite
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = PureWhite.copy(alpha = 0.94f)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.welcomeSubtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PureWhite.copy(alpha = 0.78f),
                    lineHeight = 24.sp
                )
            }

            // Bottom rounded warm ivory card sheet matching Welcome_67cd5483.png
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                shape = RoundedCornerShape(30.dp),
                color = WarmIvory
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.chooseLanguage,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val enSelected = currentLanguage == ArthoLanguage.EN
                        Surface(
                            onClick = { onSelectLanguage(ArthoLanguage.EN) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("lang_en_chip"),
                            shape = RoundedCornerShape(999.dp),
                            color = if (enSelected) DeepEmerald else PureWhite
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "English",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (enSelected) PureWhite else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        val bnSelected = currentLanguage == ArthoLanguage.BN
                        Surface(
                            onClick = { onSelectLanguage(ArthoLanguage.BN) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("lang_bn_chip"),
                            shape = RoundedCornerShape(999.dp),
                            color = if (bnSelected) DeepEmerald else PureWhite
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "বাংলা",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (bnSelected) PureWhite else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = strings.chooseCurrency,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        onClick = {
                            val next = if (currentCurrencyMode == CurrencyDisplayMode.SYMBOL) {
                                CurrencyDisplayMode.CODE
                            } else {
                                CurrencyDisplayMode.SYMBOL
                            }
                            onSelectCurrencyMode(next)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("currency_toggle_row"),
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (currentCurrencyMode == CurrencyDisplayMode.SYMBOL) {
                                    "৳ · Bangladeshi taka"
                                } else {
                                    "BDT · Bangladeshi taka"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (currentLanguage == ArthoLanguage.BN) "পরিবর্তন" else "Change",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepEmerald
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = onComplete,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_start_btn"),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepEmerald,
                            contentColor = PureWhite
                        )
                    ) {
                        Text(
                            text = strings.getStarted,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    GoogleSignInButton(
                        text = strings.signInWithGoogle,
                        isLoading = isSigningIn,
                        testTag = "onboarding_google_sign_in_btn",
                        onClick = {
                            authError = null
                            isSigningIn = true
                            GoogleAuthHelper.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthSuccess()
                                    onComplete()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    authError = msg
                                },
                                onAuthCancelled = {
                                    isSigningIn = false
                                }
                            )
                        }
                    )

                    if (!authError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = authError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    TextButton(
                        onClick = onComplete,
                        modifier = Modifier.testTag("onboarding_skip_btn")
                    ) {
                        Text(
                            text = if (currentLanguage == ArthoLanguage.BN) "এখন এড়িয়ে যান" else "Skip for now",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
