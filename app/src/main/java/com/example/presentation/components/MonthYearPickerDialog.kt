package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatMonthOption
import com.example.domain.model.ArthoLanguage
import java.util.Calendar

@Composable
fun MonthYearPickerDialog(
    selectedYear: Int,
    selectedMonthZeroBased: Int,
    language: ArthoLanguage,
    onDismiss: () -> Unit,
    onSelect: (year: Int, monthZeroBased: Int) -> Unit
) {
    val strings = LocalArthoStrings.current
    val isBn = language == ArthoLanguage.BN
    val todayCal = remember { Calendar.getInstance() }
    val currentYear = todayCal.get(Calendar.YEAR)
    val currentMonth = todayCal.get(Calendar.MONTH)

    var browsingYear by remember(selectedYear) { mutableIntStateOf(selectedYear) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { browsingYear = (browsingYear - 1).coerceAtLeast(2000) },
                    modifier = Modifier.testTag("month_picker_prev_year_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = if (isBn) "আগের বছর" else "Previous year",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = browsingYear.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("month_picker_year_label")
                )
                IconButton(
                    onClick = { browsingYear = (browsingYear + 1).coerceAtMost(2100) },
                    modifier = Modifier.testTag("month_picker_next_year_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = if (isBn) "পরের বছর" else "Next year",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (row in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0 until 3) {
                            val monthIndex = row * 3 + col
                            val isSelected =
                                browsingYear == selectedYear && monthIndex == selectedMonthZeroBased
                            val isCurrent =
                                browsingYear == currentYear && monthIndex == currentMonth
                            val bgColor = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isCurrent -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            val textColor = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isCurrent -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            val border = if (!isSelected && isCurrent) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                            } else {
                                null
                            }

                            Surface(
                                onClick = {
                                    onSelect(browsingYear, monthIndex)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = bgColor,
                                border = border,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("month_picker_item_$monthIndex")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = formatMonthOption(monthIndex, language),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected || isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (selectedYear != currentYear || selectedMonthZeroBased != currentMonth) {
                TextButton(
                    onClick = {
                        onSelect(currentYear, currentMonth)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("month_picker_this_month_btn")
                ) {
                    Text(
                        text = if (isBn) "চলতি মাস" else "This month",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Spacer(Modifier.height(0.dp))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("month_picker_cancel_btn")
            ) {
                Text(strings.cancel)
            }
        }
    )
}
