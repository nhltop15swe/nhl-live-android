package se.nhllive.data

import kotlinx.serialization.json.Json

val NhlJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    explicitNulls = false
}
