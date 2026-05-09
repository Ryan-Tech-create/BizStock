package com.example.bizstock.ui

import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bizstock.data.Product
import com.example.bizstock.data.Sale
import com.example.bizstock.data.UserProfile
import com.example.bizstock.utils.ImageUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    var authState by mutableStateOf<FirebaseUser?>(auth.currentUser)
        private set

    var userProfile by mutableStateOf<UserProfile?>(null)
        private set

    init {
        authState?.let { fetchUserProfile(it.uid) }
    }

    fun register(username: String, email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    val profileUpdates = userProfileChangeRequest {
                        displayName = username
                    }

                    user?.updateProfile(profileUpdates)
                        ?.addOnCompleteListener {
                            val profile = UserProfile(
                                uid = user!!.uid,
                                username = username,
                                email = email,
                                photoUrl = ""
                            )
                            db.collection("users").document(user.uid).set(profile)
                                .addOnSuccessListener {
                                    userProfile = profile
                                    authState = user
                                    onResult(true, null)
                                }
                                .addOnFailureListener {
                                    onResult(false, "Firestore Profile Creation Failed: ${it.message}")
                                }
                        }
                } else {
                    onResult(false, task.exception?.message)
                }
            }
    }

    fun login(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    fetchUserProfile(user!!.uid)
                    authState = user
                    onResult(true, null)
                } else {
                    onResult(false, task.exception?.message)
                }
            }
    }

    private fun fetchUserProfile(uid: String) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                userProfile = doc.toObject(UserProfile::class.java)
                Log.d("AuthViewModel", "Profile loaded: ${userProfile?.username}, photoUrl: ${userProfile?.photoUrl}")
            }
            .addOnFailureListener {
                Log.e("AuthViewModel", "Failed to fetch profile: ${it.message}")
            }
    }

    fun uploadProfileImage(context: android.content.Context, uri: Uri, onResult: (Boolean, String?) -> Unit) {
        val uid = auth.currentUser?.uid ?: return
        
        viewModelScope.launch {
            Log.d("AuthViewModel", "Starting profile image upload...")
            val imageUrl = ImageUtils.uploadToCloudinary(uri, context)
            if (imageUrl != null) {
                val updates = mapOf("photoUrl" to imageUrl)
                
                db.collection("users").document(uid)
                    .set(updates, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener {
                        userProfile = userProfile?.copy(photoUrl = imageUrl) ?: UserProfile(uid = uid, photoUrl = imageUrl)
                        onResult(true, null)
                    }
                    .addOnFailureListener { e ->
                        onResult(false, "Firestore Update Failed: ${e.message}")
                    }
            } else {
                onResult(false, "Image upload failed. Check your connection or Cloudinary settings.")
            }
        }
    }

    fun updateUsername(newUsername: String, onResult: (Boolean, String?) -> Unit) {
        val uid = auth.currentUser?.uid ?: return
        val updates = mapOf("username" to newUsername)
        db.collection("users").document(uid).set(updates, com.google.firebase.firestore.SetOptions.merge())
            .addOnSuccessListener {
                userProfile = userProfile?.copy(username = newUsername) ?: UserProfile(uid = uid, username = newUsername)
                onResult(true, null)
            }
            .addOnFailureListener {
                onResult(false, "Failed to update username: ${it.message}")
            }
    }

    fun changePassword(newPassword: String, onResult: (Boolean, String?) -> Unit) {
        if (newPassword.isBlank()) {
            onResult(false, "Password cannot be empty")
            return
        }
        auth.currentUser?.updatePassword(newPassword)
            ?.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, null)
                } else {
                    onResult(false, "Password update failed: ${task.exception?.message}")
                }
            }
    }

    fun logout() {
        auth.signOut()
        authState = null
        userProfile = null
    }

    // --- CLOUD CRUD LOGIC (Firestore) ---

    fun getProductsFlow(): Flow<List<Product>> = callbackFlow {
        val uid = auth.currentUser?.uid ?: return@callbackFlow
        val listener = db.collection("users").document(uid).collection("products")
            .addSnapshotListener { snapshot, _ ->
                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Product::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    fun getSalesFlow(): Flow<List<Sale>> = callbackFlow {
        val uid = auth.currentUser?.uid ?: return@callbackFlow
        val listener = db.collection("users").document(uid).collection("sales")
            .orderBy("date", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Sale::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    fun addProduct(product: Product) {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid).collection("products").add(product)
            .addOnSuccessListener {
                Log.d("AuthViewModel", "Product added: ${it.id}")
            }
    }

    fun updateProduct(product: Product) {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid).collection("products").document(product.id).set(product)
    }

    fun deleteProduct(product: Product) {
        val uid = auth.currentUser?.uid ?: return
        
        // 1. Delete the product
        db.collection("users").document(uid).collection("products").document(product.id).delete()
        
        // 2. Cleanup: Delete all sales associated with this product
        db.collection("users").document(uid).collection("sales")
            .whereEqualTo("productId", product.id)
            .get()
            .addOnSuccessListener { snapshot ->
                for (doc in snapshot.documents) {
                    doc.reference.delete()
                }
                Log.d("AuthViewModel", "Cleaned up ${snapshot.size()} sales for deleted product")
            }
    }

    fun recordSale(product: Product, quantity: Int, customUnitPrice: Double? = null) {
        val uid = auth.currentUser?.uid ?: return
        val finalUnitPrice = customUnitPrice ?: product.price
        val sale = Sale(
            userId = uid,
            productId = product.id,
            productName = product.name, // Store name at time of sale
            quantitySold = quantity,
            totalPrice = quantity * finalUnitPrice,
            unitCost = product.buyingPrice,
            date = System.currentTimeMillis()
        )
        db.collection("users").document(uid).collection("sales").add(sale)
        updateProduct(product.copy(quantity = product.quantity - quantity))
    }
}
