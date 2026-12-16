package com.auratv.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Glass = Color(0xB8203448)
private val Glass2 = Color(0xD91A3044)
private val Cyan = Color(0xFF8CDBF7)
private val Soft = Color(0xFFD8E8F2)
private val FocusBlue = Color(0xCC2B83AA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        setContent { AuraApp() }
    }
}

data class TvApp(val label: String, val packageName: String, val icon: Drawable)
private enum class Page { HOME, APPS, CONTROL, SETTINGS }

@Composable fun AuraApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("aura_settings", Context.MODE_PRIVATE) }
    var page by remember { mutableStateOf(Page.HOME) }
    var controlOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = controlOpen || page != Page.HOME) { if (controlOpen) controlOpen = false else page = Page.HOME }
    var apps by remember { mutableStateOf(loadApps(context)) }
    var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(15000) } }
    val time = remember(now) { SimpleDateFormat("HH:mm", Locale("ru")).format(Date(now)) }
    val date = remember(now) { SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(Date(now)).replaceFirstChar { it.uppercase() } }
    fun open(app: TvApp) { context.packageManager.getLaunchIntentForPackage(app.packageName)?.let { context.startActivity(it) } }
    fun saveFavorites(s: Set<String>) { favorites = s; prefs.edit().putStringSet("favorites", s).apply() }
    Box(Modifier.fillMaxSize().background(Color(0xFF071421))) {
        Image(painterResource(R.drawable.wallpaper_tropical), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x33051420), Color(0x11142639), Color(0x9906111D)))))
        Box(Modifier.fillMaxSize().padding(horizontal = 42.dp, vertical = 25.dp)) {
            when (page) {
                Page.HOME -> Box(Modifier.fillMaxSize()) { Home(time, date, apps, favorites, { page = Page.APPS }, { controlOpen = true }, { page = Page.SETTINGS }, ::open); if (controlOpen) ControlOverlay(context, { controlOpen = false }, { page = Page.SETTINGS }) }
                Page.APPS -> AppsPage(apps, favorites, ::open, { a -> saveFavorites(if (a.packageName in favorites) favorites - a.packageName else favorites + a.packageName) })
                Page.SETTINGS -> SettingsPage({ page = Page.HOME })
                Page.CONTROL -> { /* Панель управления отображается поверх HOME */ }
            }
        }
    }
}

@Composable private fun Home(time: String, date: String, apps: List<TvApp>, favorites: Set<String>, all: () -> Unit, control: () -> Unit, settings: () -> Unit, open: (TvApp) -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Surface(color = Glass, shape = RoundedCornerShape(30.dp), modifier = Modifier.align(Alignment.TopStart)) {
            Row(Modifier.padding(horizontal = 15.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Wifi, null, tint = Cyan, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(8.dp)); Text("Wi-Fi", color = Color.White, fontSize = 13.sp) }
        }
        Row(Modifier.align(Alignment.TopEnd), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundAction(Icons.Default.Tune, "Пункт управления", control)
            RoundAction(Icons.Default.Apps, "Все приложения", all)
            RoundAction(Icons.Default.Settings, "Настройки", settings)
        }
        Column(Modifier.align(Alignment.Center).offset(y = (-8).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(greeting(), color = Color(0xFFEAF5FC), fontSize = 25.sp, fontWeight = FontWeight.Light)
            Text(time, color = Color.White, fontSize = 70.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = (-2).sp, lineHeight = 76.sp)
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Cloud, null, tint = Cyan, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(7.dp)); Text("$date · Егорьевск  −4°", color = Soft, fontSize = 14.sp) }
        }
        Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier.fillMaxWidth(0.90f)
                    .height(70.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xAA142B3D), Color(0xD927465B), Color(0xAA142B3D))))
                    .border(1.dp, Color(0x557FC9E8), RoundedCornerShape(22.dp))
                    .padding(horizontal = 18.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val shown = apps.filter { it.packageName in favorites }.ifEmpty { apps.take(7) }
                shown.take(7).forEach { DockIcon(it, open) }
                DockAllApps(all)
            }
        }
    }
}

