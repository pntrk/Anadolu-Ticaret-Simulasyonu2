package com.example.map

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Major Turkish cities whose names are rendered at minimal 1x zoom level (active industrial hubs).
 */
val MAJOR_PROVINCE_PLATES = ActiveCityRegistry.ACTIVE_PLATES

/**
 * High-performance, 60fps Vector Turkey Map Composable.
 *
 * Each province's exact geographic border acts as its tactile hit target (button).
 *
 * Features:
 * - 60 FPS Canvas rendering using [drawWithCache] without allocations in draw loop.
 * - Exact polygon hit-testing with [android.graphics.Region] and bounding-box pre-filtering.
 * - 12dp fallback tolerance for small provinces (Yalova, Kilis, etc.) that shrinks proportionally with zoom.
 * - Pinch-to-zoom (1x..8x), pan with edge boundaries, and double-tap zoom.
 * - Smooth auto-centering on selected province, reserving space for bottom sheet.
 * - Visual feedback on pressed state (brief brightening) and glowing gold border on selected province.
 * - Zoom-adaptive province name labels.
 * - Accessibility semantics and search bar for quick lookup.
 */
@Composable
fun TurkeyMap(
    state: TurkeyMapState,
    provinceFill: (plate: Int) -> Color,
    onProvinceClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    provinces: List<ProvinceGeometry> = emptyList(),
    selectedStrokeColor: Color = Color(0xFFFFD700), // Vibrant Gold
    defaultStrokeColor: Color = Color(0xFF475569),   // Neutral Slate
    showLabels: Boolean = true,
    showSearchBar: Boolean = true,
    bottomPanelHeightPx: Float = 220f,
    urgentTenderPlates: Set<Int> = emptySet()
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current

    // Load provinces and master turkey.svg borders asynchronously if not provided externally
    var loadedProvinces by remember { mutableStateOf(provinces) }
    var masterBorders by remember { mutableStateOf<MasterBorderGeometry?>(null) }
    LaunchedEffect(provinces) {
        if (provinces.isNotEmpty()) {
            loadedProvinces = provinces
        } else {
            loadedProvinces = ProvinceRepository.getProvinces(context)
        }
    }
    LaunchedEffect(Unit) {
        masterBorders = ProvinceRepository.getMasterBorders(context)
    }

    // 12dp tolerance in pixels for small provinces fallback
    val tolerance12dpPx = with(density) { 12.dp.toPx() }

    // Search state
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }

    val filteredSuggestions = remember(searchQuery, loadedProvinces) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            val q = searchQuery.trim().lowercase()
            loadedProvinces.filter { prov ->
                prov.name.lowercase().contains(q) ||
                prov.plate.toString() == q ||
                prov.id.lowercase().contains(q)
            }.take(6)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                contentDescription = "Türkiye İnteraktif İl Haritası"
                state.selectedPlate?.let { sel ->
                    loadedProvinces.find { it.plate == sel }?.let { p ->
                        stateDescription = "${p.name} seçili"
                    }
                }
            }
    ) {
        // Main Map Canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val canvasW = size.width
                    val canvasH = size.height
                    state.updateContainerSize(IntSize(canvasW.toInt(), canvasH.toInt()))

                    val baseScale = state.baseScale
                    val baseOffset = state.baseOffset
                    val scale = state.scale
                    val offset = state.offset
                    val selectedPlate = state.selectedPlate
                    val pressedPlate = state.pressedPlate

                    // Scale factors for strokes so line widths remain crisp regardless of zoom
                    val strokeMultiplier = 1f / (baseScale * scale)
                    val defaultStrokeWidth = (0.75f * strokeMultiplier).coerceIn(0.5f, 2.5f)
                    val selectedGlowWidth = (7.0f * strokeMultiplier).coerceIn(4f, 16f)
                    val selectedStrokeWidth = (2.6f * strokeMultiplier).coerceIn(1.8f, 7f)

                    // Text paint for province labels
                    val labelTextSize = (11.5f / (baseScale * scale)).coerceIn(8f, 22f)
                    val labelPaint = Paint().apply {
                        isAntiAlias = true
                        textSize = labelTextSize
                        color = android.graphics.Color.WHITE
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        setShadowLayer(
                            (3f / (baseScale * scale)).coerceAtLeast(1f),
                            0f,
                            (1f / (baseScale * scale)).coerceAtLeast(0.5f),
                            android.graphics.Color.BLACK
                        )
                    }

                    onDrawBehind {
                        // Apply full viewport transformation matrix: pan -> zoom -> base centering & scale
                        drawContext.canvas.save()
                        drawContext.canvas.translate(offset.x, offset.y)
                        drawContext.canvas.scale(scale, scale)
                        drawContext.canvas.translate(baseOffset.x, baseOffset.y)
                        drawContext.canvas.scale(baseScale, baseScale)

                        var selectedProvince: ProvinceGeometry? = null

                        // 1. Draw unselected province fills
                        for (province in loadedProvinces) {
                            if (province.plate == selectedPlate) {
                                selectedProvince = province
                                continue
                            }

                            val isPressed = (province.plate == pressedPlate)
                            val baseColor = provinceFill(province.plate)

                            val fillColor = if (isPressed) {
                                baseColor.copy(
                                    red = (baseColor.red * 1.35f + 0.1f).coerceAtMost(1f),
                                    green = (baseColor.green * 1.35f + 0.1f).coerceAtMost(1f),
                                    blue = (baseColor.blue * 1.35f + 0.1f).coerceAtMost(1f),
                                    alpha = 1f
                                )
                            } else {
                                baseColor
                            }

                            // Fill province area
                            drawPath(
                                path = province.composePath,
                                color = fillColor,
                                style = Fill
                            )
                        }

                        // 2. Draw 100% complete master vector borders from turkey.svg (No gaps, no half-cut lines!)
                        masterBorders?.let { mb ->
                            // Internal provincial borders
                            drawPath(
                                path = mb.internalBorderCombinedPath,
                                color = Color(0xFF334155),
                                style = Stroke(width = defaultStrokeWidth)
                            )

                            // Outer national boundaries and coastlines
                            drawPath(
                                path = mb.coastlineCombinedPath,
                                color = Color(0xFF64748B),
                                style = Stroke(width = defaultStrokeWidth * 1.6f)
                            )
                        }

                        // 3. Highlight the 17 active strategic industrial hubs with luminous neon borders
                        for (province in loadedProvinces) {
                            if (province.plate != selectedPlate && ActiveCityRegistry.isCityActive(province.plate)) {
                                val hasTender = urgentTenderPlates.contains(province.plate)
                                drawPath(
                                    path = province.composePath,
                                    color = if (hasTender) Color(0xFFFBBF24) else Color(0xFF38BDF8),
                                    style = Stroke(width = if (hasTender) defaultStrokeWidth * 2.1f else defaultStrokeWidth * 1.4f)
                                )
                            }
                        }

                        // 4. Draw selected province on top with glow aura and bold golden border
                        selectedProvince?.let { province ->
                            val isPressed = (province.plate == pressedPlate)
                            val baseColor = provinceFill(province.plate)

                            val fillColor = if (isPressed) {
                                baseColor.copy(
                                    red = (baseColor.red * 1.4f + 0.15f).coerceAtMost(1f),
                                    green = (baseColor.green * 1.4f + 0.15f).coerceAtMost(1f),
                                    blue = (baseColor.blue * 1.4f + 0.15f).coerceAtMost(1f)
                                )
                            } else {
                                baseColor.copy(
                                    red = (baseColor.red * 1.15f + 0.05f).coerceAtMost(1f),
                                    green = (baseColor.green * 1.15f + 0.05f).coerceAtMost(1f),
                                    blue = (baseColor.blue * 1.15f + 0.05f).coerceAtMost(1f)
                                )
                            }

                            // Outer glow aura
                            drawPath(
                                path = province.composePath,
                                color = selectedStrokeColor.copy(alpha = 0.35f),
                                style = Stroke(width = selectedGlowWidth)
                            )

                            // Solid fill
                            drawPath(
                                path = province.composePath,
                                color = fillColor,
                                style = Fill
                            )

                            // Sharp bright golden border
                            drawPath(
                                path = province.composePath,
                                color = selectedStrokeColor,
                                style = Stroke(width = selectedStrokeWidth)
                            )
                        }

                        // 3. Draw province labels
                        if (showLabels) {
                            val drawAll = scale >= 2.5f
                            val nativeCanvas = drawContext.canvas.nativeCanvas

                            for (province in loadedProvinces) {
                                val isActive = ActiveCityRegistry.isCityActive(province.plate)
                                val isSelected = province.plate == selectedPlate

                                if (drawAll || isActive || isSelected) {
                                    val hasTender = urgentTenderPlates.contains(province.plate)
                                    labelPaint.color = when {
                                        hasTender -> android.graphics.Color.rgb(253, 224, 71)
                                        isActive || isSelected -> android.graphics.Color.WHITE
                                        else -> android.graphics.Color.argb(120, 148, 163, 184)
                                    }
                                    val displayLabel = if (hasTender) "⚡${province.name}" else province.name
                                    nativeCanvas.drawText(
                                        displayLabel,
                                        province.centroid.x,
                                        province.centroid.y + (labelTextSize / 3f),
                                        labelPaint
                                    )
                                }
                            }
                        }

                        drawContext.canvas.restore()
                    }
                }
                // Gesture 1: Tap & Long Press with exact Region hit-testing and button feedback
                .pointerInput(loadedProvinces) {
                    detectTapGestures(
                        onPress = { screenTap ->
                            val mapPoint = state.screenToMap(screenTap)
                            val toleranceMap = state.screenDistanceToMap(tolerance12dpPx)
                            val hit = ProvinceRepository.findHitProvince(
                                mapX = mapPoint.x,
                                mapY = mapPoint.y,
                                provinces = loadedProvinces,
                                tolerance = toleranceMap
                            )
                            if (hit != null) {
                                state.pressedPlate = hit.plate
                                val released = tryAwaitRelease()
                                state.pressedPlate = null
                            }
                        },
                        onTap = { screenTap ->
                            val mapPoint = state.screenToMap(screenTap)
                            val toleranceMap = state.screenDistanceToMap(tolerance12dpPx)
                            val hit = ProvinceRepository.findHitProvince(
                                mapX = mapPoint.x,
                                mapY = mapPoint.y,
                                provinces = loadedProvinces,
                                tolerance = toleranceMap
                            )
                            if (hit != null) {
                                onProvinceClick(hit.plate)
                                if (ActiveCityRegistry.isCityActive(hit.plate)) {
                                    state.selectedPlate = hit.plate
                                    state.centerOnProvince(hit, bottomPanelHeightPx = bottomPanelHeightPx)
                                }
                            }
                        },
                        onDoubleTap = { screenTap ->
                            state.onDoubleTap(screenTap)
                        }
                    )
                }
                // Gesture 2: Pinch to zoom and pan drag
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        if (zoom != 1f) {
                            state.onZoom(zoom, centroid)
                        }
                        if (pan != Offset.Zero) {
                            state.onPan(pan)
                        }
                    }
                }
        )

        // Floating Search Bar & Accessible Province Search
        if (showSearchBar) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xDD1E293B),
                    shadowElevation = 8.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x4064748B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.map_search_hint),
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                isSearchActive = it.isNotBlank()
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.map_search_hint),
                                    color = Color(0xFF64748B),
                                    fontSize = 13.sp
                                )
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = selectedStrokeColor
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    val firstMatch = filteredSuggestions.firstOrNull()
                                    if (firstMatch != null) {
                                        onProvinceClick(firstMatch.plate)
                                        if (ActiveCityRegistry.isCityActive(firstMatch.plate)) {
                                            state.selectedPlate = firstMatch.plate
                                            state.centerOnProvince(firstMatch, bottomPanelHeightPx = bottomPanelHeightPx)
                                        }
                                        searchQuery = ""
                                        isSearchActive = false
                                        focusManager.clearFocus()
                                    }
                                }
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    isSearchActive = false
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Temizle",
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Autocomplete suggestion dropdown
                AnimatedVisibility(
                    visible = isSearchActive && filteredSuggestions.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xF00F172A),
                        shadowElevation = 10.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x33475569)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 240.dp)
                        ) {
                            items(filteredSuggestions) { suggestion ->
                                val isSuggestionActive = ActiveCityRegistry.isCityActive(suggestion.plate)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onProvinceClick(suggestion.plate)
                                            if (isSuggestionActive) {
                                                state.selectedPlate = suggestion.plate
                                                state.centerOnProvince(suggestion, bottomPanelHeightPx = bottomPanelHeightPx)
                                            }
                                            searchQuery = ""
                                            isSearchActive = false
                                            focusManager.clearFocus()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isSuggestionActive) Color(0xFF1E3A8A) else Color(0xFF334155))
                                    ) {
                                        Text(
                                            text = "%02d".format(suggestion.plate),
                                            color = if (isSuggestionActive) Color(0xFF38BDF8) else Color(0xFF94A3B8),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = suggestion.name,
                                        color = if (isSuggestionActive) Color.White else Color(0xFF94A3B8),
                                        fontSize = 14.sp,
                                        fontWeight = if (isSuggestionActive) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSuggestionActive) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0x3310B981)
                                        ) {
                                            Text(
                                                text = "AKTİF SANAYİ",
                                                color = Color(0xFF34D399),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "🔒 Kilitli",
                                            color = Color(0xFF64748B),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
