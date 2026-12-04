package com.emanuel.dorisnooze.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp

private val EASY_SENTENCES = listOf(
    "Já estou a acordar",
    "Vou levantar-me agora",
    "Hoje vai ser um bom dia",
)
private val HARD_SENTENCES = listOf(
    "Prometo que não volto a adormecer, 42 vezes se for preciso!",
    "O rato roeu a rolha da garrafa do rei da Rússia, às 7h15.",
    "Levantar é a parte mais difícil, mas vou consegui-lo hoje!",
)

@Composable
fun TypeSentenceTaskScreen(difficulty: Int, onCompleted: () -> Unit) {
    val target = remember { (if (difficulty >= 2) HARD_SENTENCES else EASY_SENTENCES).random() }
    var input by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Escreve exatamente esta frase:", style = MaterialTheme.typography.titleMedium)
        Text(target, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            isError = input.isNotEmpty() && input != target,
        )
        Button(onClick = { if (input == target) onCompleted() }, enabled = input == target) {
            Text("Confirmar")
        }
    }
}