@Composable private fun RoundAction(icon: ImageVector, label: String, click: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(onClick = click, color = if (focused) FocusBlue else Color(0x77304B60), shape = CircleShape, modifier = Modifier.size(43.dp).border(if (focused) 2.dp else 1.dp, if (focused) Cyan else Color(0x557FC9E8), CircleShape).onFocusChanged { focused = it.isFocused }.focusable()) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(20.dp)) }
    }
}

@Composable private fun DockIcon(app: TvApp, open: (TvApp) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(Modifier.width(48.dp).height(56.dp).onFocusChanged { focused = it.isFocused }.focusable().clickable { open(app) }) {
        if (focused) Text(app.label, color = Color.White, fontSize = 9.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.TopCenter).offset(y = (-25).dp).zIndex(2f)
                .clip(RoundedCornerShape(6.dp)).background(Color(0xE6142B48)).padding(horizontal = 6.dp, vertical = 3.dp))
        Image(remember(app.packageName) { app.icon.toBitmapCompat() }, app.label,
            Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).size(if (focused) 34.dp else 31.dp)
                .then(if (focused) Modifier.border(2.dp, Cyan, RoundedCornerShape(9.dp)).padding(2.dp) else Modifier))
    }
}

@Composable private fun DockAllApps(click: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(Modifier.width(48.dp).height(56.dp).onFocusChanged { focused = it.isFocused }.focusable().clickable { click() }) {
        if (focused) Text("Все приложения", color = Color.White, fontSize = 9.sp, maxLines = 1,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-25).dp).zIndex(2f)
                .clip(RoundedCornerShape(6.dp)).background(Color(0xE6142B48)).padding(horizontal = 5.dp, vertical = 3.dp))
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).size(if (focused) 36.dp else 33.dp)
            .then(if (focused) Modifier.border(2.dp, Cyan, RoundedCornerShape(9.dp)).background(Color(0x553B83B8), RoundedCornerShape(9.dp)) else Modifier), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.MoreHoriz, "Все приложения", tint = Color.White, modifier = Modifier.size(25.dp))
        }
    }
}

