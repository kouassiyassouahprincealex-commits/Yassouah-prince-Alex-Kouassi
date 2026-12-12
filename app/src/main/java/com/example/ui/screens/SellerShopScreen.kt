package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.ProductStatus
import com.example.data.UiState
import com.example.data.formatFcfa
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductVisual

@Composable
fun SellerShopScreen(
  userName: String,
  userEmail: String?,
  userPhotoUrl: String?,
  myProductsState: UiState<List<Product>>,
  mySalesState: UiState<List<Order>>,
  onOpenSell: () -> Unit,
  onProductClick: (Product) -> Unit,
  onEditProduct: (Product) -> Unit,
  onToggleStatus: (Product) -> Unit,
  onDeleteProduct: (Product) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeListingsCount =
    (myProductsState as? UiState.Success)?.data?.count { it.statusEnum == ProductStatus.AVAILABLE }
      ?: 0
  val deliveredSales =
    remember(mySalesState) {
      (mySalesState as? UiState.Success)?.data?.filter { it.statusEnum == OrderStatus.DELIVERED }
        ?: emptyList()
    }
  val revenueTotal = remember(deliveredSales) { deliveredSales.sumOf { it.totalPrice } }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Card(
        colors =
          CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.extraLarge,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (!userPhotoUrl.isNullOrBlank()) {
            AsyncImage(
              model = userPhotoUrl,
              contentDescription = userName,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(56.dp).clip(CircleShape),
            )
          } else {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(56.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Person,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(28.dp),
                )
              }
            }
          }

          Spacer(modifier = Modifier.width(14.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = userName,
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (!userEmail.isNullOrBlank()) {
              Text(
                text = userEmail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("sign_out_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = stringResource(R.string.sign_out_button),
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        KpiCard(
          label = "En vente",
          value = activeListingsCount.toString(),
          modifier = Modifier.weight(1f),
        )
        KpiCard(
          label = "Ventes livrées",
          value = deliveredSales.size.toString(),
          modifier = Modifier.weight(1f),
        )
        KpiCard(
          label = "Revenus",
          value = formatFcfa(revenueTotal),
          modifier = Modifier.weight(1.4f),
        )
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Mes annonces",
          style = MaterialTheme.typography.titleLarge,
        )
        Button(
          onClick = onOpenSell,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("shop_add_product_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Ajouter")
        }
      }
    }

    when (myProductsState) {
      is UiState.Loading -> {
        item {
          Box(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      }
      is UiState.Error -> {
        item {
          Text(
            text = myProductsState.message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
      is UiState.Success -> {
        if (myProductsState.data.isEmpty()) {
          item {
            EmptyStateCard(
              illustrationRes = R.drawable.img_seller_shop,
              contentDescription = stringResource(R.string.cd_empty_shop),
              title = stringResource(R.string.empty_shop_title),
              subtitle = stringResource(R.string.empty_shop_subtitle),
              actionLabel = stringResource(R.string.publish_button),
              onAction = onOpenSell,
            )
          }
        } else {
          items(myProductsState.data, key = { it.id }) { product ->
            SellerListingCard(
              product = product,
              onClick = { onProductClick(product) },
              onEdit = { onEditProduct(product) },
              onToggleStatus = { onToggleStatus(product) },
              onDelete = { onDeleteProduct(product) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun KpiCard(label: String, value: String, modifier: Modifier = Modifier) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SellerListingCard(
  product: Product,
  onClick: () -> Unit,
  onEdit: () -> Unit,
  onToggleStatus: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ProductVisual(
        imageBase64 = product.imageBase64,
        category = product.categoryEnum,
        title = product.title,
        modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.medium),
      )

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = product.title,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = formatFcfa(product.price),
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
          color =
            if (product.statusEnum == ProductStatus.AVAILABLE) {
              MaterialTheme.colorScheme.secondaryContainer
            } else {
              MaterialTheme.colorScheme.surfaceContainerHigh
            },
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = "${product.statusEnum.labelFr} • Stock ${product.stock}",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      IconButton(
        onClick = onToggleStatus,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = Icons.Filled.SwapHoriz,
          contentDescription = "Changer statut",
          tint = MaterialTheme.colorScheme.secondary,
        )
      }
      IconButton(
        onClick = onEdit,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = Icons.Filled.Edit,
          contentDescription = "Modifier",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(
        onClick = onDelete,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = Icons.Filled.Delete,
          contentDescription = "Supprimer",
          tint = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}
