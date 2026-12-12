package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CartItem
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.data.formatFcfa
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductVisual

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
  purchasesState: UiState<List<Order>>,
  salesState: UiState<List<Order>>,
  onUpdateOrderStatus: (orderId: String, newStatus: OrderStatus) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedTab by remember { mutableIntStateOf(0) }

  Column(modifier = modifier.fillMaxSize()) {
    Text(
      text = stringResource(R.string.nav_orders),
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onBackground,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )

    SecondaryTabRow(selectedTabIndex = selectedTab) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text("Mes achats") },
        modifier = Modifier.testTag("orders_tab_purchases"),
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text("Mes ventes") },
        modifier = Modifier.testTag("orders_tab_sales"),
      )
    }

    val activeState = if (selectedTab == 0) purchasesState else salesState
    val isSellerView = selectedTab == 1

    when (activeState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Text(
            text = activeState.message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
      is UiState.Success -> {
        if (activeState.data.isEmpty()) {
          EmptyStateCard(
            illustrationRes = R.drawable.img_empty_bag,
            contentDescription = stringResource(R.string.cd_empty_bag),
            title = stringResource(R.string.empty_orders_title),
            subtitle = stringResource(R.string.empty_orders_subtitle),
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(activeState.data, key = { it.id }) { order ->
              OrderCard(
                order = order,
                isSellerView = isSellerView,
                onUpdateStatus = { nextStatus -> onUpdateOrderStatus(order.id, nextStatus) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OrderCard(
  order: Order,
  isSellerView: Boolean,
  onUpdateStatus: (OrderStatus) -> Unit,
) {
  val status = order.statusEnum
  val (badgeBg, badgeFg) =
    when (status) {
      OrderStatus.PENDING ->
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
      OrderStatus.CONFIRMED ->
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
      OrderStatus.SHIPPED ->
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
      OrderStatus.DELIVERED ->
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
      OrderStatus.CANCELLED ->
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth().testTag("order_card_${order.id}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = order.productTitle,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Surface(color = badgeBg, contentColor = badgeFg, shape = RoundedCornerShape(50)) {
          Text(
            text = status.labelFr,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text = "${order.quantity} × ${formatFcfa(order.unitPrice)} = ${formatFcfa(order.totalPrice)}",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )

      Text(
        text =
          if (isSellerView) {
            "Acheteur : ${order.buyerName}"
          } else {
            "Vendeur : ${order.sellerName}"
          },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Text(
        text = "Livraison : ${order.deliveryAddress}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (!order.note.isNullOrBlank()) {
        Text(
          text = "Note : ${order.note}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED) {
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (isSellerView) {
            when (status) {
              OrderStatus.PENDING -> {
                OutlinedButton(
                  onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                  Text("Refuser")
                }
                Button(
                  onClick = { onUpdateStatus(OrderStatus.CONFIRMED) },
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Confirmer")
                }
              }
              OrderStatus.CONFIRMED -> {
                Button(
                  onClick = { onUpdateStatus(OrderStatus.SHIPPED) },
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Marquer expédiée")
                }
              }
              OrderStatus.SHIPPED -> {
                Button(
                  onClick = { onUpdateStatus(OrderStatus.DELIVERED) },
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Marquer livrée")
                }
              }
              OrderStatus.DELIVERED, OrderStatus.CANCELLED -> Unit
            }
          } else if (status == OrderStatus.PENDING) {
            OutlinedButton(
              onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
              Text("Annuler la commande")
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
  cartItems: List<CartItem>,
  isSubmitting: Boolean,
  onBack: () -> Unit,
  onUpdateQuantity: (productId: String, qty: Int) -> Unit,
  onRemoveItem: (productId: String) -> Unit,
  onClearCart: () -> Unit,
  onCheckout: (deliveryAddress: String, note: String?) -> Unit,
) {
  BackHandler(onBack = onBack)

  var address by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  var addressError by remember { mutableStateOf<String?>(null) }

  val totalAmount = remember(cartItems) {
    cartItems.sumOf { it.product.price * it.quantity }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.cart_title)) },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("cart_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
            )
          }
        },
        actions = {
          if (cartItems.isNotEmpty()) {
            TextButton(onClick = onClearCart) {
              Text("Vider")
            }
          }
        },
      )
    },
    bottomBar = {
      if (cartItems.isNotEmpty()) {
        Surface(tonalElevation = 3.dp, shadowElevation = 6.dp) {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Total à payer", style = MaterialTheme.typography.titleMedium)
              Text(
                text = formatFcfa(totalAmount),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Button(
              onClick = {
                if (address.trim().length < 3) {
                  addressError = "Entrez au moins 3 caractères pour la livraison."
                } else {
                  onCheckout(address.trim(), note.trim().ifBlank { null })
                }
              },
              enabled = !isSubmitting,
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .testTag("cart_checkout_button"),
            ) {
              if (isSubmitting) {
                CircularProgressIndicator(
                  modifier = Modifier.size(22.dp),
                  color = MaterialTheme.colorScheme.onPrimary,
                  strokeWidth = 2.dp,
                )
              } else {
                Text(stringResource(R.string.checkout_confirm_button))
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      if (cartItems.isEmpty()) {
        EmptyStateCard(
          illustrationRes = R.drawable.img_empty_bag,
          contentDescription = stringResource(R.string.cd_empty_bag),
          title = stringResource(R.string.cart_empty_title),
          subtitle = stringResource(R.string.cart_empty_subtitle),
          actionLabel = "Explorer le marché",
          onAction = onBack,
          modifier = Modifier.widthIn(max = 520.dp).fillMaxSize(),
        )
      } else {
        LazyColumn(
          modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(cartItems, key = { it.product.id }) { item ->
            Card(
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                ProductVisual(
                  imageBase64 = item.product.imageBase64,
                  category = item.product.categoryEnum,
                  title = item.product.title,
                  modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.medium),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.product.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = formatFcfa(item.product.price),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                      onClick = { onUpdateQuantity(item.product.id, item.quantity - 1) },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Filled.Remove, contentDescription = "Diminuer")
                    }
                    Text(
                      text = item.quantity.toString(),
                      style = MaterialTheme.typography.titleSmall,
                    )
                    IconButton(
                      onClick = { onUpdateQuantity(item.product.id, item.quantity + 1) },
                      enabled = item.quantity < item.product.stock.toInt().coerceAtLeast(1),
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Filled.Add, contentDescription = "Augmenter")
                    }
                  }
                }
                IconButton(
                  onClick = { onRemoveItem(item.product.id) },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Retirer du panier",
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }

          item {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
              value = address,
              onValueChange = {
                address = it.take(150)
                addressError = null
              },
              label = { Text(stringResource(R.string.checkout_address_label)) },
              isError = addressError != null,
              supportingText = {
                Text(addressError ?: "Ex: Marcory Zone 4, Abidjan (min. 3 car.)")
              },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("cart_address_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
              value = note,
              onValueChange = { note = it.take(200) },
              label = { Text(stringResource(R.string.checkout_note_label)) },
              maxLines = 3,
              modifier = Modifier.fillMaxWidth().testTag("cart_note_input"),
            )
          }
        }
      }
    }
  }
}
