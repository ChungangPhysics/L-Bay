package com.cau.lift.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cau.lift.R
import com.cau.lift.ui.theme.NavyInk
import com.cau.lift.ui.theme.PaleBlue

@Composable
internal fun HomeHeader(actions: @Composable () -> Unit = {}) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        shape = RoundedCornerShape(22.dp),
        color = NavyInk,
        contentColor = Color.White,
    ) {
        Row(
            modifier = Modifier
                .background(Brush.horizontalGradient(listOf(NavyInk, Color(0xFF32547D))))
                .padding(start = 20.dp, top = 3.dp, end = 10.dp, bottom = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "CAU lift",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "310관",
                    style = MaterialTheme.typography.titleMedium,
                    color = PaleBlue,
                )
            }
            Image(
                painter = painterResource(R.drawable.ppuangi_cutout),
                contentDescription = null,
                modifier = Modifier.size(108.dp).drawBehind {
                    val haloCenter = Offset(size.width * 0.51f, size.height * 0.53f)
                    drawCircle(
                        color = PaleBlue.copy(alpha = 0.34f),
                        radius = size.minDimension * 0.43f,
                        center = haloCenter,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    drawCircle(
                        color = PaleBlue.copy(alpha = 0.40f),
                        radius = size.minDimension * 0.37f,
                        center = haloCenter,
                    )
                },
            )
            Box(Modifier.align(Alignment.Top)) { actions() }
        }
    }
}
