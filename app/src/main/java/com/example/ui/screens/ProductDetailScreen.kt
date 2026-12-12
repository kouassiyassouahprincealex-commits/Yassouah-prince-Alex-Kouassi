package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Product
import com.example.data.ProductStatus
import com.example.data.formatFcfa
import com.example.ui.components.ProductVisual
import com.example.ui.components.categoryIcon

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
  product: Product,
  currentUserId: String,
  isFavorite: Boolean,
  isSubmitting: Boolean,
  onBack: () -> Unit,
  onToggleFavorite: () -> Unit,
  onAddToCart: (Int) -> Unit,
  onPlaceDirectOrder: (Int, String, String?) -> Unit,
  onEditProduct: () -> Unit,
  onToggleStatus: () -> Unit,
  onDeleteProduct: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val isSeller = product.sellerId == currentUserId
  val maxQty = product.stock.toInt().coerceIn(1, 99)
  var quantity by remember(product.id) { mutableIntStateOf(1) }
  var showOrderSheet by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Détail de l'article", maxLines = 1) },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
            )
          }
        },
        actions = {
          if (!isSeller) {
            IconButton(
              onClick = onToggleFavorite,
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("detail_favorite_button"),
            ) {
              Icon(
                imageVector =
                  if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(R.string.cd_favorite),
                tint =
                  if (isFavorite) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurface
                  },
              )
            }
          }
        },
      )
    },
    bottomBar = {
      Surface(
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
          if (isSeller) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = onEditProduct,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("detail_edit_button"),
              ) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Modifier")
              }
              Button(
                onClick = onToggleStatus,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("detail_toggle_status_button"),
              ) {
                Text(
                  if (product.statusEnum == ProductStatus.AVAILABLE) "Marquer vendu" else "Remettre en vente"
                )
              }
            }
          } else if (product.statusEnum == ProductStatus.AVAILABLE && product.stock > 0) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = { onAddToCart(quantity) },
                modifier =
                  Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("add_to_cart_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.AddShoppingCart,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Panier")
              }

              Button(
                onClick = { showOrderSheet = true },
                modifier =
                  Modifier
                    .weight(1.3f)
                    .height(50.dp)
                    .testTag("order_now_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.ShoppingBag,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Commander")
              }
            }
          } else {
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "Cet article n'est actuellement plus disponible.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(14.dp),
              )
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
      Column(
        modifier =
          Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        ProductVisual(
          imageBase64 = product.imageBase64,
          category = product.categoryEnum,
          title = product.title,
          modifier =
            Modifier
              .fillMaxWidth()
              .height(260.dp)
              .clip(MaterialTheme.shapes.extraLarge),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AssistPill(
            text = product.categoryEnum.labelFr,
            icon = categoryIcon(product.categoryEnum),
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          AssistPill(
            text = product.conditionEnum.labelFr,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
          )
          AssistPill(
            text = product.statusEnum.labelFr,
            containerColor =
              if (product.statusEnum == ProductStatus.AVAILABLE) {
                MaterialTheme.colorScheme.primaryContainer
              } else {
                MaterialTheme.colorScheme.errorContainer
              },
            contentColor =
              if (product.statusEnum == ProductStatus.AVAILABLE) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onErrorContainer
              },
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = product.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = formatFcfa(product.price),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
          )
        }

        if (!isSeller && product.statusEnum == ProductStatus.AVAILABLE && product.stock > 0) {
          Card(
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
              )
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text("Quantité souhaitée", style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "${product.stock} disponible(s) en stock",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { if (quantity > 1) quantity-- },
                  enabled = quantity > 1,
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Filled.Remove, contentDescription = "Diminuer")
                }
                Text(
                  text = quantity.toString(),
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.padding(horizontal = 8.dp),
                )
                IconButton(
                  onClick = { if (quantity < maxQty) quantity++ },
                  enabled = quantity < maxQty,
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = "Augmenter")
                }
              }
            }
          }
        }

        Card(
          colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Description",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = product.description,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Card(
          colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text("Informations vendeur", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Filled.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(text = product.sellerName, style = MaterialTheme.typography.bodyMedium)
            }
            if (!product.location.isNullOrBlank()) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Filled.LocationOn,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = product.location, style = MaterialTheme.typography.bodyMedium)
              }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Filled.Inventory,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Stock : ${product.stock} unité(s)",
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }

        if (isSeller) {
          OutlinedButton(
            onClick = { showDeleteDialog = true },
            colors =
              ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
              ),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("detail_delete_button"),
          ) {
            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Supprimer cet article")
          }
        }
      }
    }
  }

  if (showOrderSheet) {
    var address by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var addressError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = { if (!isSubmitting) showOrderSheet = false }) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Finaliser la commande",
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text = "${product.title} × $quantity • ${formatFcfa(product.price * quantity)}",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )

        OutlinedTextField(
          value = address,
          onValueChange = {
            address = it.take(150)
            addressError = null
          },
          label = { Text(stringResource(R.string.checkout_address_label)) },
          isError = addressError != null,
          supportingText = {
            Text(addressError ?: "Ex: Cocody Angré, près du marché (min. 3 car.)")
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("checkout_address_input"),
        )

        OutlinedTextField(
          value = note,
          onValueChange = { note = it.take(200) },
          label = { Text(stringResource(R.string.checkout_note_label)) },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("checkout_note_input"),
        )

        Button(
          onClick = {
            if (address.trim().length < 3) {
              addressError = "Entrez au moins 3 caractères pour la livraison."
            } else {
              showOrderSheet = false
              onPlaceDirectOrder(quantity, address.trim(), note.trim().ifBlank { null })
            }
          },
          enabled = !isSubmitting,
          modifier =
            Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("confirm_direct_order_button"),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
            )
          } else {
            Text(stringResource(R.string.checkout_confirm_button))
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text("Supprimer l'article ?") },
      text = {
        Text("Cette annonce sera définitivement retirée de Niamké Market.")
      },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteDialog = false
            onDeleteProduct()
          }
        ) {
          Text("Supprimer", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text("Annuler")
        }
      },
    )
  }
}

@Composable
private fun AssistPill(
  text: String,
  containerColor: androidx.compose.ui.graphics.Color,
  contentColor: androidx.compose.ui.graphics.Color,
  icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
  Surface(
    color = containerColor,
    contentColor = contentColor,
    shape = RoundedCornerShape(50),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
      }
      Text(text = text, style = MaterialTheme.typography.labelMedium)
    }
  }
}
