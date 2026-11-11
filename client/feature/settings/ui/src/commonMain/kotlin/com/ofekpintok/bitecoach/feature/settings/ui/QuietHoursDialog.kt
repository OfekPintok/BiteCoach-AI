package com.ofekpintok.bitecoach.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_cancel
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_quiet_hours_dialog_title
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_quiet_hours_end_label
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_quiet_hours_start_label
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_save
import com.ofekpintok.bitecoach.feature.settings.api.QuietHours
import org.jetbrains.compose.resources.stringResource

@Composable
public fun QuietHoursDialog(
    quietHours: QuietHours,
    onDismiss: () -> Unit,
    onSave: (startTime: String, endTime: String) -> Unit
) {
    var startTime by remember { mutableStateOf(quietHours.startTime) }
    var endTime by remember { mutableStateOf(quietHours.endTime) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = BiteCoachColors.SurfaceWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, BiteCoachColors.BorderSlate),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(Res.string.settings_quiet_hours_dialog_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = BiteCoachColors.TextPrimary
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.settings_quiet_hours_start_label),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BiteCoachColors.TextSecondary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { if (it.length <= 5) startTime = it },
                            placeholder = { Text("22:00", color = BiteCoachColors.TextMuted) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BiteCoachColors.PrimaryEmerald,
                                unfocusedBorderColor = BiteCoachColors.BorderSlate,
                                focusedTextColor = BiteCoachColors.TextPrimary,
                                unfocusedTextColor = BiteCoachColors.TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.settings_quiet_hours_end_label),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BiteCoachColors.TextSecondary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { if (it.length <= 5) endTime = it },
                            placeholder = { Text("08:00", color = BiteCoachColors.TextMuted) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BiteCoachColors.PrimaryEmerald,
                                unfocusedBorderColor = BiteCoachColors.BorderSlate,
                                focusedTextColor = BiteCoachColors.TextPrimary,
                                unfocusedTextColor = BiteCoachColors.TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = BiteCoachColors.TextSecondary
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BiteCoachColors.BorderSlate)
                    ) {
                        Text(stringResource(Res.string.settings_cancel), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { onSave(startTime.trim(), endTime.trim()) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BiteCoachColors.PrimaryEmerald,
                            contentColor = Color.White
                        )
                    ) {
                        Text(stringResource(Res.string.settings_save), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
