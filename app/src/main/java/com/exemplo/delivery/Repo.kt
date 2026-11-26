package com.exemplo.delivery

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object Repo {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    suspend fun register(name: String, email: String, password: String, role: String): AppUser {
        val res = auth.createUserWithEmailAndPassword(email, password).await()
        val user = AppUser(res.user!!.uid, name, email, role)
        db.collection("users").document(user.uid).set(user).await()
        return user
    }

    suspend fun login(email: String, password: String): AppUser {
        val res = auth.signInWithEmailAndPassword(email, password).await()
        return getUser(res.user!!.uid)
    }

    suspend fun getUser(uid: String): AppUser =
        db.collection("users").document(uid).get().await().toObject(AppUser::class.java)!!

    fun logout() = auth.signOut()

    suspend fun addProduct(p: Product) {
        val ref = db.collection("products").document()
        ref.set(p.copy(id = ref.id)).await()
    }

    suspend fun products(restaurantId: String): List<Product> =
        db.collection("products").whereEqualTo("restaurantId", restaurantId)
            .get().await().toObjects(Product::class.java)

    suspend fun restaurants(): List<AppUser> =
        db.collection("users").whereEqualTo("role", "RESTAURANTE")
            .get().await().toObjects(AppUser::class.java)

    suspend fun placeOrder(o: Order) {
        val ref = db.collection("orders").document()
        ref.set(o.copy(id = ref.id)).await()
    }

    suspend fun clientOrders(clientId: String): List<Order> =
        db.collection("orders").whereEqualTo("clientId", clientId)
            .get().await().toObjects(Order::class.java)
            .sortedByDescending { it.createdAt }

    suspend fun restaurantOrders(restaurantId: String): List<Order> =
        db.collection("orders").whereEqualTo("restaurantId", restaurantId)
            .get().await().toObjects(Order::class.java)
            .sortedByDescending { it.createdAt }

    suspend fun updateStatus(orderId: String, status: String) {
        db.collection("orders").document(orderId).update("status", status).await()
    }
}