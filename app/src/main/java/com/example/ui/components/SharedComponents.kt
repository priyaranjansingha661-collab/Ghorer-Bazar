package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.LocalAtm
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDangerText
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoText
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessText
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningText
import java.io.File

@Composable
fun BrandHeaderTitle(subtitle: String? = null) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer,
      modifier = Modifier.size(36.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Rounded.Storefront,
          contentDescription = "ঘরের বাজার লোগো",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
    Column {
      Text(
        text = "ঘরের বাজার | Ghorer Bazar",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun ProductThumbnail(
  imagePath: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  size: Dp? = null,
  cornerRadius: Dp = 14.dp,
  contentScale: ContentScale = ContentScale.Crop,
) {
  val sizedModifier = if (size != null) modifier.size(size) else modifier
  val decodedBitmap: ImageBitmap? =
    remember(imagePath) {
      if (imagePath.startsWith("data:image/")) {
        runCatching {
          val base64Part = imagePath.substringAfter("base64,", "")
          if (base64Part.isBlank()) null
          else {
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
          }
        }.getOrNull()
      } else {
        null
      }
    }

  Surface(
    modifier = sizedModifier.clip(RoundedCornerShape(cornerRadius)),
    shape = RoundedCornerShape(cornerRadius),
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
  ) {
    when {
      decodedBitmap != null -> {
        Image(
          bitmap = decodedBitmap,
          contentDescription = contentDescription,
          contentScale = contentScale,
          modifier = Modifier.fillMaxSize(),
        )
      }
      imagePath.isNotBlank() && !imagePath.startsWith("data:image/") -> {
        val modelData: Any =
          if (
            imagePath.startsWith("http://") ||
              imagePath.startsWith("https://") ||
              imagePath.startsWith("content://")
          ) {
            imagePath
          } else {
            File(imagePath)
          }
        AsyncImage(
          model =
            ImageRequest.Builder(LocalContext.current)
              .data(modelData)
              .crossfade(true)
              .build(),
          contentDescription = contentDescription,
          contentScale = contentScale,
          modifier = Modifier.fillMaxSize(),
        )
      }
      else -> {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          Icon(
            imageVector = Icons.Rounded.ShoppingBasket,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier.size(32.dp),
          )
        }
      }
    }
  }
}

@Composable
fun OrderStatusPill(status: OrderStatus, modifier: Modifier = Modifier) {
  val (bg, fg) =
    when (status) {
      OrderStatus.PENDING -> StatusWarningBg to StatusWarningText
      OrderStatus.ACCEPTED -> StatusInfoBg to StatusInfoText
      OrderStatus.PROCESSING -> StatusInfoBg to StatusInfoText
      OrderStatus.SHIPPED ->
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
      OrderStatus.DELIVERED -> StatusSuccessBg to StatusSuccessText
      OrderStatus.CANCELLED -> StatusDangerBg to StatusDangerText
    }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = bg,
  ) {
    Text(
      text = status.labelBn,
      color = fg,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun PaymentStatusPill(status: PaymentStatus, modifier: Modifier = Modifier) {
  val (bg, fg) =
    when (status) {
      PaymentStatus.PENDING -> StatusWarningBg to StatusWarningText
      PaymentStatus.PENDING_VERIFICATION -> StatusInfoBg to StatusInfoText
      PaymentStatus.PAID -> StatusSuccessBg to StatusSuccessText
      PaymentStatus.FAILED -> StatusDangerBg to StatusDangerText
      PaymentStatus.REFUNDED ->
        MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = bg,
  ) {
    Text(
      text = status.labelBn,
      color = fg,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
    )
  }
}

@Composable
fun PaymentMethodBadge(method: PaymentMethod, modifier: Modifier = Modifier) {
  val icon =
    when (method) {
      PaymentMethod.COD -> Icons.Rounded.LocalAtm
      PaymentMethod.UPI -> Icons.Rounded.AccountBalanceWallet
      PaymentMethod.QR_CODE -> Icons.Rounded.QrCode2
    }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = method.labelBn,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(14.dp),
      )
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = method.labelBn,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}

@Composable
fun EmptyStateCard(
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_empty_store),
        contentDescription = title,
        contentScale = ContentScale.Fit,
        modifier = Modifier.height(140.dp).clip(RoundedCornerShape(16.dp)),
      )
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (!actionLabel.isNullOrBlank() && onAction != null) {
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onAction, shape = RoundedCornerShape(12.dp)) {
          Text(text = actionLabel)
        }
      }
    }
  }
}

@Composable
fun StatMetricCard(
  title: String,
  value: String,
  icon: ImageVector,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  accentBg: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
    onClick = onClick ?: {},
    enabled = onClick != null,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(accentBg),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
