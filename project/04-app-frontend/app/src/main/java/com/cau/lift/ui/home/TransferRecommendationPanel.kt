package com.cau.lift.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.floorLabel

@Composable
internal fun TransferRecommendationPanel(
    departure: Int,
    destination: Int,
    transfer: TransferMapRoute,
    onShowMap: () -> Unit,
    onShowDetails: (Int) -> Unit,
) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("모의 추천 · 환승 1회", style = MaterialTheme.typography.labelLarge)
            Text("${departure.floorLabel()} → ${transfer.floor.floorLabel()} → ${destination.floorLabel()}",
                style = MaterialTheme.typography.titleLarge)
            Text(transfer.changeLabel)
            TextButton(onClick = onShowMap) { Text("환승층 도면 보기") }
            TextButton(onClick = { onShowDetails(transfer.first) }) {
                Text("첫 번째 호기 · ${transfer.first}번 상세")
            }
            TextButton(onClick = { onShowDetails(transfer.second) }) {
                Text("갈아탈 호기 · ${transfer.second}번 상세")
            }
        }
    }
}
