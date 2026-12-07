
package com.mokhalad.aura

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LauncherApp(
    val name: String,
    val packageName: String,
    val icon: Drawable
)

val appCategories = listOf(
    "الكل",
    "المفضلة",
    "التواصل",
    "الألعاب",
    "التصوير",
    "الإنتاجية",
    "الترفيه",
    "الأدوات"
)

fun classifyApp(app: LauncherApp): String {
    val value = (
            app.name + " " + app.packageName
            ).lowercase(Locale.ROOT)

    return when {
        listOf(
            "whatsapp", "telegram", "messenger",
            "facebook", "instagram", "snapchat",
            "tiktok", "discord", "twitter",
            "com.whatsapp", "com.instagram"
        ).any { value.contains(it) } -> "التواصل"

        listOf(
            "game", "games", "pubg", "freefire",
            "minecraft", "roblox", "clash",
            "mobile legends"
        ).any { value.contains(it) } -> "الألعاب"

        listOf(
            "camera", "photos", "gallery",
            "snapseed", "lightroom", "picsart",
            "editor", "photo"
        ).any { value.contains(it) } -> "التصوير"

        listOf(
            "office", "word", "excel", "docs",
            "sheets", "drive", "notion",
            "calendar", "notes", "keep"
        ).any { value.contains(it) } -> "الإنتاجية"

        listOf(
            "youtube", "netflix", "spotify",
            "music", "video", "mxplayer",
            "primevideo", "vlc"
        ).any { value.contains(it) } -> "الترفيه"

        else -> "الأدوات"
    }
}

class MainActivity : ComponentActivity() {

    private fun loadApps(): List<LauncherApp> {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        return packageManager
            .queryIntentActivities(intent, 0)
            .map {
                LauncherApp(
                    name = it.loadLabel(packageManager).toString(),
                    packageName = it.activityInfo.packageName,
                    icon = it.loadIcon(packageManager)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy {
                it.name.lowercase(Locale.getDefault())
            }
    }

    private fun launchApp(packageName: String) {
        packageManager
            .getLaunchIntentForPackage(packageName)
            ?.let { startActivity(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val preferences = getSharedPreferences(
            "aura_launcher_settings",
            MODE_PRIVATE
        )

        setContent {
            AuraTheme {
                var apps by remember {
                    mutableStateOf(emptyList<LauncherApp>())
                }

                var favorites by remember {
                    mutableStateOf(
                        preferences
                            .getStringSet("favorites", emptySet())
                            ?.toSet() ?: emptySet()
                    )
                }

                var showDrawer by remember {
                    mutableStateOf(false)
                }

                var search by remember {
                    mutableStateOf("")
                }

                var currentTime by remember {
                    mutableStateOf("")
                }

                var currentDate by remember {
                    mutableStateOf("")
                }

                fun toggleFavorite(packageName: String) {
                    val updated = favorites.toMutableSet()

                    if (packageName in updated) {
                        updated.remove(packageName)
                    } else {
                        updated.add(packageName)
                    }

                    favorites = updated.toSet()

                    preferences.edit()
                        .putStringSet("favorites", updated)
                        .apply()
                }

                LaunchedEffect(Unit) {
                    apps = loadApps()

                    while (true) {
                        val now = Date()

                        currentTime = SimpleDateFormat(
                            "h:mm",
                            Locale.getDefault()
                        ).format(now)

                        currentDate = SimpleDateFormat(
                            "EEEE، d MMMM",
                            Locale("ar")
                        ).format(now)

                        delay(30_000)
                    }
                }

                BackHandler(enabled = showDrawer) {
                    showDrawer = false
                    search = ""
                }

                if (showDrawer) {
                    AppDrawer(
                        apps = apps,
                        search = search,
                        favorites = favorites,
                        onSearchChange = { search = it },
                        onBack = {
                            showDrawer = false
                            search = ""
                        },
                        onLaunch = { launchApp(it) },
                        onToggleFavorite = {
                            toggleFavorite(it)
                        }
                    )
                } else {
                    HomeScreen(
                        apps = apps,
                        favorites = favorites,
                        time = currentTime,
                        date = currentDate,
                        onOpenDrawer = {
                            showDrawer = true
                        },
                        onLaunch = {
                            launchApp(it)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AuraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF625B8E),
            secondary = Color(0xFF77709F),
            background = Color(0xFFF7F4FC),
            surface = Color(0xFFFFFBFF)
        ),
        content = content
    )
}

@Composable
fun HomeScreen(
    apps: List<LauncherApp>,
    favorites: Set<String>,
    time: String,
    date: String,
    onOpenDrawer: () -> Unit,
    onLaunch: (String) -> Unit
) {
    val background = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFE5DFF5),
            Color(0xFFF4F0FA),
            Color(0xFFE8EDF8)
        )
    )

    val favoriteApps = apps.filter {
        it.packageName in favorites
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .padding(horizontal = 22.dp)
            .padding(top = 38.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = time,
            fontSize = 76.sp,
            fontWeight = FontWeight.Light,
            color = Color(0xFF38334D)
        )

        Text(
            text = date,
            fontSize = 17.sp,
            color = Color(0xFF625B76)
        )

        Spacer(modifier = Modifier.height(32.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFEDE8F6)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "الطقس",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "سيتم تفعيل خدمة الطقس لاحقاً",
                        fontSize = 12.sp,
                        color = Color.DarkGray
                    )
                }

                Text("☀️", fontSize = 36.sp)
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "التطبيقات المفضلة",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF38334D)
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (favoriteApps.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDrawer() },
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFEDE8F6)
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    "أضف تطبيقاتك المفضلة بالضغط المطول عليها",
                    modifier = Modifier.padding(16.dp),
                    color = Color(0xFF625B76),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                favoriteApps.take(5).forEach { app ->
                    AppIcon(
                        app = app,
                        isFavorite = true,
                        onClick = { onLaunch(app.packageName) },
                        onLongClick = {}
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenDrawer() },
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFE7E1F1)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(17.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⌕", fontSize = 25.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    "بحث عن التطبيقات",
                    fontSize = 16.sp,
                    color = Color(0xFF625B76)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onOpenDrawer,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF625B8E)
            )
        ) {
            Text("جميع التطبيقات  ▴")
        }
    }
}

