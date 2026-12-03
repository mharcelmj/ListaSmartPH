package ph.listasmart.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import ph.listasmart.app.data.model.AdvisorSourceMode
import ph.listasmart.app.ui.theme.AlertCrimson
import ph.listasmart.app.ui.theme.AlertCrimsonContainer
import ph.listasmart.app.ui.theme.AlertCrimsonOnContainer
import ph.listasmart.app.ui.theme.PaidEmerald
import ph.listasmart.app.ui.theme.PaidEmeraldContainer
import ph.listasmart.app.ui.theme.PaidEmeraldOnContainer
import ph.listasmart.app.ui.theme.UtangAmber
import ph.listasmart.app.ui.theme.UtangAmberContainer
import ph.listasmart.app.ui.theme.UtangAmberOnContainer

fun formatPhp(amount: Double): String {
  val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
    minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
    maximumFractionDigits = 2
  }
  return "₱${formatter.format(amount)}"
}

fun formatPhpExact(amount: Double): String {
  val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
  }
  return "₱${formatter.format(amount)}"
}

fun formatDateTime(millis: Long): String {
  val sdf = SimpleDateFormat("MMM d • h:mm a", Locale.US)
  return sdf.format(Date(millis))
}

@Composable
fun ModeStatusBadge(
  mode: AdvisorSourceMode,
  modifier: Modifier = Modifier
) {
  val isLive = mode == AdvisorSourceMode.LIVE_GEMINI
  val bg = if (isLive) PaidEmeraldContainer else UtangAmberContainer
  val fg = if (isLive) PaidEmeraldOnContainer else UtangAmberOnContainer
  val dot = if (isLive) PaidEmerald else UtangAmber

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = bg
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(dot)
      )
      Text(
        text = mode.badgeLabel,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = fg
      )
    }
  }
}

@Composable
fun StatusPill(
  text: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = containerColor
  ) {
    Text(
      text = text,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = contentColor
    )
  }
}

@Composable
fun LedgerStatusBadge(
  isSettled: Boolean,
  isOverLimit: Boolean,
  modifier: Modifier = Modifier
) {
  when {
    isSettled -> StatusPill("PAID", PaidEmeraldContainer, PaidEmeraldOnContainer, modifier)
    isOverLimit -> StatusPill("OVER LIMIT", AlertCrimsonContainer, AlertCrimson, modifier)
    else -> StatusPill("UNPAID", UtangAmberContainer, UtangAmberOnContainer, modifier)
  }
}
