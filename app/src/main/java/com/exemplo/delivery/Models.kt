package com.exemplo.delivery

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class AppUser(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "CLIENTE" // "CLIENTE" ou "RESTAURANTE"
)

data class Product(
    val id: String = "",
    val restaurantId: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0
)

data class OrderItem(
    val productId: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val quantity: Int = 1
)

data class Order(
    val id: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val items: List<OrderItem> = emptyList(),
    val total: Double = 0.0,
    val status: String = "PENDENTE",
    @ServerTimestamp val createdAt: Date? = null
)