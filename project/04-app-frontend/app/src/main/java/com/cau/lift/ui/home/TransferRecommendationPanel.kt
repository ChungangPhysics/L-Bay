package com.cau.lift.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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
    onArrived: (Int) -> Unit,
) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("추천 경로 · 환승 1회", style = MaterialTheme.typography.labelLarge)
            Text("${departure.floorLabel()}에서 ${transfer.first}번 탑승\n${transfer.floor.floorLabel()}에서 ${transfer.second}번 환승")
            TextButton(onClick = onShowMap) { Text("환승층 도면 보기") }
            Button(onClick = { onArrived(transfer.floor) }) {
                Text("${transfer.floor.floorLabel()} 도착 · 다음 호기 추천")
            }
        }
    }
}
