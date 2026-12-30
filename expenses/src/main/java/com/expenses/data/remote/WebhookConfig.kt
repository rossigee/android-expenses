package com.expenses.data.remote

data class WebhookConfig(
    val url: String = "",
    val authHeader: String = "",
    val retryCount: Int = 3
)
