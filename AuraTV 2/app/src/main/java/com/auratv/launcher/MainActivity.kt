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
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Night = Color(0xFF071421)
private val Glass = Color(0x883B5870)
private val GlassStrong = Color(0xCC172F43)
private val Cyan = Color(0xFF83DFFF)
private val SoftText = Color(0xFFD4E5F0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        setContent { AuraApp() }
    }
}

data class TvApp(val label: String, val packageName: String, val icon: Drawable)
private enum class Page { HOME, APPS, CONTROL, SETTINGS, WALLPAPERS }

@Composable
fun AuraApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("aura_settings", Context.MODE_PRIVATE) }
    var page by remember { mutableStateOf(Page.HOME) }
    BackHandler(enabled = page != Page.HOME) { page = Page.HOME }
    var selectedWallpaper by remember { mutableStateOf(prefs.getString("wallpaper", "Тропическая гора") ?: "Тропическая гора") }
    var glassEnabled by remember { mutableStateOf(prefs.getBoolean("glass", true)) }
    var animationsEnabled by remember { mutableStateOf(prefs.getBoolean("animations", true)) }
    var nightMode by remember { mutableStateOf(prefs.getBoolean("night", true)) }
    var showClock by remember { mutableStateOf(prefs.getBoolean("clock", true)) }
    var favoritePackages by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()) }
    var apps by remember { mutableStateOf(loadApps(context)) }
    var clockNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockNow = System.currentTimeMillis()
            delay(15_000)
        }
    }
    val date = remember(clockNow) { SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(Date(clockNow)).replaceFirstChar { it.uppercase() } }
    val time = remember(clockNow) { SimpleDateFormat("HH:mm", Locale("ru")).format(Date(clockNow)) }

    fun persistFavorites(next: Set<String>) { favoritePackages = next; prefs.edit().putStringSet("favorites", next).apply() }
    fun openApp(app: TvApp) { context.packageManager.getLaunchIntentForPackage(app.packageName)?.let { context.startActivity(it) } }

    Box(Modifier.fillMaxSize().background(Night)) {
        Image(painter = painterResource(id = R.drawable.wallpaper_tropical), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        // Dark glass overlay preserves contrast while keeping the selected landscape visible.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x44051320), Color(0x22243F55), Color(0xAA06101A)))))
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x223C91A9), Color.Transparent), radius = 1050f)))
        Box(Modifier.fillMaxWidth().height(260.dp).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA06101A)))))
        Box(Modifier.fillMaxSize().padding(horizontal = 54.dp, vertical = 28.dp)) {
            when (page) {
                Page.HOME -> HomeScreen(selectedWallpaper, time, date, showClock,
                    apps.filter { it.packageName in favoritePackages }.ifEmpty { apps.take(7) }, apps.size,
                    { apps = loadApps(context); page = Page.APPS }, ::openApp,
                    { page = Page.CONTROL }, { page = Page.SETTINGS })
                Page.APPS -> AppsScreen(apps, favoritePackages, ::openApp, { app -> persistFavorites(if (app.packageName in favoritePackages) favoritePackages - app.packageName else favoritePackages + app.packageName) })
                Page.CONTROL -> ControlScreen(context)
                Page.SETTINGS -> SettingsScreen(glassEnabled, { glassEnabled = it; prefs.edit().putBoolean("glass", it).apply() }, animationsEnabled, { animationsEnabled = it; prefs.edit().putBoolean("animations", it).apply() }, nightMode, { nightMode = it; prefs.edit().putBoolean("night", it).apply() }, showClock, { showClock = it; prefs.edit().putBoolean("clock", it).apply() }, selectedWallpaper) { page = Page.WALLPAPERS }
                Page.WALLPAPERS -> WallpaperScreen(selectedWallpaper) { selectedWallpaper = it; prefs.edit().putString("wallpaper", it).apply(); page = Page.SETTINGS }
            }
        }
    }
}

