package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ImageUtils
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductStatus
import com.example.data.formatFcfa

fun categoryIcon(category: ProductCategory): ImageVector =
  when (category) {
    ProductCategory.MODE -> Icons.Filled.Checkroom
    ProductCategory.ELECTRONIQUE -> Icons.Filled.Devices
    ProductCategory.MAISON -> Icons.Filled.Chair
    ProductCategory.BEAUTE -> Icons.Filled.Spa
    ProductCategory.ARTISANAT -> Icons.Filled.Palette
    ProductCategory.ALIMENTATION -> Icons.Filled.Restaurant
    ProductCategory.AUTRES -> Icons.Filled.Category
  }

@Composable
fun ProductVisual(
  imageBase64: String?,
  category: ProductCategory,
  title: String,
  modifier: Modifier = Modifier,
) {
  val decoded = remember(imageBase64) { ImageUtils.decodeBase64ToImageBitmap(imageBase64) }
  if (decoded != null) {
    Image(
      bitmap = decoded,
      contentDescription = title,
      contentScale = ContentScale.Crop,
      modifier = modifier,
    )
  } else {
    val (bgStart, bgEnd, accent) =
      when (category) {
        ProductCategory.MODE ->
          Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.primary,
          )
        ProductCategory.ELECTRONIQUE ->
          Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.secondary,
          )
        ProductCategory.MAISON ->
          Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.tertiary,
          )
        ProductCategory.ARTISANAT ->
          Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.primary,
          )
        else ->
          Triple(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.secondary,
          )
      }
    Box(
      modifier =
        modifier.background(
          Brush.linearGradient(colors = listOf(bgStart, bgEnd))
        ),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.14f),
        modifier = Modifier.size(64.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = categoryIcon(category),
            contentDescription = category.labelFr,
            tint = accent,
            modifier = Modifier.size(32.dp),
          )
        }
      }
    }
  }
}

@Composable
fun ProductCard(
  product: Product,
  isFavorite: Boolean,
  isOwnProduct: Boolean,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onClick)
        .testTag("product_card_${product.id}"),
    shape = MaterialTheme.shapes.large,
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .aspectRatio(1.1f)
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
      ) {
        ProductVisual(
          imageBase64 = product.imageBase64,
          category = product.categoryEnum,
          title = product.title,
          modifier = Modifier.fillMaxSize(),
        )

        Surface(
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
          shape = RoundedCornerShape(50),
          modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
        ) {
          Text(
            text = product.conditionEnum.labelFr,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }

        if (!isOwnProduct) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
          ) {
            IconButton(
              onClick = onToggleFavorite,
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .size(40.dp)
                  .testTag("favorite_button_${product.id}"),
            ) {
              Icon(
                imageVector =
                  if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(R.string.cd_favorite),
                tint =
                  if (isFavorite) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }

        if (product.statusEnum == ProductStatus.SOLD) {
          Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = "VENDU",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
              )
            }
          }
        }
      }

      Column(modifier = Modifier.padding(12.dp)) {
        Text(
          text = product.title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = formatFcfa(product.price),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(13.dp),
          )
          Text(
            text = product.location?.takeIf { it.isNotBlank() } ?: product.sellerName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  @DrawableRes illustrationRes: Int,
  contentDescription: String,
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth().padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Image(
      painter = painterResource(id = illustrationRes),
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier =
        Modifier
          .fillMaxWidth()
          .height(180.dp)
          .clip(MaterialTheme.shapes.large),
    )
    Spacer(modifier = Modifier.height(18.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    if (actionLabel != null && onAction != null) {
      Spacer(modifier = Modifier.height(18.dp))
      Button(
        onClick = onAction,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("empty_state_action"),
      ) {
        Text(text = actionLabel)
      }
    }
  }
}
