package com.piclock.data

import org.json.JSONObject

object PresetCodec {
    fun encode(s: PiSettings): String =
        JSONObject().put("v", 1)
            .put("dial", s.dialMode.name)
            .put("slice", s.digitSliceLength)
            .toString()

    fun decode(json: String): PiSettings? = try {
        val o = JSONObject(json)
        PiSettings(
            dialMode = DialMode.valueOf(o.getString("dial")),
            digitSliceLength = o.optInt("slice", 6).coerceIn(3, 12),
        )
    } catch (_: Exception) { null }
}