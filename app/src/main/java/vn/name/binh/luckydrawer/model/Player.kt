package vn.name.binh.luckydrawer.model

import androidx.compose.ui.graphics.Color

data class Player(
    val id: Int,
    val name: String,
    val color: Color = Color.Unspecified
)
