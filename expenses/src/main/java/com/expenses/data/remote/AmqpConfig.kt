package com.expenses.data.remote

data class AmqpConfig(
    val host: String = "localhost",
    val port: Int = 5672,
    val username: String = "guest",
    val password: String = "guest",
    val virtualHost: String = "/",
    val exchange: String = "expenses",
    val routingKey: String = "expense.created",
    val queueName: String = "expense_queue",
    val connectionTimeoutMs: Int = 10000,
    val requestedHeartbeat: Int = 60,
    val useSsl: Boolean = false
)
