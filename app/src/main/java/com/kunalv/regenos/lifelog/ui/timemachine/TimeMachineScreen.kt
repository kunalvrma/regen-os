package com.kunalv.regenos.lifelog.ui.timemachine

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TimeMachineScreen(viewModel: TimeMachineViewModel) {
    val lazyPagingItems = viewModel.pagedDays.collectAsLazyPagingItems()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Time Machine", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(16.dp))
        
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(lazyPagingItems.itemCount) { index ->
                val day = lazyPagingItems[index]
                if (day != null) {
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            val format = SimpleDateFormat("MMM dd, yyyy - HH:mm", Locale.getDefault())
                            Text(text = "Started: ${format.format(Date(day.startTimestamp))}")
                            if (day.endTimestamp != null) {
                                Text(text = "Ended: ${format.format(Date(day.endTimestamp))}")
                            }
                            if (day.aiSummaryJson != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = "Summary: ${day.aiSummaryJson}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (day.mirrorToast != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = "Mirror: ${day.mirrorToast}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
