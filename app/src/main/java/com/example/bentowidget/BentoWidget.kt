package com.example.bentowidget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class WidgetState(
    val isAlertActive: Boolean = false,
    val location: String = "Дніпро",
    val temperature: String = "-2°",
    val feelsLike: String = "-6°",
    val weatherDesc: String = "Хмарно, сніг",
    val powerGroup: String = "2.1",
    val hasPower: Boolean = true,
    val nextPowerChange: String = "відкл. о 14:00",
    // Масив на 24 години: true = світло є, false = відключення
    val powerSchedule24h: List<Boolean> = List(24) { hour ->
        hour !in 4..6 && hour !in 14..16 && hour !in 21..22
    },
    val event1Time: String = "10:30",
    val event1Title: String = "Зідзвон по проєкту",
    val event2Time: String = "16:00",
    val event2Title: String = "Забрати посилку",
    val steps: Int = 6420,
    val stepsGoal: Int = 10000,
    val floors: Int = 8,
    val floorsGoal: Int = 10
)

class BentoWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = WidgetState()
        val calendar = Calendar.getInstance()
        val currentMinuteOfDay = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val timelineBitmap = createPowerTimelineBitmap(state.powerSchedule24h, currentMinuteOfDay)

        provideContent {
            BentoWidgetContent(state, timelineBitmap)
        }
    }
}

fun createPowerTimelineBitmap(schedule: List<Boolean>, currentMinuteOfDay: Int): Bitmap {
    val width = 720
    val height = 42
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    val cornerRadius = 14f
    val clipPath = Path().apply {
        addRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), cornerRadius, cornerRadius, Path.Direction.CW)
    }
    canvas.save()
    canvas.clipPath(clipPath)

    val count = if (schedule.isEmpty()) 24 else schedule.size
    val segmentWidth = width.toFloat() / count

    for (i in 0 until count) {
        val isOn = schedule.getOrElse(i) { true }
        paint.color = if (isOn) android.graphics.Color.parseColor("#10B981") else android.graphics.Color.parseColor("#F59E0B")
        val left = i * segmentWidth
        val right = left + segmentWidth - 2f
        canvas.drawRect(left, 0f, right, height.toFloat(), paint)
    }

    canvas.restore()

    // Білий маркер поточного часу ("зараз")
    val markerX = (currentMinuteOfDay.coerceIn(0, 1440) / 1440f) * width
    val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    val markerWidth = 8f
    val markerRect = RectF(
        (markerX - markerWidth / 2f).coerceIn(0f, width - markerWidth),
        0f,
        (markerX + markerWidth / 2f).coerceIn(markerWidth, width.toFloat()),
        height.toFloat()
    )
    canvas.drawRoundRect(markerRect, 4f, 4f, markerPaint)

    return bitmap
}

