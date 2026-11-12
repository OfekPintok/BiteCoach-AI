package com.ofekpintok.bitecoach.feature.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_language_english
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_language_hebrew
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_language_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_language_system
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_section_language
import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import org.jetbrains.compose.resources.stringResource

@Composable
public fun LanguagePreferencesCard(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.settings_section_language),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = BiteCoachColors.TextSecondary,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = BiteCoachColors.SurfaceWhite,
            border = BorderStroke(1.dp, BiteCoachColors.BorderSlate),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(Res.string.settings_language_subtitle),
                    fontSize = 12.sp,
                    color = BiteCoachColors.TextSecondary,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Segmented pill control
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BiteCoachColors.SurfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LanguageOptionPill(
                            label = stringResource(Res.string.settings_language_system),
                            isSelected = selectedLanguage == AppLanguage.SYSTEM,
                            onClick = { onSelectLanguage(AppLanguage.SYSTEM) },
                            modifier = Modifier.weight(1f)
                        )
                        LanguageOptionPill(
                            label = stringResource(Res.string.settings_language_english),
                            isSelected = selectedLanguage == AppLanguage.ENGLISH,
                            onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                            modifier = Modifier.weight(1f)
                        )
                        LanguageOptionPill(
                            label = stringResource(Res.string.settings_language_hebrew),
                            isSelected = selectedLanguage == AppLanguage.HEBREW,
                            onClick = { onSelectLanguage(AppLanguage.HEBREW) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageOptionPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = if (isSelected) BiteCoachColors.PrimaryEmerald else Color.Transparent,
        shadowElevation = if (isSelected) 1.dp else 0.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color.White else BiteCoachColors.TextSecondary
            )
        }
    }
}
