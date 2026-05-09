package com.example.bizstock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.bizstock.data.Product

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryListScreen(viewModel: AuthViewModel) {
    val products by viewModel.getProductsFlow().collectAsState(initial = emptyList())
    var searchQuery by remember { mutableStateOf("") }

    var selectedProductForSale by remember { mutableStateOf<Product?>(null) }
    var selectedProductForEdit by remember { mutableStateOf<Product?>(null) }
    var saleQuantity by remember { mutableStateOf("") }
    var salePrice by remember { mutableStateOf("") }

    LaunchedEffect(selectedProductForSale) {
        if (selectedProductForSale != null) {
            salePrice = selectedProductForSale!!.price.toString()
        }
    }

    val filteredProducts = remember(products, searchQuery) {
        if (searchQuery.isEmpty()) products
        else products.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    val sheetState = rememberModalBottomSheetState()
    val editSheetState = rememberModalBottomSheetState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                "Inventory",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Professional stock management",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search catalogue...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(20.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (filteredProducts.isEmpty()) {
                EmptyInventoryView(searchQuery)
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredProducts) { product ->
                        ProductItem(
                            product = product,
                            onSell = { 
                                selectedProductForSale = product
                                saleQuantity = "" // Reset quantity
                                // Price is reset in LaunchedEffect
                            },
                            onEdit = { selectedProductForEdit = product },
                            onDelete = { viewModel.deleteProduct(product) }
                        )
                    }
                }
            }
        }

        // Sale Bottom Sheet
        if (selectedProductForSale != null) {
            ModalBottomSheet(
                onDismissRequest = { selectedProductForSale = null },
                sheetState = sheetState,
                dragHandle = { BottomSheetDefaults.DragHandle() },
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                SaleInputSection(
                    product = selectedProductForSale!!,
                    saleQuantity = saleQuantity,
                    onSaleQuantityChange = { saleQuantity = it },
                    salePrice = salePrice,
                    onSalePriceChange = { salePrice = it },
                    onConfirm = {
                        val qty = saleQuantity.toIntOrNull() ?: return@SaleInputSection
                        val price = salePrice.toDoubleOrNull() ?: selectedProductForSale!!.price
                        
                        if (qty > selectedProductForSale!!.quantity) return@SaleInputSection
                        
                        viewModel.recordSale(selectedProductForSale!!, qty, price)
                        selectedProductForSale = null
                        saleQuantity = ""
                        salePrice = ""
                    },
                    onCancel = { selectedProductForSale = null; saleQuantity = ""; salePrice = "" }
                )
                Spacer(modifier = Modifier.height(48.dp))
            }
        }

        // Edit Bottom Sheet
        if (selectedProductForEdit != null) {
            ModalBottomSheet(
                onDismissRequest = { selectedProductForEdit = null },
                sheetState = editSheetState,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                EditProductSection(
                    product = selectedProductForEdit!!,
                    onSave = { updatedProduct ->
                        viewModel.updateProduct(updatedProduct)
                        selectedProductForEdit = null
                    },
                    onCancel = { selectedProductForEdit = null }
                )
                Spacer(modifier = Modifier.height(48.dp))
            }
        }
    }
}

@Composable
fun EditProductSection(
    product: Product,
    onSave: (Product) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember { mutableStateOf(product.name) }
    var price by remember { mutableStateOf(product.price.toString()) }
    var buyingPrice by remember { mutableStateOf(product.buyingPrice.toString()) }
    var quantity by remember { mutableStateOf(product.quantity.toString()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Edit Product", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(24.dp))
        
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Product Name") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = price,
                onValueChange = { price = it },
                label = { Text("Selling Price") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            OutlinedTextField(
                value = buyingPrice,
                onValueChange = { buyingPrice = it },
                label = { Text("Buying Price") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = quantity,
            onValueChange = { quantity = it },
            label = { Text("Stock Quantity") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    onSave(product.copy(
                        name = name,
                        price = price.toDoubleOrNull() ?: product.price,
                        buyingPrice = buyingPrice.toDoubleOrNull() ?: product.buyingPrice,
                        quantity = quantity.toIntOrNull() ?: product.quantity
                    ))
                },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Save Changes")
            }
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Cancel")
            }
        }
    }
}

@Composable
fun EmptyInventoryView(searchQuery: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                modifier = Modifier.size(100.dp),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Inventory2,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                if (searchQuery.isEmpty()) "Inventory Empty" else "No Results",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                if (searchQuery.isEmpty()) "Add products to start tracking" else "Try adjusting your search terms",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