@Composable
fun AppDrawer(
    apps: List<LauncherApp>,
    search: String,
    favorites: Set<String>,
    onSearchChange: (String) -> Unit,
    onBack: () -> Unit,
    onLaunch: (String) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    var selectedCategory by remember {
        mutableStateOf("الكل")
    }

    val filteredApps = apps.filter { app ->
        val matchesSearch = app.name.contains(
            search,
            ignoreCase = true
        )

        val matchesCategory = when (selectedCategory) {
            "الكل" -> true
            "المفضلة" -> app.packageName in favorites
            else -> classifyApp(app) == selectedCategory
        }

        matchesSearch && matchesCategory
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F4FC))
            .padding(horizontal = 18.dp)
            .padding(top = 35.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "التطبيقات",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            TextButton(onClick = onBack) {
                Text("الرئيسية")
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("ابحث عن تطبيق...")
            },
            singleLine = true,
            shape = RoundedCornerShape(25.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            appCategories.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = {
                        selectedCategory = category
                    },
                    label = {
                        Text(category)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            "${filteredApps.size} تطبيق",
            color = Color.Gray,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            items(
                items = filteredApps,
                key = { it.packageName }
            ) { app ->
                AppIcon(
                    app = app,
                    isFavorite = app.packageName in favorites,
                    onClick = {
                        onLaunch(app.packageName)
                    },
                    onLongClick = {
                        onToggleFavorite(app.packageName)
                    }
                )
            }
        }
    }
}

@Composable
fun AppIcon(
    app: LauncherApp,
    isFavorite: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            AndroidView(
                factory = { context ->
                    ImageView(context).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setImageDrawable(app.icon)
                    }
                },
                modifier = Modifier.size(48.dp)
            )

            if (isFavorite) {
                Text(
                    "★",
                    modifier = Modifier.align(Alignment.TopEnd),
                    color = Color(0xFFE3A62F),
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = app.name,
            fontSize = 11.sp,
            color = Color(0xFF38334D),
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
