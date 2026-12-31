package com.kulzos.android.data.remote

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

internal fun JsonObject.flexString(key: String): String? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    val primitive = value as? JsonPrimitive ?: return value.toString()
    return primitive.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }
}

internal fun JsonObject.flexInt(key: String, default: Int = 0): Int {
    val value = this[key] ?: return default
    if (value is JsonNull) return default
    val primitive = value as? JsonPrimitive ?: return default
    primitive.intOrNull?.let { return it }
    primitive.longOrNull?.let { return it.toInt() }
    primitive.doubleOrNull?.let { return it.toInt() }
    val text = primitive.contentOrNull?.trim().orEmpty()
    if (text.isEmpty() || text == "null") return default
    return text.toIntOrNull() ?: text.toDoubleOrNull()?.toInt() ?: default
}

internal fun JsonObject.flexLong(key: String): Long? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    val primitive = value as? JsonPrimitive ?: return null
    primitive.longOrNull?.let { return it }
    primitive.intOrNull?.let { return it.toLong() }
    val text = primitive.contentOrNull?.trim().orEmpty()
    if (text.isEmpty() || text == "null" || text == "0") return if (text == "0") 0L else null
    return text.toLongOrNull()
}

internal fun JsonObject.flexBool(key: String): Boolean {
    val value = this[key] ?: return false
    val primitive = value as? JsonPrimitive ?: return false
    primitive.booleanOrNull?.let { return it }
    return primitive.contentOrNull == "1" || primitive.contentOrNull.equals("true", true)
}

internal fun JsonElement.asObjectList(): List<JsonObject> {
    val array = this as? JsonArray ?: return emptyList()
    return array.mapNotNull { it as? JsonObject }
}
