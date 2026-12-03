package com.emanuel.dorisnooze.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

private val TILE_COLORS = listOf(Color(0xFFE53935), Color(0xFF43A047), Color(0xFF1E88E5), Color(0xFFFBC02D))

@Composable
fun MemoryTaskScreen(sequenceLength: Int, onCompleted: () -> Unit) {
    val sequence = remember { List(sequenceLength.coerceIn(3, 8)) { Random.nextInt(4) } }
    var showingIndex by remember { mutableStateOf(-1) }
    var phase by remember { mutableStateOf("showing") }
    var userInput by remember { mutableStateOf(listOf<Int>()) }
    var flashWrong by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(600)
        for (i in sequence.indices) {
            showingIndex = i
            delay(550)
            showingIndex = -1
            delay(250)
        }
        phase = "input"
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (phase == "showing") "Memoriza a sequência..." else "Repete a sequência",
            style = MaterialTheme.typography.titleMedium,
        )
        Row(modifier = Modifier.padding(32.dp)) {
            TILE_COLORS.forEachIndexed { index, color ->
                val active = showingIndex == index
                Column(
                    modifier = Modifier
                        .size(70.dp)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) color else color.copy(alpha = 0.35f))
                        .clickable(enabled = phase == "input") {
                            flashWrong = false
                            val next = userInput + index
                            if (sequence.getOrNull(next.lastIndex) != index) {
                                flashWrong = true
                                userInput = emptyList()
                            } else if (next.size == sequence.size) {
                                onCompleted()
                            } else {
                                userInput = next
                            }
                        },
                ) {}
            }
        }
        if (flashWrong) {
            Text("Errado! Começa de novo.", color = MaterialTheme.colorScheme.error)
        }
        Text("${userInput.size} / ${sequence.size}")
    }
}
