package pk.nivala.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import pk.nivala.app.MainActivity
import pk.nivala.app.R
import pk.nivala.core.domain.body.BodyDataSource
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

// Widget colours follow the app: coral accent on a near-black card (light card in light mode).
private val Coral = ColorProvider(day = Color(0xFFD61F45), night = Color(0xFFFF4D6D))
private val Card = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1C1C1F))
private val Track = ColorProvider(day = Color(0xFFEDEDF2), night = Color(0xFF2E2E33))
private val Ink = ColorProvider(day = Color(0xFF16161A), night = Color(0xFFF4F4F6))
private val Muted = ColorProvider(day = Color(0xFF6B6B75), night = Color(0xFFA0A0AA))
private val WaterBlue = ColorProvider(day = Color(0xFF1F7FD0), night = Color(0xFF4AA3F0))
private val WaterTile = ColorProvider(day = Color(0xFFE2F0FC), night = Color(0xFF16283A))

private fun kcal(n: Int) = NumberFormat.getIntegerInstance(Locale.US).format(n)
private fun litres(ml: Int) = String.format(Locale.US, "%.2f", ml / 1000.0).trimEnd('0').trimEnd('.')

/** Calories eaten and left today, with protein, carbs and fat; tap to open the app. */
class CaloriesWidget : GlanceAppWidget(), KoinComponent {
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(150.dp, 110.dp), DpSize(260.dp, 110.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = TodaySnapshot.load(get(), get(), get())
        provideContent { GlanceTheme { Calories(context, snap) } }
    }

    @Composable
    private fun Calories(context: Context, s: TodaySnapshot) {
        val wide = LocalSize.current.width >= 250.dp
        Column(
            GlanceModifier.fillMaxSize().cornerRadius(24.dp).background(Card).padding(14.dp)
                .clickable(actionStartActivity<MainActivity>()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(context.getString(R.string.widget_today), style = TextStyle(color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium))
            }
            Spacer(GlanceModifier.height(4.dp))
            if (!s.hasProfile) {
                Text(context.getString(R.string.widget_set_up), style = TextStyle(color = Ink, fontSize = 15.sp))
                return@Column
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(kcal(s.eatenKcal), style = TextStyle(color = Coral, fontSize = 30.sp, fontWeight = FontWeight.Bold))
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    if (s.leftKcal >= 0) context.getString(R.string.widget_left, kcal(s.leftKcal))
                    else context.getString(R.string.widget_over, kcal(-s.leftKcal)),
                    style = TextStyle(color = Muted, fontSize = 13.sp),
                    modifier = GlanceModifier.padding(bottom = 5.dp),
                )
            }
            Spacer(GlanceModifier.height(6.dp))
            LinearProgressIndicator(
                progress = s.kcalProgress,
                modifier = GlanceModifier.fillMaxWidth().height(8.dp).cornerRadius(4.dp),
                color = Coral,
                backgroundColor = Track,
            )
            Spacer(GlanceModifier.height(8.dp))
            Text(
                if (wide) context.getString(R.string.widget_macros_wide, s.proteinG, s.carbsG, s.fatG, kcal(s.goalKcal))
                else context.getString(R.string.widget_macros, s.proteinG, s.carbsG, s.fatG),
                style = TextStyle(color = Ink, fontSize = 12.sp),
                maxLines = 1,
            )
        }
    }
}

/** Water today with a one-tap "+ glass" button. */
class WaterWidget : GlanceAppWidget(), KoinComponent {
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(110.dp, 110.dp), DpSize(220.dp, 110.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = TodaySnapshot.load(get(), get(), get())
        provideContent { GlanceTheme { Water(context, snap) } }
    }

    @Composable
    private fun Water(context: Context, s: TodaySnapshot) {
        val wide = LocalSize.current.width >= 200.dp
        Column(
            GlanceModifier.fillMaxSize().cornerRadius(24.dp).background(Card).padding(14.dp)
                .clickable(actionStartActivity<MainActivity>()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(GlanceModifier.size(28.dp).cornerRadius(10.dp).background(WaterTile), contentAlignment = Alignment.Center) {
                    Image(ImageProvider(R.drawable.ic_widget_drop), null, GlanceModifier.size(16.dp), colorFilter = ColorFilter.tint(WaterBlue))
                }
                Spacer(GlanceModifier.width(8.dp))
                Text(context.getString(R.string.widget_water), style = TextStyle(color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium))
            }
            Spacer(GlanceModifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(litres(s.waterMl), style = TextStyle(color = WaterBlue, fontSize = 26.sp, fontWeight = FontWeight.Bold))
                Text(" / ${litres(s.waterGoalMl)} L", style = TextStyle(color = Muted, fontSize = 13.sp), modifier = GlanceModifier.padding(bottom = 4.dp))
            }
            Spacer(GlanceModifier.height(6.dp))
            LinearProgressIndicator(
                progress = s.waterProgress,
                modifier = GlanceModifier.fillMaxWidth().height(8.dp).cornerRadius(4.dp),
                color = WaterBlue,
                backgroundColor = Track,
            )
            Spacer(GlanceModifier.defaultWeight())
            Row(GlanceModifier.fillMaxWidth()) {
                WaterButton(context.getString(R.string.widget_glass), 250, GlanceModifier.defaultWeight())
                if (wide) {
                    Spacer(GlanceModifier.width(8.dp))
                    WaterButton(context.getString(R.string.widget_bottle), 500, GlanceModifier.defaultWeight())
                }
            }
        }
    }

    @Composable
    private fun WaterButton(label: String, ml: Int, modifier: GlanceModifier) {
        Box(
            modifier.height(36.dp).cornerRadius(18.dp).background(WaterTile)
                .clickable(actionRunCallback<AddWaterAction>(actionParametersOf(AddWaterAction.ML to ml))),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, style = TextStyle(color = WaterBlue, fontSize = 14.sp, fontWeight = FontWeight.Bold))
        }
    }
}

class AddWaterAction : ActionCallback, KoinComponent {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        get<BodyDataSource>().addWater(LocalDate.now(), parameters[ML] ?: 250)
        NivalaWidgets.refresh(context)
    }

    companion object {
        val ML = ActionParameters.Key<Int>("ml")
    }
}

class CaloriesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CaloriesWidget()
}

class WaterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WaterWidget()
}

object NivalaWidgets {
    suspend fun refresh(context: Context) {
        CaloriesWidget().updateAll(context)
        WaterWidget().updateAll(context)
    }
}
