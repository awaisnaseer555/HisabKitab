package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberGlow200
import com.example.ui.theme.AmberGlow500
import com.example.ui.theme.AmberGlow900
import com.example.ui.theme.StormyTeal500
import com.example.util.ArithmeticEvaluator
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalculatorAmountField(
  value: String,
  onValueChange: (String) -> Unit,
  currency: String = "PKR",
  label: String = "Amount",
  modifier: Modifier = Modifier,
  showQuickChips: Boolean = true,
  testTag: String = "calculator_amount_field"
) {
  val hasMath by remember(value) {
    derivedStateOf { ArithmeticEvaluator.hasOperator(value) }
  }

  val evaluatedValue by remember(value) {
    derivedStateOf {
      if (hasMath) ArithmeticEvaluator.evaluate(value) else null
    }
  }

  val currencyFormatter = remember {
    NumberFormat.getNumberInstance(Locale.US).apply {
      maximumFractionDigits = 2
    }
  }

  Column(modifier = modifier.fillMaxWidth()) {
    OutlinedTextField(
      value = value,
      onValueChange = { onValueChange(it) },
      label = { Text(label) },
      placeholder = { Text("e.g. 500 or 450+120*2") },
      prefix = {
        Text(
          text = "$currency ",
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
      },
      trailingIcon = {
        if (hasMath && evaluatedValue != null) {
          IconButton(
            onClick = {
              val formatted = if (evaluatedValue!! % 1.0 == 0.0) {
                evaluatedValue!!.toLong().toString()
              } else {
                String.format(Locale.US, "%.2f", evaluatedValue!!)
              }
              onValueChange(formatted)
            },
            modifier = Modifier
              .size(48.dp)
              .testTag("apply_calculator_result_btn")
          ) {
            Box(
              modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(AmberGlow500),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Apply evaluated amount",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        } else {
          Icon(
            imageVector = Icons.Default.Calculate,
            contentDescription = "Calculator enabled",
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
          )
        }
      },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface
      ),
      modifier = Modifier
        .fillMaxWidth()
        .testTag(testTag)
    )

    // Animated Realtime Evaluated Pill
    AnimatedVisibility(
      visible = hasMath && evaluatedValue != null,
      enter = fadeIn(),
      exit = fadeOut()
    ) {
      evaluatedValue?.let { result ->
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = AmberGlow900,
          modifier = Modifier
            .padding(top = 4.dp)
            .clickable {
              val formatted = if (result % 1.0 == 0.0) {
                result.toLong().toString()
              } else {
                String.format(Locale.US, "%.2f", result)
              }
              onValueChange(formatted)
            }
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "= $currency ${currencyFormatter.format(result)}",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = AmberGlow200
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "(Tap to apply)",
              fontSize = 10.sp,
              color = AmberGlow200.copy(alpha = 0.8f)
            )
          }
        }
      }
    }

    // Quick Amount Add Chips (+100, +500, +1000, +5000)
    if (showQuickChips) {
      FlowRow(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        listOf(100L, 500L, 1000L, 5000L).forEach { addAmount ->
          AssistChip(
            onClick = {
              val current = ArithmeticEvaluator.evaluate(value) ?: 0.0
              val newTotal = (current + addAmount).toLong()
              onValueChange(newTotal.toString())
            },
            label = {
              Text(
                text = "+$addAmount",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
              )
            },
            colors = AssistChipDefaults.assistChipColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              labelColor = MaterialTheme.colorScheme.primary
            ),
            border = null,
            modifier = Modifier.testTag("quick_chip_$addAmount")
          )
        }
      }
    }
  }
}
