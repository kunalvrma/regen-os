package com.kunalv.regenos.lifelog.ui.active

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ActiveDayScreen(viewModel: ActiveDayViewModel) {
    val activeDay by viewModel.activeDay.collectAsStateWithLifecycle()
    val entries by viewModel.activeEntries.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (activeDay == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Button(onClick = { viewModel.startDay() }) {
                    Text("START LIFELOG")
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Active Day", style = MaterialTheme.typography.titleLarge)
                Button(onClick = { viewModel.endDay() }) {
                    Text("STOP DAY")
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(entries) { entry ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
                            Text(text = "[$timeStr] ${entry.entryType}", style = MaterialTheme.typography.labelSmall)
                            if (entry.content.isNotBlank() && entry.content != entry.entryType) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = entry.content)
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            var noteText by remember { mutableStateOf("") }
            Row(modifier = Modifier.fillMaxWidth()) {
                TextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Log manual note...") }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = { 
                    if (noteText.isNotBlank()) {
                        viewModel.logManualNote(noteText)
                        noteText = ""
                    }
                }) {
                    Text("Log")
                }
            }
        }
    }
}
