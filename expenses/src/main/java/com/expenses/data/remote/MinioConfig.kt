package com.expenses.data.remote

data class MinioConfig(
    val endpoint: String,
    val region: String,
    val bucket: String,
    val accessKey: String,
    val secretKey: String,
    val useSsl: Boolean
)
