package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AlcoveThemeTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AlcoveMonogramMark(
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
  darkBadge: Boolean = true,
) {
  val bgColors =
    if (darkBadge) {
      listOf(Color(0xFF1D1F26), Color(0xFF0E1014))
    } else {
      listOf(Color(0xFFFFFFFF), Color(0xFFF0F2F6))
    }
  val strokeColor = if (darkBadge) Color(0xFFF5F5F7) else Color(0xFF1D1D1F)
  val rimColor = if (darkBadge) Color(0xFF56A8FF).copy(alpha = 0.7f) else Color(0xFF0071E3)

  Box(
    modifier =
      modifier
        .size(size)
        .shadow(
          elevation = if (darkBadge) 8.dp else 4.dp,
          shape = RoundedCornerShape(size * 0.28f),
          ambientColor = Color.Black.copy(alpha = 0.2f),
          spotColor = Color.Black.copy(alpha = 0.2f),
        )
        .clip(RoundedCornerShape(size * 0.28f))
        .background(Brush.linearGradient(bgColors))
        .border(
          width = 0.75.dp,
          color = if (darkBadge) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
          shape = RoundedCornerShape(size * 0.28f),
        ),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize(0.6f)) {
      val w = this.size.width
      val h = this.size.height
      val sw = w * 0.11f

      // Subtle architectural arch (alcove)
      val archPath = Path().apply {
        moveTo(w * 0.12f, h * 0.88f)
        lineTo(w * 0.12f, h * 0.48f)
        cubicTo(
          w * 0.12f, h * 0.06f,
          w * 0.88f, h * 0.06f,
          w * 0.88f, h * 0.48f,
        )
        lineTo(w * 0.88f, h * 0.88f)
        close()
      }
      drawPath(
        path = archPath,
        color = strokeColor,
        style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
      )

      // Envelope inside alcove
      val envLeft = w * 0.28f
      val envTop = h * 0.46f
      val envW = w * 0.44f
      val envH = h * 0.30f
      drawRoundRect(
        color = strokeColor,
        topLeft = Offset(envLeft, envTop),
        size = Size(envW, envH),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
      )
      val flap = Path().apply {
        moveTo(envLeft + w * 0.04f, envTop + h * 0.04f)
        lineTo(w * 0.50f, envTop + envH * 0.56f)
        lineTo(envLeft + envW - w * 0.04f, envTop + h * 0.04f)
      }
      drawPath(
        path = flap,
        color = if (darkBadge) Color(0xFF14171D) else Color.White,
        style = Stroke(width = sw * 0.65f, cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
      drawCircle(
        color = rimColor,
        radius = sw * 0.42f,
        center = Offset(w * 0.5f, h * 0.22f),
      )
    }
  }
}

@Composable
fun AvatarCircle(
  name: String,
  colorIndex: Int,
  modifier: Modifier = Modifier,
  size: Dp = 42.dp,
) {
  val palette = AlcoveThemeTokens.colors.avatarPalette
  val bgColor = palette[kotlin.math.abs(colorIndex) % palette.size]
  val initials =
    name.trim()
      .split(Regex("\\s+"))
      .filter { it.isNotEmpty() }
      .take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }
      .ifEmpty { "A" }

  Box(
    modifier = modifier.size(size).clip(CircleShape).background(bgColor),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = initials,
      style =
        MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.SemiBold,
          fontSize = (size.value * 0.36f).sp,
          letterSpacing = 0.2.sp,
        ),
      color = Color.White,
      maxLines = 1,
    )
  }
}