@Composable private fun AppsPage(apps: List<TvApp>, favorites: Set<String>, open: (TvApp) -> Unit, favorite: (TvApp) -> Unit) {
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(25.dp)).background(Glass2).border(1.dp, Color(0x557FC9E8), RoundedCornerShape(25.dp)).padding(horizontal = 25.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Apps, null, tint = Cyan, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(10.dp)); Text("Все приложения", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Medium); Spacer(Modifier.weight(1f)); Text("${apps.size} прилож.", color = Soft, fontSize = 13.sp) }
        Spacer(Modifier.height(17.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(6), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 10.dp)) {
            items(apps, key = { it.packageName }) { app ->
                var focused by remember { mutableStateOf(false) }
                Surface(onClick = { open(app) }, color = if (focused) FocusBlue else Color(0x443B5D73), shape = RoundedCornerShape(13.dp), modifier = Modifier.height(91.dp).border(if (focused) 2.dp else 1.dp, if (focused) Cyan else Color(0x337FC9E8), RoundedCornerShape(13.dp)).onFocusChanged { focused = it.isFocused }.focusable()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Image(remember(app.packageName) { app.icon.toBitmapCompat() }, app.label, Modifier.size(39.dp)); Spacer(Modifier.height(5.dp)); Text(app.label, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
        Spacer(Modifier.height(5.dp)); Text("← ↑ → ↓ — выбрать       OK — открыть       Назад — закрыть", color = Soft, fontSize = 10.sp)
    }
}

@Composable private fun ControlOverlay(context: Context, close: () -> Unit, settings: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        // Tap outside the compact panel to dismiss it without leaving the desktop.
        Box(Modifier.fillMaxSize().clickable { close() })
        Column(Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 2.dp).width(280.dp)
            .clip(RoundedCornerShape(19.dp)).background(Glass2).border(1.dp, Color(0x887FC9E8), RoundedCornerShape(19.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Пункт управления", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                IconButton(onClick = close, modifier = Modifier.size(30.dp)) { Icon(Icons.Default.Close, "Закрыть", tint = Soft) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { ControlTile("Wi-Fi", "Настройки сети", Icons.Default.Wifi) { openSystem(context, "android.settings.WIFI_SETTINGS") }; ControlTile("Bluetooth", "Устройства", Icons.Default.Bluetooth) { openSystem(context, "android.settings.BLUETOOTH_SETTINGS") } }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { ControlTile("Память", "Хранилище", Icons.Default.Memory) { openSystem(context, "android.settings.INTERNAL_STORAGE_SETTINGS") }; ControlTile("Фон", "Оформление", Icons.Default.DarkMode) { settings() } }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { ControlTile("Звук", "Параметры звука", Icons.Default.VolumeUp) { openSystem(context, "android.settings.SOUND_SETTINGS") }; ControlTile("Обновления", "Система", Icons.Default.Refresh) { openSystem(context, "android.settings.SYSTEM_UPDATE_SETTINGS") } }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { ControlTile("Главный экран", "Настройки AURA", Icons.Default.Home) { settings() }; ControlTile("Настройки ТВ", "Системные", Icons.Default.Settings) { openSystem(context, "android.settings.SETTINGS") } }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { ControlTile("Входы ТВ", "Источники сигнала", Icons.Default.Input) { openSystem(context, "android.settings.DISPLAY_SETTINGS") } }
        }
    }
}

@Composable private fun ControlTile(title: String, sub: String, icon: ImageVector, click: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(onClick = click, color = if (focused) FocusBlue else Color(0x553B5D73), shape = RoundedCornerShape(13.dp), modifier = Modifier.width(123.dp).height(50.dp).border(if (focused) 2.dp else 1.dp, if (focused) Cyan else Color(0x337FC9E8), RoundedCornerShape(13.dp)).onFocusChanged { focused = it.isFocused }.focusable()) {
        Row(Modifier.padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = Cyan, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(6.dp)); Column { Text(title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Medium, maxLines = 1); Text(sub, color = Soft, fontSize = 7.sp, maxLines = 2) } }
    }
}

@Composable private fun SettingsPage(back: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("aura_settings", Context.MODE_PRIVATE) }
    var selected by remember { mutableStateOf("Внешний вид") }
    var style by remember { mutableStateOf(prefs.getString("style", "Glass") ?: "Glass") }
    var opacity by remember { mutableFloatStateOf(prefs.getFloat("opacity", .70f)) }
    var iconSize by remember { mutableStateOf(prefs.getString("icon_size", "Средний") ?: "Средний") }
    var animations by remember { mutableStateOf(prefs.getBoolean("animations", true)) }
    var showDate by remember { mutableStateOf(prefs.getBoolean("show_date", true)) }
    var showWeather by remember { mutableStateOf(prefs.getBoolean("show_weather", true)) }
    val menu = listOf("Внешний вид" to Icons.Default.Tv, "Обои" to Icons.Default.Wallpaper, "Панель приложений" to Icons.Default.Apps, "Иконки" to Icons.Default.Star, "Анимация" to Icons.Default.AutoAwesome, "Пульт" to Icons.Default.SettingsRemote, "Погода и часы" to Icons.Default.Cloud, "Заставка" to Icons.Default.Slideshow, "Профили" to Icons.Default.Person, "Система" to Icons.Default.Info)
    Row(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(Glass2).border(1.dp, Color(0x557FC9E8), RoundedCornerShape(24.dp)).padding(20.dp)) {
        Column(Modifier.width(235.dp).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("⚙  Настройки главного экрана", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f)); TextButton(onClick = back) { Text("Готово") } }
            Spacer(Modifier.height(15.dp))
            menu.forEach { (name, icon) ->
                val active = selected == name
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(10.dp)).background(if (active) FocusBlue else Color.Transparent).border(if (active) 1.dp else 0.dp, if (active) Cyan else Color.Transparent, RoundedCornerShape(10.dp)).clickable { selected = name }.focusable(), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = if (active) Color.White else Soft, modifier = Modifier.padding(9.dp).size(17.dp)); Text(name, color = Color.White, fontSize = 12.sp) }
            }
        }
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(17.dp)).background(Color(0x443B5D73)).padding(20.dp)) {
            Text(selected, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium); Spacer(Modifier.height(17.dp))
            when (selected) {
                "Внешний вид" -> {
                    Text("Стиль оформления", color = Soft, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 9.dp, bottom = 17.dp)) { listOf("Glass", "Aurora", "Minimal").forEach { item -> Surface(onClick = { style = item; prefs.edit().putString("style", item).apply() }, color = if (style == item) FocusBlue else Glass, shape = RoundedCornerShape(12.dp), modifier = Modifier.width(100.dp).height(58.dp).border(if (style == item) 2.dp else 1.dp, if (style == item) Cyan else Color(0x557FC9E8), RoundedCornerShape(12.dp))) { Box(contentAlignment = Alignment.Center) { Text(item, color = Color.White, fontSize = 12.sp) } } } }
                    Text("Прозрачность панелей · ${(opacity * 100).toInt()}%", color = Soft, fontSize = 12.sp)
                    Slider(value = opacity, onValueChange = { opacity = it; prefs.edit().putFloat("opacity", it).apply() })
                    Text("Размер иконок", color = Soft, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Маленький", "Средний", "Большой").forEach { item -> FilterChip(selected = iconSize == item, onClick = { iconSize = item; prefs.edit().putString("icon_size", item).apply() }, label = { Text(item, fontSize = 11.sp) }) } }
                }
                "Анимация" -> SettingSwitch("Плавная анимация", animations) { animations = it; prefs.edit().putBoolean("animations", it).apply() }
                "Погода и часы" -> { SettingSwitch("Показывать дату", showDate) { showDate = it; prefs.edit().putBoolean("show_date", it).apply() }; SettingSwitch("Показывать погоду", showWeather) { showWeather = it; prefs.edit().putBoolean("show_weather", it).apply() } }
                "Обои" -> Text("Текущие обои: тропический пейзаж. Выбор других обоев будет добавлен отдельно.", color = Soft, fontSize = 13.sp)
                "Панель приложений", "Иконки" -> Text("Размер и отображение иконок настраиваются в разделе «Внешний вид».", color = Soft, fontSize = 13.sp)
                else -> Text("Параметры раздела «$selected».", color = Soft, fontSize = 13.sp)
            }
        }
    }
}

@Composable private fun SettingSwitch(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(label, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f)); Switch(checked = checked, onCheckedChange = change) }
}

private fun greeting() = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) { in 5..11 -> "Доброе утро"; in 12..17 -> "Добрый день"; in 18..22 -> "Добрый вечер"; else -> "Доброй ночи" }
private fun openSystem(context: Context, action: String) { runCatching { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
private fun loadApps(context: Context): List<TvApp> { val pm = context.packageManager; val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER); return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL).filter { it.activityInfo.packageName != context.packageName }.distinctBy { it.activityInfo.packageName }.map { TvApp(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }.sortedBy { it.label.lowercase(Locale.getDefault()) } }
private fun Drawable.toBitmapCompat(): androidx.compose.ui.graphics.ImageBitmap { val w = intrinsicWidth.coerceIn(1, 256).takeIf { it > 0 } ?: 96; val h = intrinsicHeight.coerceIn(1, 256).takeIf { it > 0 } ?: 96; val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val canvas = Canvas(bitmap); setBounds(0, 0, canvas.width, canvas.height); draw(canvas); return bitmap.asImageBitmap() }
