package com.streamsphere.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.streamsphere.tv.ui.theme.TvColors

data class PickerOption(
    val value: String,
    val label: String,
    val count: Int? = null,
)

@Composable
fun FilterPickerDialog(
    title: String,
    options: List<PickerOption>,
    selectedValue: String,
    searchable: Boolean = true,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(options, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) options
        else options.filter { it.value.isEmpty() || it.label.lowercase().contains(q) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 500.dp)
                .heightIn(max = 540.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(TvColors.Surface)
                .border(BorderStroke(1.dp, TvColors.BorderSubtle), RoundedCornerShape(18.dp))
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    color = TvColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                AppButton(
                    onClick = onDismiss,
                    containerColor = TvColors.SurfaceElevated,
                    focusedContainerColor = TvColors.Accent,
                    contentColor = TvColors.TextPrimary,
                    focusedContentColor = Color.White,
                ) {
                    Text("Close", fontSize = 13.sp)
                }
            }

            if (searchable && options.size > 10) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Type to filter…", color = TvColors.TextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TvColors.TextPrimary,
                        unfocusedTextColor = TvColors.TextPrimary,
                        focusedBorderColor = TvColors.Accent,
                        unfocusedBorderColor = TvColors.BorderStrong,
                        focusedContainerColor = TvColors.SurfaceElevated,
                        unfocusedContainerColor = TvColors.SurfaceElevated,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered, key = { "${it.value}_${it.label}" }) { opt ->
                    val isSelected = opt.value == selectedValue
                    AppListItem(
                        selected = isSelected,
                        onClick = {
                            onSelect(opt.value)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        headlineContent = {
                            Text(
                                text = opt.label,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (opt.count != null) {
                                    Text(
                                        text = opt.count.toString(),
                                        color = TvColors.TextSecondary,
                                        fontSize = 13.sp,
                                    )
                                }
                                if (isSelected) {
                                    Spacer(Modifier.width(8.dp))
                                    Text("✓", color = TvColors.LiveGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
