package com.expenses.data.remote

import com.google.gson.Gson
import com.rabbitmq.client.AMQP
import com.rabbitmq.client.Channel
import com.rabbitmq.client.Connection
import com.rabbitmq.client.ConnectionFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class AmqpClient @Inject constructor(
    private val config: AmqpConfig,
    private val gson: Gson
) {
    private var connection: Connection? = null
    private var channel: Channel? = null

    suspend fun connect(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (connection?.isOpen == true) {
                return@withContext Result.success(Unit)
            }

            val factory = ConnectionFactory().apply {
                host = config.host
                port = config.port
                username = config.username
                password = config.password
                virtualHost = config.virtualHost
                connectionTimeout = config.connectionTimeoutMs
                requestedHeartbeat = config.requestedHeartbeat
                isAutomaticRecoveryEnabled = true
                networkRecoveryInterval = 10000

                if (config.useSsl) {
                    useSslProtocol()
                }
            }

            connection = factory.newConnection()
            val ch = connection?.createChannel()
            channel = ch

            // Declare exchange (idempotent)
            ch?.exchangeDeclare(
                config.exchange,
                "topic",
                true, // durable
                false, // auto-delete
                null
            )

            // Declare the durable queue our messages are meant for and bind it,
            // so expenses are not silently dropped when no consumer was set up.
            ch?.queueDeclare(config.queueName, true, false, false, null)
            ch?.queueBind(config.queueName, config.exchange, config.routingKey)

            // Publisher confirms: basicPublish returns before the broker has
            // safely taken the message unless we wait for an ack.
            ch?.confirmSelect()

            Result.success(Unit)
        } catch (e: Exception) {
            disconnect()
            Result.failure(e)
        }
    }

    suspend fun publishExpense(expense: Any): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Ensure connection
            connect().getOrThrow()

            val messageBody = gson.toJson(expense).toByteArray()

            val ch = channel ?: throw IOException("Channel is not available")
            ch.basicPublish(
                config.exchange,
                config.routingKey,
                AMQP.BasicProperties.Builder()
                    .deliveryMode(2) // persistent
                    .contentType("application/json")
                    .build(),
                messageBody
            )
            if (!ch.waitForConfirms(10_000)) {
                throw IOException("Broker did not confirm the message within 10s")
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun disconnect() = withContext(Dispatchers.IO) {
        try {
            channel?.close()
            connection?.close(5000) // 5 second timeout
        } catch (e: Exception) {
            // Ignore close errors
        } finally {
            channel = null
            connection = null
        }
    }

    fun isConnected(): Boolean {
        return connection?.isOpen == true && channel?.isOpen == true
    }
}
