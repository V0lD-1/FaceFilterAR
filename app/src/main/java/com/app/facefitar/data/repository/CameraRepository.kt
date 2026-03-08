package com.app.facefitar.data.repository

import com.app.facefitar.data.model.Filter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import com.app.facefitar.R

class CameraRepository {

    private val filters = listOf(
        Filter("original", "Original", Icons.Default.Face, Color.Gray),
        Filter("filter_rose_crown", "Rose Crown", Icons.Default.LocalFlorist, Color.Red, R.drawable.filter_rose_crown),
        Filter("filter_dog_ears", "Puppy", Icons.Default.Pets, Color(0xFF8B4513), R.drawable.filter_dog_ears),
        Filter("filter_cat_ears", "Kitty", Icons.Default.Pets, Color.Black, R.drawable.filter_cat_ears),
        Filter("filter_glass_shades", "Shades", Icons.Default.Visibility, Color.Black, R.drawable.filter_glass_shades),
        Filter("filter_sigma_shades", "Sigma", Icons.Default.Visibility, Color.DarkGray, R.drawable.filter_sigma_shades),
        Filter("filter_teeth_mask", "Monster", Icons.Default.MoodBad, Color.Black, R.drawable.filter_teeth_mask),
        Filter("filter_clown_mask", "Clown", Icons.Default.EmojiEmotions, Color.White, R.drawable.filter_clown_mask)
    )

    fun getAvailableFilters(): List<Filter> = filters
}
