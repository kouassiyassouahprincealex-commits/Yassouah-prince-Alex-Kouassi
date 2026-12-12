package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOutUser
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.UiState
import com.example.data.friendlyFirestoreMessage
import com.example.ui.screens.CartScreen
import com.example.ui.screens.MarketFeedScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.SellProductScreen
import com.example.ui.screens.SellerShopScreen
import com.example.viewmodel.MarketplaceViewModel
import kotlinx.coroutines.launch

enum class MainTab(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  MARKET("market", R.string.nav_market, Icons.Filled.Storefront, Icons.Outlined.Storefront),
  SELL("sell", R.string.nav_sell, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
  ORDERS("orders", R.string.nav_orders, Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag),
  SHOP("shop", R.string.nav_shop, Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
}

private sealed interface SubScreen {
  data object None : SubScreen
  data class Detail(val productId: String) : SubScreen
  data class Edit(val product: Product) : SubScreen
  data object Cart : SubScreen
}

@Composable
fun NiamkeMarketShell(
  viewModel: MarketplaceViewModel,
  userEmail: String?,
  userPhotoUrl: String?,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  val productsState by viewModel.marketplaceProducts.collectAsStateWithLifecycle()
  val myProductsState by viewModel.myProducts.collectAsStateWithLifecycle()
  val purchasesState by viewModel.myPurchases.collectAsStateWithLifecycle()
  val salesState by viewModel.mySales.collectAsStateWithLifecycle()
  val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
  val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
  val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
  val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

  var activeTab by remember { mutableStateOf(MainTab.MARKET) }
  var subScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }

  val pendingSalesCount =
    (salesState as? UiState.Success)?.data?.count { it.statusEnum == OrderStatus.PENDING } ?: 0
  val cartCount = cartItems.sumOf { it.quantity }

  fun showMessage(msg: String) {
    scope.launch { snackbarHostState.showSnackbar(msg) }
  }

  // Resolve latest product snapshot for Detail screen
  val detailProduct: Product? =
    when (val s = subScreen) {
      is SubScreen.Detail -> {
        val fromMarket =
          (productsState as? UiState.Success)?.data?.firstOrNull { it.id == s.productId }
        val fromMine =
          (myProductsState as? UiState.Success)?.data?.firstOrNull { it.id == s.productId }
        fromMarket ?: fromMine
      }
      else -> null
    }

  when (val screen = subScreen) {
    is SubScreen.Detail -> {
      if (detailProduct != null) {
        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { _ ->
          ProductDetailScreen(
            product = detailProduct,
            currentUserId = viewModel.currentUserId,
            isFavorite = favoriteIds.contains(detailProduct.id),
            isSubmitting = isSubmitting,
            onBack = { subScreen = SubScreen.None },
            onToggleFavorite = {
              viewModel.toggleFavorite(detailProduct.id) { msg -> showMessage(msg) }
            },
            onAddToCart = { qty ->
              viewModel.addToCart(detailProduct, qty)
              showMessage("Ajouté au panier !")
            },
            onPlaceDirectOrder = { qty, address, note ->
              viewModel.orderSingleProduct(detailProduct, qty, address, note) { res ->
                res.onSuccess {
                  subScreen = SubScreen.None
                  activeTab = MainTab.ORDERS
                  showMessage("Commande envoyée au vendeur !")
                }.onFailure { err ->
                  showMessage(friendlyFirestoreMessage(err, "Échec de la commande."))
                }
              }
            },
            onEditProduct = { subScreen = SubScreen.Edit(detailProduct) },
            onToggleStatus = {
              viewModel.toggleProductStatus(detailProduct) { res ->
                res.onSuccess { showMessage("Statut mis à jour.") }
                  .onFailure { err ->
                    showMessage(friendlyFirestoreMessage(err, "Erreur lors de la mise à jour."))
                  }
              }
            },
            onDeleteProduct = {
              viewModel.deleteProduct(detailProduct.id) { res ->
                res.onSuccess {
                  subScreen = SubScreen.None
                  showMessage("Article supprimé.")
                }.onFailure { err ->
                  showMessage(friendlyFirestoreMessage(err, "Impossible de supprimer l'article."))
                }
              }
            },
          )
        }
      } else {
        subScreen = SubScreen.None
      }
    }
    is SubScreen.Edit -> {
      Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { _ ->
        SellProductScreen(
          editingProduct = screen.product,
          isSubmitting = isSubmitting,
          onBack = { subScreen = SubScreen.None },
          onSubmit = { title, desc, cat, cond, price, stock, loc, img, status ->
            viewModel.editProduct(
              productId = screen.product.id,
              title = title,
              description = desc,
              category = cat,
              condition = cond,
              price = price,
              stock = stock,
              location = loc,
              imageBase64 = img,
              status = status,
            ) { res ->
              res.onSuccess {
                subScreen = SubScreen.None
                showMessage("Article mis à jour !")
              }.onFailure { err ->
                showMessage(friendlyFirestoreMessage(err, "Erreur lors de la modification."))
              }
            }
          },
        )
      }
    }
    is SubScreen.Cart -> {
      Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { _ ->
        CartScreen(
          cartItems = cartItems,
          isSubmitting = isSubmitting,
          onBack = { subScreen = SubScreen.None },
          onUpdateQuantity = viewModel::updateCartQuantity,
          onRemoveItem = viewModel::removeFromCart,
          onClearCart = viewModel::clearCart,
          onCheckout = { address, note ->
            viewModel.checkoutCart(address, note) { res ->
              res.onSuccess { count ->
                subScreen = SubScreen.None
                activeTab = MainTab.ORDERS
                showMessage("$count commande(s) confirmée(s) !")
              }.onFailure { err ->
                showMessage(friendlyFirestoreMessage(err, "Erreur lors de la commande."))
              }
            }
          },
        )
      }
    }
    SubScreen.None -> {
      BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
          contentWindowInsets = WindowInsets.statusBars,
          snackbarHost = { SnackbarHost(snackbarHostState) },
          bottomBar = {
            if (!useRail) {
              NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                windowInsets = WindowInsets.navigationBars,
              ) {
                MainTab.entries.forEach { tab ->
                  val selected = activeTab == tab
                  NavigationBarItem(
                    selected = selected,
                    onClick = { activeTab = tab },
                    icon = {
                      val badgeCount = if (tab == MainTab.ORDERS) pendingSalesCount else 0
                      BadgedBox(
                        badge = {
                          if (badgeCount > 0) {
                            Badge { Text(badgeCount.toString()) }
                          }
                        }
                      ) {
                        Icon(
                          imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                          contentDescription = stringResource(tab.labelRes),
                        )
                      }
                    },
                    label = { Text(stringResource(tab.labelRes)) },
                    modifier = Modifier.testTag("nav_tab_${tab.route}"),
                  )
                }
              }
            }
          },
        ) { innerPadding ->
          Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (useRail) {
              NavigationRail(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.navigationBars),
              ) {
                MainTab.entries.forEach { tab ->
                  val selected = activeTab == tab
                  NavigationRailItem(
                    selected = selected,
                    onClick = { activeTab = tab },
                    icon = {
                      val badgeCount = if (tab == MainTab.ORDERS) pendingSalesCount else 0
                      BadgedBox(
                        badge = {
                          if (badgeCount > 0) {
                            Badge { Text(badgeCount.toString()) }
                          }
                        }
                      ) {
                        Icon(
                          imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                          contentDescription = stringResource(tab.labelRes),
                        )
                      }
                    },
                    label = { Text(stringResource(tab.labelRes)) },
                    modifier = Modifier.testTag("rail_tab_${tab.route}"),
                  )
                }
              }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
              when (activeTab) {
                MainTab.MARKET -> {
                  MarketFeedScreen(
                    productsState = productsState,
                    favoriteIds = favoriteIds,
                    currentUserId = viewModel.currentUserId,
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    favoritesOnly = favoritesOnly,
                    cartCount = cartCount,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onSelectCategory = viewModel::selectCategory,
                    onToggleFavoritesOnly = viewModel::toggleFavoritesOnly,
                    onOpenCart = { subScreen = SubScreen.Cart },
                    onOpenSell = { activeTab = MainTab.SELL },
                    onProductClick = { product -> subScreen = SubScreen.Detail(product.id) },
                    onToggleFavorite = { productId ->
                      viewModel.toggleFavorite(productId) { msg -> showMessage(msg) }
                    },
                  )
                }
                MainTab.SELL -> {
                  SellProductScreen(
                    editingProduct = null,
                    isSubmitting = isSubmitting,
                    onBack = null,
                    onSubmit = { title, desc, cat, cond, price, stock, loc, img, _ ->
                      viewModel.publishProduct(
                        title = title,
                        description = desc,
                        category = cat,
                        condition = cond,
                        price = price,
                        stock = stock,
                        location = loc,
                        imageBase64 = img,
                      ) { res ->
                        res.onSuccess {
                          activeTab = MainTab.SHOP
                          showMessage("Article publié sur Niamké Market !")
                        }.onFailure { err ->
                          showMessage(
                            friendlyFirestoreMessage(err, "Impossible de publier l'article.")
                          )
                        }
                      }
                    },
                  )
                }
                MainTab.ORDERS -> {
                  OrdersScreen(
                    purchasesState = purchasesState,
                    salesState = salesState,
                    onUpdateOrderStatus = { orderId, nextStatus ->
                      viewModel.updateOrderStatus(orderId, nextStatus) { res ->
                        res.onSuccess { showMessage("Statut de commande mis à jour.") }
                          .onFailure { err ->
                            showMessage(
                              friendlyFirestoreMessage(err, "Impossible de mettre à jour la commande.")
                            )
                          }
                      }
                    },
                  )
                }
                MainTab.SHOP -> {
                  SellerShopScreen(
                    userName = viewModel.currentUserName,
                    userEmail = userEmail,
                    userPhotoUrl = userPhotoUrl,
                    myProductsState = myProductsState,
                    mySalesState = salesState,
                    onOpenSell = { activeTab = MainTab.SELL },
                    onProductClick = { product -> subScreen = SubScreen.Detail(product.id) },
                    onEditProduct = { product -> subScreen = SubScreen.Edit(product) },
                    onToggleStatus = { product ->
                      viewModel.toggleProductStatus(product) { res ->
                        res.onSuccess { showMessage("Statut mis à jour.") }
                          .onFailure { err ->
                            showMessage(friendlyFirestoreMessage(err, "Erreur lors de la mise à jour."))
                          }
                      }
                    },
                    onDeleteProduct = { product ->
                      viewModel.deleteProduct(product.id) { res ->
                        res.onSuccess { showMessage("Article supprimé.") }
                          .onFailure { err ->
                            showMessage(friendlyFirestoreMessage(err, "Impossible de supprimer."))
                          }
                      }
                    },
                    onSignOut = {
                      signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                      )
                    },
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
