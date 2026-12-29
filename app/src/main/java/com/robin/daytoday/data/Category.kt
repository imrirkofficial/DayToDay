package com.robin.daytoday.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorArgb: Int,
    val emoji: String = "\u2022",
    val isDefault: Boolean = false
)

/** Seed data used the first time the database is created. */
object DefaultCategories {
    val all: List<Category> = listOf(
        Category(name = "Food", colorArgb = 0xFFEF5350.toInt(), emoji = "\uD83C\uDF5B", isDefault = true),
        Category(name = "Transport", colorArgb = 0xFF42A5F5.toInt(), emoji = "\uD83D\uDE8C", isDefault = true),
        Category(name = "Bills", colorArgb = 0xFFFFA726.toInt(), emoji = "\uD83D\uDCB0", isDefault = true),
        Category(name = "Shopping", colorArgb = 0xFFAB47BC.toInt(), emoji = "\uD83D\uDECD", isDefault = true),
        Category(name = "Health", colorArgb = 0xFF26A69A.toInt(), emoji = "\uD83D\uDC8A", isDefault = true),
        Category(name = "Education", colorArgb = 0xFF7E57C2.toInt(), emoji = "\uD83D\uDCDA", isDefault = true),
        Category(name = "Rent", colorArgb = 0xFF8D6E63.toInt(), emoji = "\uD83C\uDFE0", isDefault = true),
        Category(name = "Other", colorArgb = 0xFF78909C.toInt(), emoji = "\u2022", isDefault = true)
    )
}
