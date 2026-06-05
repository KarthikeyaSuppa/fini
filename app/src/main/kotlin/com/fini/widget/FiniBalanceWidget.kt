package com.fini.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.text.NumberFormat
import java.util.Locale

class FiniBalanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences("fini_app_prefs", Context.MODE_PRIVATE)
        val capital = prefs.getFloat("account_capital", 0f).toDouble()
        val formatted = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(capital)

        provideContent {
            GlanceTheme {
                BalanceWidgetContent(formatted = formatted)
            }
        }
    }
}

@Composable
private fun BalanceWidgetContent(formatted: String) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Color(0xFF1A1A2E))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "NET Balance",
                style = TextStyle(
                    color = ColorProvider(Color(0xFFD4A853)),
                    fontSize = 11.sp,
                ),
            )
            Text(
                text = formatted,
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = "Fini",
                style = TextStyle(
                    color = ColorProvider(Color(0xFFD4A853).copy(alpha = 0.6f)),
                    fontSize = 9.sp,
                ),
            )
        }
    }
}