@Composable
fun AlcoveSegmentedControl(
  options: List<String>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
  testTagPrefix: String = "segment",
) {
  val containerColor = MaterialTheme.colorScheme.surfaceVariant
  val thumbColor = MaterialTheme.colorScheme.surface
  val shape = RoundedCornerShape(14.dp)

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxWidth()
        .height(48.dp)
        .clip(shape)
        .background(containerColor)
        .padding(4.dp),
  ) {
    val segmentWidth = maxWidth / options.size.coerceAtLeast(1)
    val indicatorOffset by animateDpAsState(
      targetValue = segmentWidth * selectedIndex,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
      label = "segment_indicator",
    )

    Box(
      modifier =
        Modifier
          .offset(x = indicatorOffset)
          .width(segmentWidth)
          .fillMaxHeight()
          .shadow(elevation = 2.dp, shape = RoundedCornerShape(10.dp), ambientColor = Color.Black.copy(alpha = 0.08f))
          .clip(RoundedCornerShape(10.dp))
          .background(thumbColor),
    )

    Row(modifier = Modifier.fillMaxSize()) {
      options.forEachIndexed { index, label ->
        val selected = index == selectedIndex
        val textColor by animateColorAsState(
          targetValue =
            if (selected) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
          label = "segment_text",
        )
        Box(
          modifier =
            Modifier
              .weight(1f)
              .fillMaxHeight()
              .clip(RoundedCornerShape(10.dp))
              .clickable(role = Role.Tab) { onSelect(index) }
              .testTag("${testTagPrefix}_$index"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = label,
            style =
              MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
              ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun SearchPill(
  query: String,
  onQueryChange: (String) -> Unit,
  onClear: () -> Unit,
  modifier: Modifier = Modifier,
  placeholder: String = "Search mail",
) {
  Surface(
    modifier = modifier.fillMaxWidth().height(48.dp),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(start = 14.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.Search,
        contentDescription = stringResource(R.string.cd_search),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
        if (query.isEmpty()) {
          Text(
            text = placeholder,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        BasicTextField(
          value = query,
          onValueChange = onQueryChange,
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = {}),
          modifier = Modifier.fillMaxWidth().testTag("search_input"),
        )
      }
      if (query.isNotEmpty()) {
        IconButton(onClick = onClear, modifier = Modifier.testTag("clear_search_button")) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_clear_search),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
fun StatusPill(
  text: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(50))
        .background(containerColor)
        .padding(horizontal = 10.dp, vertical = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = contentColor,
      maxLines = 1,
    )
  }
}

@Composable
fun GroupedCard(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 0.dp,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      content()
    }
  }
}

@Composable
fun InlineBanner(
  message: String,
  isError: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = AlcoveThemeTokens.colors
  val bg =
    if (isError) colors.destructive.copy(alpha = if (colors.isDark) 0.18f else 0.10f)
    else colors.success.copy(alpha = if (colors.isDark) 0.18f else 0.10f)
  val fg = if (isError) colors.destructive else colors.success

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(bg)
        .padding(horizontal = 14.dp, vertical = 11.dp),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
      color = fg,
    )
  }
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(0.75.dp)
        .background(AlcoveThemeTokens.colors.hairline),
  )
}

@Composable
fun CompactFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeCount: Int = 0,
) {
  val bg by animateColorAsState(
    targetValue =
      if (selected) MaterialTheme.colorScheme.onBackground
      else MaterialTheme.colorScheme.surface,
    label = "chip_bg",
  )
  val fg by animateColorAsState(
    targetValue =
      if (selected) MaterialTheme.colorScheme.background
      else MaterialTheme.colorScheme.onSurfaceVariant,
    label = "chip_fg",
  )
  val borderColor =
    if (selected) Color.Transparent else AlcoveThemeTokens.colors.hairline

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .height(36.dp)
        .clip(RoundedCornerShape(50))
        .background(bg)
        .border(0.75.dp, borderColor, RoundedCornerShape(50))
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
        color = fg,
        maxLines = 1,
      )
      if (badgeCount > 0) {
        Text(
          text = badgeCount.toString(),
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = if (selected) fg.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

object AlcoveDateFormat {
  private val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
  private val dayFmt = SimpleDateFormat("MMM d", Locale.getDefault())
  private val fullFmt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
  private val shortDateFmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

  fun formatRelative(timestamp: Long): String {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestamp }
    return when {
      now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> {
        timeFmt.format(Date(timestamp))
      }
      now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1 -> {
        "Yesterday"
      }
      else -> dayFmt.format(Date(timestamp))
    }
  }

  fun formatFull(timestamp: Long): String = fullFmt.format(Date(timestamp))

  fun formatDateOnly(timestamp: Long): String = shortDateFmt.format(Date(timestamp))
}
