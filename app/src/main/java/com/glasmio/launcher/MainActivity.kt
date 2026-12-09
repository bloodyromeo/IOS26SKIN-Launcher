package com.glasmio.launcher

import android.Manifest
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.InteractiveHighlight
import io.github.neoruaa.glasmio.glass.pressHighlightSpring
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class AppItem(
    val label: String,
    val packageName: String,
    val icon: ImageBitmap,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        enableEdgeToEdge()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {}
        })

        setContent {
            LauncherHomeScreen()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherHomeScreen() {
    val context = LocalContext.current
    var allApps by remember { mutableStateOf<List<AppItem>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var wallpaperBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            wallpaperBitmap = loadSystemOrCachedWallpaper(context)
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            saveCustomWallpaper(context, uri)?.let { wallpaperBitmap = it }
        }
    }

    LaunchedEffect(Unit) {
        allApps = withContext(Dispatchers.IO) {
            loadInstalledApps(context.packageManager, context.packageName)
        }
        wallpaperBitmap = withContext(Dispatchers.IO) {
            loadSystemOrCachedWallpaper(context)
        }
        if (wallpaperBitmap == null &&
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(permission)
        }
    }

    val filteredApps = remember(allApps, searchQuery) {
        if (searchQuery.isBlank()) allApps
        else allApps.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
    }

    val dockApps = remember(allApps) { allApps.take(4) }
    val gridApps = remember(filteredApps, searchQuery) {
        if (searchQuery.isBlank()) filteredApps.drop(4) else filteredApps
    }
    val pages = remember(gridApps) { gridApps.chunked(20).ifEmpty { listOf(emptyList()) } }
    val pagerState = rememberPagerState(pageCount = { pages.size })

    GlasmioBackdropHost(
        modifier = Modifier.fillMaxSize(),
        sampledContent = {
            // Feeding real wallpaper pixels here enables Glasmio's AGSL optical refraction
            val wp = wallpaperBitmap
            if (wp != null) {
                Image(
                    bitmap = wp,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(modifier = Modifier.fillMaxSize())
            }
        },
        overlayContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Swipeable iOS App Grid (4 columns x 5 rows)
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { pageIndex ->
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 14.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(pages[pageIndex], key = { it.packageName }) { app ->
                            LiquidGlassAppIcon(
                                app = app,
                                showLabel = true,
                                onClick = { launchApp(context, app.packageName) },
                            )
                        }
                    }
                }

                // Floating iOS 26 Liquid Glass Search Pill + Wallpaper Glass Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassSurface(
                        modifier = Modifier
                            .height(38.dp)
                            .widthIn(min = 120.dp, max = 260.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { isSearching = !isSearching },
                        shape = CircleShape,
                        emphasis = GlassEmphasis.Clear,
                        refractionHeight = 12.dp,
                        refractionAmount = 22.dp,
                        opticalHighlightBoost = 0.75f,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSearching) {
                                TextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    placeholder = {
                                        Text("Search apps...", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                                    },
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                    ),
                                )
                            } else {
                                Text(
                                    text = if (pages.size > 1) "Search  •  ${pagerState.currentPage + 1}/${pages.size}" else "Search",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Tap to pick any wallpaper directly into the Liquid Glass shader
                    GlassSurface(
                        modifier = Modifier
                            .size(38.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { imagePickerLauncher.launch("image/*") },
                        shape = CircleShape,
                        emphasis = GlassEmphasis.Clear,
                        refractionHeight = 12.dp,
                        refractionAmount = 22.dp,
                        opticalHighlightBoost = 0.75f,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("✦", color = Color.White, fontSize = 15.sp)
                        }
                    }
                }

                // Clear Refractive iOS 26 Liquid Glass Dock
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(94.dp),
                    shape = RoundedCornerShape(36.dp),
                    emphasis = GlassEmphasis.Clear,
                    refractionHeight = 16.dp,
                    refractionAmount = 28.dp,
                    opticalHighlightBoost = 0.85f,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        dockApps.forEach { app ->
                            LiquidGlassAppIcon(
                                app = app,
                                showLabel = false,
                                onClick = { launchApp(context, app.packageName) },
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun LiquidGlassAppIcon(
    app: AppItem,
    showLabel: Boolean,
    onClick: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(animationScope = scope) }
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1f,
        animationSpec = pressHighlightSpring(),
        label = "iconSpringScale",
    )

    Column(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(app.packageName) {
                detectTapGestures(
                    onPress = { offset: Offset ->
                        isPressed = true
                        highlight.startPress(offset)
                        val released = tryAwaitRelease()
                        isPressed = false
                        if (released) {
                            highlight.endPress()
                            onClick()
                        } else {
                            highlight.cancelPress()
                        }
                    }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .shadow(8.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .then(highlight.highlightModifier())
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.65f),
                            Color.White.copy(alpha = 0.12f),
                            Color.White.copy(alpha = 0.35f),
                        )
                    ),
                    shape = RoundedCornerShape(18.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun loadSystemOrCachedWallpaper(context: Context): ImageBitmap? {
    val cached = File(context.filesDir, "glass_wallpaper.jpg")
    if (cached.exists()) {
        BitmapFactory.decodeFile(cached.absolutePath)?.let { return it.asImageBitmap() }
    }
    return runCatching {
        WallpaperManager.getInstance(context).drawable?.toBitmap()?.asImageBitmap()
    }.getOrNull()
}

private fun saveCustomWallpaper(context: Context, uri: Uri): ImageBitmap? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val bitmap = BitmapFactory.decodeStream(input) ?: return null
            val outFile = File(context.filesDir, "glass_wallpaper.jpg")
            outFile.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            bitmap.asImageBitmap()
        }
    }.getOrNull()
}

private fun launchApp(context: Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName)
    if (intent != null) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

private fun loadInstalledApps(pm: PackageManager, selfPackage: String): List<AppItem> {
    val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    return pm.queryIntentActivities(mainIntent, 0)
        .asSequence()
        .filter { it.activityInfo.packageName != selfPackage }
        .distinctBy { it.activityInfo.packageName }
        .map { resolveInfo ->
            AppItem(
                label = resolveInfo.loadLabel(pm).toString(),
                packageName = resolveInfo.activityInfo.packageName,
                icon = drawableToBitmap(resolveInfo.loadIcon(pm)).asImageBitmap(),
            )
        }
        .sortedBy { it.label.lowercase() }
        .toList()
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return Bitmap.createScaledBitmap(drawable.bitmap, 160, 160, true)
    }
    val bitmap = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}