@Composable
private fun NavButton(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val bg by animateColorAsState(if (selected || focused) Color(0xCC28799C) else Color(0x55344F64), label = "nav")
    Surface(onClick = onClick, color = bg, shape = RoundedCornerShape(18.dp), modifier = Modifier.onFocusChanged { focused = it.isFocused }.focusable()) {
        Row(Modifier.padding(horizontal = 19.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(9.dp)); Text(label, color = Color.White, fontSize = 15.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        }
    }
}

@Composable
private fun HomeScreen(
    wallpaper: String, time: String, date: String, showClock: Boolean,
    favorites: List<TvApp>, appCount: Int, onAllApps: () -> Unit,
    onOpen: (TvApp) -> Unit, onControl: () -> Unit, onSettings: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.align(Alignment.TopStart), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Wifi, null, tint = Color(0xFFD8F3FF), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text("AURA TV", color = Color(0xFFD9F2FF), fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
        }
        Row(Modifier.align(Alignment.TopEnd), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickCircle(Icons.Default.Tune, "Пункт управления", onControl)
            QuickCircle(Icons.Default.Apps, "Все приложения", onAllApps)
            QuickCircle(Icons.Default.Settings, "Настройки", onSettings)
        }
        Column(
            Modifier.align(Alignment.Center).padding(bottom = 62.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(greetingForNow(), color = Color(0xFFE6F4FC), fontSize = 25.sp, fontWeight = FontWeight.Light)
            if (showClock) {
                Text(time, color = Color.White, fontSize = 92.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = (-3).sp)
                Text("$date  ·  Егорьевск", color = Color(0xFFD6E8F2), fontSize = 17.sp)
            }
            Spacer(Modifier.height(12.dp))
            Surface(color = Color(0x55314F65), shape = CircleShape) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Landscape, null, tint = Cyan, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp)); Text(wallpaper, color = Color.White, fontSize = 13.sp)
                }
            }
        }
        Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier.clip(RoundedCornerShape(27.dp)).background(Brush.horizontalGradient(listOf(Color(0xAA142B3D), Color(0xCC27465B), Color(0xAA142B3D))))
                    .border(1.dp, Color(0x667FC9E8), RoundedCornerShape(27.dp)).padding(horizontal = 18.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                favorites.take(8).forEach { DockApp(it, onOpen) }
                ActionCard("Все приложения", Icons.Default.Apps, onAllApps)
            }
            Spacer(Modifier.height(8.dp))
            Text("$appCount приложений  ·  OK — открыть  ·  Назад — выход", color = Color(0xFFB7CFDD), fontSize = 11.sp)
        }
    }
}

@Composable
private fun QuickCircle(icon: ImageVector, label: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(onClick = onClick, color = if (focused) Color(0xCC347FA2) else Color(0x77304B60), shape = CircleShape,
        modifier = Modifier.size(49.dp).border(1.dp, Color(0x667FC9E8), CircleShape)
            .onFocusChanged { focused = it.isFocused }.focusable()) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(23.dp)) }
    }
}

