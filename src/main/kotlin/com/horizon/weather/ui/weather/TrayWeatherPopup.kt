package com.horizon.weather.ui.weather

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.horizon.weather.model.TempUnit
import com.horizon.weather.model.WeatherSnapshot
import com.horizon.weather.model.WindUnit
import com.horizon.weather.model.formatTemp
import com.horizon.weather.model.formatWind
import java.util.Locale

@Composable
fun TrayWeatherPopupContent(
    state: WeatherUiState,
    onOpenSettings: () -> Unit,
    onOpenFullApp: () -> Unit,
    onRefresh: () -> Unit,
    onSwipeLocation: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val snapshot = state.snapshot
    val palette = remember(snapshot.condition, snapshot.isDay) {
        snapshot.condition.toPalette(isDay = snapshot.isDay)
    }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = 7 Days, 1 = Details

    // Blend Horizon's dynamic sky palette with deep twilight navy so the popup always looks rich & crisp on desktop
    val topBg = remember(palette) { lerp(Color(0xFF0C1A30), palette.skyTop, 0.34f) }
    val midBg = remember(palette) { lerp(Color(0xFF0A1426), palette.skyMid, 0.24f) }
    val bottomBg = Color(0xFF08101E)
    val accentCyan = Color(0xFF39C4F0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(topBg, midBg, bottomBg)
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.22f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
                // Top Header Bar (Horizon logo + title + Refresh / Open Full App / Pin / Close)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenFullApp)
                            .padding(end = 6.dp, top = 2.dp, bottom = 2.dp),
                    ) {
                        HorizonWeatherLogo(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Horizon Weather",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TrayIconButton(
                            onClick = onRefresh,
                            active = false,
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(
                                    color = accentCyan,
                                    strokeWidth = 1.8.dp,
                                    modifier = Modifier.size(14.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        TrayIconButton(
                            onClick = onOpenFullApp,
                            active = false,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "Open full app",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(15.dp),
                            )
                        }

                        TrayIconButton(
                            onClick = onOpenSettings,
                            active = false,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        TrayIconButton(
                            onClick = onClose,
                            active = false,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 1.dp)
                Spacer(modifier = Modifier.height(10.dp))

                // Location Row (with optional city switcher when 2+ cities are saved)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.savedLocations.size > 1) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { onSwipeLocation(-1) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous city",
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    val fullLocation = buildString {
                        append(snapshot.locationName)
                        if (snapshot.region.isNotBlank()) {
                            append(", ")
                            append(snapshot.region)
                        }
                    }
                    Text(
                        text = fullLocation,
                        color = Color.White.copy(alpha = 0.94f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f, fill = false),
                    )

                    if (state.savedLocations.size > 1) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { onSwipeLocation(1) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next city",
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Hero Temperature + Weather Glyph + Condition Summary
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${snapshot.tempC.formatTemp(state.unit)}${state.unit.symbol}",
                        color = Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp,
                    )
                    Spacer(modifier = Modifier.width(18.dp))
                    WeatherGlyph(
                        condition = snapshot.condition,
                        size = 44.dp,
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = snapshot.condition.label,
                            color = Color.White.copy(alpha = 0.95f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "↑ ${snapshot.highC.formatTemp(state.unit)}° / ↓ ${snapshot.lowC.formatTemp(state.unit)}°  •  Feels ${snapshot.feelsLikeC.formatTemp(state.unit)}°",
                            color = Color.White.copy(alpha = 0.70f),
                            fontSize = 11.sp,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Tab Bar: 7 Days | Details
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("7 Days", "Details").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .clickable { selectedTab = idx }
                                .padding(top = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else Color.White.copy(alpha = 0.62f),
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .background(
                                        if (active) accentCyan else Color.White.copy(alpha = 0.12f)
                                    ),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tab Body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    if (selectedTab == 0) {
                        TraySevenDayStrip(
                            snapshot = snapshot,
                            unit = state.unit,
                        )
                    } else {
                        TrayDetailsGrid(
                            snapshot = snapshot,
                            unit = state.unit,
                            windUnit = state.windUnit,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Open Full Forecast ↗",
                        color = accentCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenFullApp)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                    Text(
                        text = "Data from Open-Meteo",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                    )
                }
            }
    }
}

@Composable
fun TrayContextMenuContent(
    isMainWindowVisible: Boolean,
    onToggleMainWindow: () -> Unit,
    onRefresh: () -> Unit,
    onQuit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E1D36), Color(0xFF091224))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.22f))
            .padding(6.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        TrayContextMenuItem(
            icon = Icons.Rounded.OpenInFull,
            label = if (isMainWindowVisible) "Hide Horizon Weather" else "Open Horizon Weather",
            tint = Color(0xFF7CE8FF),
            onClick = onToggleMainWindow,
        )
        TrayContextMenuItem(
            icon = Icons.Rounded.Refresh,
            label = "Refresh Weather",
            tint = Color.White.copy(alpha = 0.85f),
            onClick = onRefresh,
        )
        HorizontalDivider(
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
        TrayContextMenuItem(
            icon = Icons.Rounded.PowerSettingsNew,
            label = "Quit",
            tint = Color(0xFFFF8A80),
            onClick = onQuit,
        )
    }
}

@Composable
private fun TrayContextMenuItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun TraySevenDayStrip(
    snapshot: WeatherSnapshot,
    unit: TempUnit,
) {
    val days = snapshot.daily.take(7)
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        days.forEachIndexed { idx, day ->
            val shortDay = if (idx == 0) "Today" else day.dayLabel.take(3)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (idx == 0) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.03f)
                    )
                    .padding(vertical = 8.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = shortDay,
                    color = if (idx == 0) Color(0xFF7CE8FF) else Color.White.copy(alpha = 0.82f),
                    fontSize = 11.sp,
                    fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(6.dp))
                WeatherGlyph(
                    condition = day.condition,
                    size = 24.dp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (day.precipChance >= 5) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Umbrella,
                            contentDescription = null,
                            tint = Color(0xFF7CE8FF),
                            modifier = Modifier.size(10.dp),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${day.precipChance}%",
                            color = Color(0xFF9BE7FF),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                } else {
                    Text(
                        text = "·",
                        color = Color.White.copy(alpha = 0.35f),
                        fontSize = 11.sp,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${day.highC.formatTemp(unit)}°",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "${day.lowC.formatTemp(unit)}°",
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@Composable
private fun TrayDetailsGrid(
    snapshot: WeatherSnapshot,
    unit: TempUnit,
    windUnit: WindUnit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TrayDetailTile(
                icon = Icons.Rounded.DeviceThermostat,
                label = "Feels Like",
                value = "${snapshot.feelsLikeC.formatTemp(unit)}${unit.symbol}",
                sub = "Dew point ${snapshot.dewPointC.formatTemp(unit)}°",
                modifier = Modifier.weight(1f),
            )
            TrayDetailTile(
                icon = Icons.Rounded.Air,
                label = "Wind",
                value = "${snapshot.windKmh.formatWind(windUnit)} ${windUnit.speedLabel} ${snapshot.windCompass}",
                sub = "Gusts ${snapshot.windGustsKmh.formatWind(windUnit)} ${windUnit.speedLabel}",
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TrayDetailTile(
                icon = Icons.Rounded.WaterDrop,
                label = "Humidity",
                value = "${snapshot.humidity}%",
                sub = "Clouds ${snapshot.cloudCoverPct}%",
                modifier = Modifier.weight(1f),
            )
            TrayDetailTile(
                icon = Icons.Rounded.Speed,
                label = "Pressure",
                value = "${snapshot.pressureHpa} hPa",
                sub = snapshot.pressureTrend,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TrayDetailTile(
                icon = Icons.Rounded.WbSunny,
                label = "UV & Air",
                value = "UV ${String.format(Locale.US, "%.1f", snapshot.uvIndex)}",
                sub = "AQI ${snapshot.aqiEuropean} • ${snapshot.aqiLabel}",
                modifier = Modifier.weight(1f),
            )
            TrayDetailTile(
                icon = Icons.Rounded.WbTwilight,
                label = "Sun & Moon",
                value = "↑ ${snapshot.sunriseLabel}  ↓ ${snapshot.sunsetLabel}",
                sub = "${snapshot.moonPhaseName} (${snapshot.moonIllumination}%)",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TrayDetailTile(
    icon: ImageVector,
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF7CE8FF),
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.60f),
                fontSize = 10.sp,
                lineHeight = 12.sp,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = Color.White,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = sub,
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 10.sp,
                lineHeight = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrayIconButton(
    onClick: () -> Unit,
    active: Boolean,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (active) Color(0x3339C4F0) else Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