@Composable
fun BentoWidgetContent(state: WidgetState, timelineBitmap: Bitmap) {
    val now = Date()
    val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
    val dateText = SimpleDateFormat("EEEE, d MMMM", Locale("uk", "UA")).format(now)
        .replaceFirstChar { it.uppercase() }

    val bgMain = Color(0xFF12161F)
    val bgTile = Color(0xFF1A202C)
    val alertBg = if (state.isAlertActive) Color(0xFFDC2626) else Color(0xFF1B2420)
    val alertTextColor = if (state.isAlertActive) Color.White else Color(0xFF6EE7B7)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bgMain)
            .cornerRadius(28.dp)
            .padding(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        // 1. ВЕРХНЯ ПЛИТКА: Статус тривоги + Локація
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(alertBg)
                .cornerRadius(16.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (state.isAlertActive) "🚨 ПОВІТРЯНА ТРИВОГА!" else "● ТРИВОГИ НЕМАЄ",
                style = TextStyle(
                    color = ColorProvider(alertTextColor),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "📍 ${state.location}",
                style = TextStyle(
                    color = ColorProvider(Color(0xFFE2E8F0)),
                    fontSize = 11.sp
                )
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        // 2 & 3. СЕРЕДНІЙ РЯД: Час + Погода
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .background(bgTile)
                    .cornerRadius(16.dp)
                    .padding(12.dp)
            ) {
                Text(
                    text = "ЧАС",
                    style = TextStyle(color = ColorProvider(Color(0xFF94A3B8)), fontSize = 10.sp)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = timeText,
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = dateText,
                    style = TextStyle(color = ColorProvider(Color(0xFFCBD5E1)), fontSize = 11.sp),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .background(bgTile)
                    .cornerRadius(16.dp)
                    .padding(12.dp)
            ) {
                Text(
                    text = "ПОГОДА ❄️",
                    style = TextStyle(color = ColorProvider(Color(0xFF94A3B8)), fontSize = 10.sp)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = state.temperature,
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = "відч. ${state.feelsLike}",
                        style = TextStyle(color = ColorProvider(Color(0xFF94A3B8)), fontSize = 10.sp)
                    )
                }
                Text(
                    text = state.weatherDesc,
                    style = TextStyle(color = ColorProvider(Color(0xFF7DD3FC)), fontSize = 11.sp),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        // 4. ШИРОКА ПЛИТКА: 24-годинна шкала світла (Bitmap + білий маркер)
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(if (state.hasPower) bgTile else Color(0xFF271D14))
                .cornerRadius(16.dp)
                .padding(10.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (state.hasPower) "💡 Світло є • Група ${state.powerGroup}" else "🔌 Світла немає • Група ${state.powerGroup}",
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = state.nextPowerChange,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFFCD34D)),
                        fontSize = 10.sp
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Image(
                provider = ImageProvider(timelineBitmap),
                contentDescription = "Графік відключення світла на 24 години",
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(16.dp)
            )

            Spacer(modifier = GlanceModifier.height(2.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                listOf("00", "06", "12", "18", "24").forEachIndexed { idx, label ->
                    Text(
                        text = label,
                        style = TextStyle(color = ColorProvider(Color(0xFF94A3B8)), fontSize = 9.sp),
                        modifier = if (idx < 4) GlanceModifier.defaultWeight() else GlanceModifier
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        // 5. ГОРИЗОНТАЛЬНА ПЛИТКА: Події
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(bgTile)
                .cornerRadius(16.dp)
                .padding(10.dp)
        ) {
            Text(
                text = "ПОДІЇ СЬОГОДНІ",
                style = TextStyle(color = ColorProvider(Color(0xFF94A3B8)), fontSize = 10.sp)
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(Color(0xFF1E293B))
                        .cornerRadius(10.dp)
                        .padding(6.dp)
                ) {
                    Text(text = state.event1Time, style = TextStyle(color = ColorProvider(Color(0xFF93C5FD)), fontSize = 10.sp))
                    Text(text = state.event1Title, style = TextStyle(color = ColorProvider(Color.White), fontSize = 11.sp, fontWeight = FontWeight.Medium), maxLines = 1)
                }
                Spacer(modifier = GlanceModifier.width(6.dp))
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(Color(0xFF1E293B))
                        .cornerRadius(10.dp)
                        .padding(6.dp)
                ) {
                    Text(text = state.event2Time, style = TextStyle(color = ColorProvider(Color(0xFFD8B4FE)), fontSize = 10.sp))
                    Text(text = state.event2Title, style = TextStyle(color = ColorProvider(Color.White), fontSize = 11.sp, fontWeight = FontWeight.Medium), maxLines = 1)
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        // 6. ГОРИЗОНТАЛЬНА ПЛИТКА: Активність (Кроки та Поверхи)
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(bgTile)
                .cornerRadius(16.dp)
                .padding(10.dp)
        ) {
            val stepsPct = ((state.steps.toFloat() / state.stepsGoal) * 100).toInt().coerceIn(0, 100)
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Text(
                    text = "АКТИВНІСТЬ",
                    style = TextStyle(color = ColorProvider(Color(0xFF94A3B8)), fontSize = 10.sp),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = "$stepsPct% мети",
                    style = TextStyle(color = ColorProvider(Color(0xFF34D399)), fontSize = 10.sp)
                )
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Text(
                    text = "👟 ${state.steps} / ${state.stepsGoal / 1000}k",
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = "📶 ${state.floors} / ${state.floorsGoal} пов.",
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

class BentoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BentoWidget()
}
