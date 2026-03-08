package com.app.facefitar.data.model

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color

data class Filter(
    val id: String,
    val name: String,
    val icon: ImageVector,
    val tint: Color,
    val resId: Int? = null
)