@Composable
private fun DockApp(app: TvApp, onOpen: (TvApp) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.16f else 1f, label = "dockScale")
    Surface(onClick = { onOpen(app) }, color = if (focused) Color(0xCC347FA2) else Color(0x553B5D73),
        shape = RoundedCornerShape(18.dp), modifier = Modifier.size(68.dp).scale(scale)
            .border(if (focused) 2.dp else 1.dp, if (focused) Cyan else Color(0x447FC9E8), RoundedCornerShape(18.dp))
            .onFocusChanged { focused = it.isFocused }.focusable()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Image(bitmap = remember(app.packageName) { app.icon.toBitmapCompat() }, contentDescription = app.label, modifier = Modifier.size(37.dp))
            Text(app.label, color = Color.White, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun greetingForNow(): String = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Доброе утро"
    in 12..17 -> "Добрый день"
    in 18..22 -> "Добрый вечер"
    else -> "Доброй ночи"
}

@Composable
private fun AppCard(app: TvApp, onOpen: (TvApp) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, label = "appScale")
    Surface(onClick = { onOpen(app) }, color = if (focused) Color(0xCC347FA2) else Glass, shape = RoundedCornerShape(22.dp), modifier = Modifier.size(width = 116.dp, height = 126.dp).scale(scale).onFocusChanged { focused = it.isFocused }.focusable()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.padding(8.dp)) {
            Image(bitmap = remember(app.packageName) { app.icon.toBitmapCompat() }, contentDescription = app.label, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(10.dp)); Text(app.label, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ActionCard(label: String, icon: ImageVector, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(onClick = onClick, color = if (focused) Color(0xCC347FA2) else Glass, shape = RoundedCornerShape(22.dp), modifier = Modifier.size(width = 116.dp, height = 126.dp).onFocusChanged { focused = it.isFocused }.focusable()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Icon(icon, null, tint = Cyan, modifier = Modifier.size(39.dp)); Spacer(Modifier.height(10.dp)); Text(label, color = Color.White, fontSize = 12.sp) }
    }
}

@Composable
private fun AppsScreen(apps: List<TvApp>, favorites: Set<String>, onOpen: (TvApp) -> Unit, onFavorite: (TvApp) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text("Все приложения", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text("OK — открыть · удержание или кнопка избранного — закрепить", color = SoftText, fontSize = 13.sp)
        Spacer(Modifier.height(15.dp))
        LazyVerticalGrid(columns = GridCells.Adaptive(142.dp), verticalArrangement = Arrangement.spacedBy(13.dp), horizontalArrangement = Arrangement.spacedBy(13.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(apps, key = { it.packageName }) { app ->
                var focused by remember { mutableStateOf(false) }
                Surface(onClick = { onOpen(app) }, color = if (focused) Color(0xCC347FA2) else Glass, shape = RoundedCornerShape(20.dp), modifier = Modifier.height(112.dp).onFocusChanged { focused = it.isFocused }.focusable()) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(bitmap = remember(app.packageName) { app.icon.toBitmapCompat() }, contentDescription = app.label, modifier = Modifier.size(43.dp))
                        Spacer(Modifier.width(10.dp)); Text(app.label, color = Color.White, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onFavorite(app) }) { Icon(if (app.packageName in favorites) Icons.Default.Star else Icons.Default.StarBorder, null, tint = if (app.packageName in favorites) Color(0xFFFFD36E) else SoftText) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlScreen(context: Context) {
    val wifi = remember { runCatching { val cm = context.getSystemService(android.net.wifi.WifiManager::class.java); cm?.isWifiEnabled == true }.getOrDefault(false) }
    Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Text("Центр управления", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text("Быстрый доступ к системным функциям приставки", color = SoftText, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ControlTile("Wi-Fi", if (wifi) "Включён" else "Состояние", Icons.Default.Wifi) { openSystem(context, "android.settings.WIFI_SETTINGS") }
            ControlTile("Bluetooth", "Настройки", Icons.Default.Bluetooth) { openSystem(context, "android.settings.BLUETOOTH_SETTINGS") }
            ControlTile("Звук", "Громкость", Icons.Default.VolumeUp) { openSystem(context, "android.settings.SOUND_SETTINGS") }
            ControlTile("Экран", "Дисплей", Icons.Default.Tv) { openSystem(context, "android.settings.DISPLAY_SETTINGS") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ControlTile("Сеть", "Подключения", Icons.Default.Language) { openSystem(context, "android.settings.NETWORK_OPERATOR_SETTINGS") }
            ControlTile("Приложения", "Управление", Icons.Default.AppSettingsAlt) { openSystem(context, "android.settings.MANAGE_APPLICATIONS_SETTINGS") }
            ControlTile("Система", "Настройки", Icons.Default.Settings) { openSystem(context, "android.settings.SETTINGS") }
        }
        Text("Системные переключатели открывают настройки Android: доступность прямого включения зависит от прошивки и разрешений.", color = Color(0xFF9FB8C8), fontSize = 12.sp)
    }
}

@Composable
private fun ControlTile(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(onClick = onClick, color = if (focused) Color(0xCC347FA2) else Glass, shape = RoundedCornerShape(20.dp), modifier = Modifier.width(150.dp).height(105.dp).onFocusChanged { focused = it.isFocused }.focusable()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.Center) { Icon(icon, null, tint = Cyan, modifier = Modifier.size(27.dp)); Spacer(Modifier.height(7.dp)); Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp); Text(subtitle, color = SoftText, fontSize = 11.sp) }
    }
}

@Composable
private fun SettingsScreen(glass: Boolean, onGlass: (Boolean) -> Unit, animations: Boolean, onAnimations: (Boolean) -> Unit, night: Boolean, onNight: (Boolean) -> Unit, clock: Boolean, onClock: (Boolean) -> Unit, wallpaper: String, onWallpapers: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text("Настройки AURA TV", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(13.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SettingGroup("Внешний вид") {
                SettingSwitch("Стеклянные панели", glass, onGlass)
                SettingSwitch("Плавные анимации", animations, onAnimations)
                SettingSwitch("Ночной режим", night, onNight)
                SettingSwitch("Часы на главном экране", clock, onClock)
            }
            SettingGroup("Обои и атмосфера") {
                Text("Текущая сцена", color = SoftText, fontSize = 13.sp)
                Text(wallpaper, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Button(onClick = onWallpapers, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF28799C))) { Icon(Icons.Default.Wallpaper, null); Spacer(Modifier.width(8.dp)); Text("Выбрать обои") }
                Text("Автоматическая смена освещения и погодные эффекты будут подключены к библиотеке сцен.", color = Color(0xFF9FB8C8), fontSize = 11.sp)
            }
            SettingGroup("Система") {
                Text("AURA TV · версия 1.0 alpha", color = Color.White, fontSize = 15.sp)
                Text("Android TV · управление пультом", color = SoftText, fontSize = 12.sp)
                Text("Без рекламы и платных функций", color = SoftText, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SettingGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.width(280.dp).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(Glass).padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) { Text(label, color = SoftText, fontSize = 13.sp, modifier = Modifier.weight(1f)); Switch(checked = checked, onCheckedChange = onChecked) }
}

@Composable
private fun WallpaperScreen(current: String, onSelect: (String) -> Unit) {
    val scenes = listOf("Тропическая гора", "Горный рассвет", "Солнечные горы", "Закат над лесом", "Звёздная ночь", "Альпийское озеро", "Сосновый лес", "Морской берег", "Туманный водопад", "Ночной мегаполис", "Пустынные дюны", "Северное сияние", "Тропический пляж", "Осенний лес", "Снежные вершины", "Лавандовые поля", "Японский сад", "Скалистое побережье", "Изумрудная долина", "Космическая станция", "Минималистичный горизонт", "Острова в тумане", "Речной каньон", "Вулканическое озеро", "Город у моря", "Лесная река", "Ледниковая бухта", "Небесные облака", "Лунные горы", "Зелёные холмы")
    Column(Modifier.fillMaxSize()) {
        Text("Библиотека обоев", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text("Сцена по умолчанию — гора и тропический лес из макета", color = SoftText, fontSize = 14.sp)
        Spacer(Modifier.height(15.dp))
        LazyVerticalGrid(columns = GridCells.Adaptive(190.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(scenes) { scene ->
                var focused by remember { mutableStateOf(false) }
                Surface(onClick = { onSelect(scene) }, color = if (scene == current || focused) Color(0xCC28799C) else Glass, shape = RoundedCornerShape(18.dp), modifier = Modifier.height(82.dp).onFocusChanged { focused = it.isFocused }.focusable()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Landscape, null, tint = Cyan, modifier = Modifier.size(30.dp)); Spacer(Modifier.width(12.dp)); Column { Text(scene, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold); Text(if (scene == current) "Выбрано" else "Предпросмотр", color = SoftText, fontSize = 11.sp) } }
                }
            }
        }
    }
}

private fun openSystem(context: Context, action: String) {
    runCatching { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun loadApps(context: Context): List<TvApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
    return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        .filter { it.activityInfo.packageName != context.packageName }
        .distinctBy { it.activityInfo.packageName }
        .map { TvApp(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
}

private fun Drawable.toBitmapCompat(): androidx.compose.ui.graphics.ImageBitmap {
    val width = intrinsicWidth.coerceIn(1, 256).takeIf { it > 0 } ?: 96
    val height = intrinsicHeight.coerceIn(1, 256).takeIf { it > 0 } ?: 96
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap.asImageBitmap()
}
