package com.emanuel.dorisnooze.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.random.Random

private data class MathProblem(val question: String, val answer: Int)

private fun generateProblem(difficulty: Int): MathProblem {
    val max = 10 * difficulty.coerceIn(1, 5)
    val a = Random.nextInt(1, max)
    val b = Random.nextInt(1, max)
    return when (Random.nextInt(if (difficulty >= 2) 3 else 2)) {
        0 -> MathProblem("$a + $b", a + b)
        1 -> MathProblem("$a - $b", a - b)
        else -> MathProblem("$a × $b", a * b)
    }
}

@Composable
fun MathTaskScreen(difficulty: Int, onCompleted: () -> Unit) {
    var problem by remember { mutableStateOf(generateProblem(difficulty)) }
    var input by rememberSaveable { mutableStateOf("") }
    var wrongAttempt by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Resolve para desligar o alarme", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
        Text(problem.question, style = androidx.compose.material3.MaterialTheme.typography.displayMedium)
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.filter { c -> c.isDigit() || c == '-' }; wrongAttempt = false },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
            label = { Text("Resposta") },
            isError = wrongAttempt,
        )
        if (wrongAttempt) Text("Errado, tenta outra vez", color = androidx.compose.material3.MaterialTheme.colorScheme.error)
        Button(onClick = {
            if (input.toIntOrNull() == problem.answer) {
                onCompleted()
            } else {
                wrongAttempt = true
                problem = generateProblem(difficulty)
                input = ""
            }
        }) {
            Text("Confirmar")
        }
    }
}
