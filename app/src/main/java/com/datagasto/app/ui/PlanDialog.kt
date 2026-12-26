package com.datagasto.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.datagasto.app.data.PlanConfig
import com.datagasto.app.util.PlanPeriod
import com.datagasto.app.util.bytesToGbInput
import com.datagasto.app.util.daysLabel
import com.datagasto.app.util.formatFullDate
import com.datagasto.app.util.parseGbToBytes
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

private const val TARGET_START = "start"
private const val TARGET_END = "end"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanDialog(
    config: PlanConfig,
    onDismiss: () -> Unit,
    onSave: (allowanceBytes: Long, planStart: LocalDate, planEnd: LocalDate) -> Unit,
) {
    val today = LocalDate.now()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var gbText by rememberSaveable {
        mutableStateOf(if (config.allowanceBytes > 0L) bytesToGbInput(config.allowanceBytes) else "")
    }
    var startEpochDay by rememberSaveable {
        mutableStateOf((config.planStart ?: today).toEpochDay())
    }
    var endEpochDay by rememberSaveable {
        mutableStateOf((config.planEnd ?: today.plusDays(30)).toEpochDay())
    }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    var pickerTarget by rememberSaveable { mutableStateOf<String?>(null) }

    val gbBytes = parseGbToBytes(gbText)
    val startDate = LocalDate.ofEpochDay(startEpochDay)
    val endDate = LocalDate.ofEpochDay(endEpochDay)
    val datesReversed = endDate.isBefore(startDate)
    val gbError = showErrors && gbBytes == null
    val datesError = datesReversed
    val previewPeriod = if (datesReversed) null else PlanPeriod(startDate, endDate)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Plan Tigo", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Datos comprados y vigencia del paquete",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(
                        value = gbText,
                        onValueChange = { value ->
                            if (value.length <= 9 && value.all { it.isDigit() || it == ',' || it == '.' }) {
                                gbText = value
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Datos incluidos") },
                        placeholder = { Text("Ej. 12") },
                        suffix = { Text("GB") },
                        singleLine = true,
                        isError = gbError,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                        supportingText = {
                            Text(
                                if (gbError) "Ingresa una cantidad mayor que 0 (máx. 100 000 GB)."
                                else "Los GB de tu plan o bolsa Tigo.",
                            )
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Vigencia del plan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DateField(
                            label = "Inicio",
                            date = startDate,
                            onClick = {
                                focusManager.clearFocus()
                                keyboard?.hide()
                                pickerTarget = TARGET_START
                            },
                            isError = datesError,
                            modifier = Modifier.weight(1f),
                        )
                        DateField(
                            label = "Vencimiento",
                            date = endDate,
                            onClick = {
                                focusManager.clearFocus()
                                keyboard?.hide()
                                pickerTarget = TARGET_END
                            },
                            isError = datesError,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = if (datesError) {
                            "El vencimiento no puede ser anterior al inicio."
                        } else {
                            "El vencimiento es el último día con datos disponibles."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (datesError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    if (previewPeriod != null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DateRange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Vigencia del plan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${formatFullDate(startDate)} – ${formatFullDate(endDate)} · ${daysLabel(previewPeriod.totalDays)}",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancelar")
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                showErrors = true
                                if (gbBytes != null && !datesReversed) onSave(gbBytes, startDate, endDate)
                            },
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Guardar plan")
                        }
                    }
                }
            }
        }
    }

    pickerTarget?.let { target ->
        val initialDate = if (target == TARGET_START) startDate else endDate
        key(target, initialDate) {
            // Calendario siempre en español, aunque el idioma del sistema sea otro.
            val pickerState = remember(initialDate) {
                DatePickerState(
                    locale = Locale.forLanguageTag("es-EC"),
                    initialSelectedDateMillis = initialDate.toPickerMillis(),
                )
            }
            DatePickerDialog(
                onDismissRequest = { pickerTarget = null },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val picked = pickerState.selectedDateMillis?.toPickerDate() ?: initialDate
                            if (target == TARGET_START) {
                                startEpochDay = picked.toEpochDay()
                                if (endEpochDay < picked.toEpochDay()) {
                                    endEpochDay = picked.plusDays(30).toEpochDay()
                                }
                            } else {
                                endEpochDay = picked.toEpochDay()
                            }
                            pickerTarget = null
                        },
                    ) {
                        Text("Aceptar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pickerTarget = null }) {
                        Text("Cancelar")
                    }
                },
            ) {
                DatePicker(
                    state = pickerState,
                    title = {
                        Text(
                            "Elige la fecha",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 24.dp, top = 16.dp, end = 24.dp),
                        )
                    },
                    headline = {
                        val selected = pickerState.selectedDateMillis?.toPickerDate() ?: initialDate
                        Text(
                            text = formatFullDate(selected),
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(start = 24.dp, top = 6.dp, end = 24.dp, bottom = 6.dp),
                        )
                    },
                    showModeToggle = false,
                )
            }
        }
    }
}

@Composable
private fun DateField(
    label: String,
    date: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    val shape = RoundedCornerShape(16.dp)
    val borderColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, borderColor, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.DateRange,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = formatFullDate(date),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** El DatePicker de Material usa medianoche UTC para representar el día seleccionado. */
private fun LocalDate.toPickerMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toPickerDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
