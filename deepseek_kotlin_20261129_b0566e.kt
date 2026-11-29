package com.piclock.data

enum class DialMode { Classic, UnitCircle }

data class PiSettings(
    val dialMode: DialMode = DialMode.Classic,
    val digitSliceLength: Int = 6,
)