package com.fini.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fini.domain.model.Category
import com.fini.domain.model.NeedType

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String,
    val colorHex: String,
    val monthlyBudget: Double?,
    val needType: String,
) {
    fun toDomain() = Category(
        id = id,
        name = name,
        icon = icon,
        colorHex = colorHex,
        monthlyBudget = monthlyBudget,
        needType = NeedType.valueOf(needType),
    )

    companion object {
        fun fromDomain(c: Category) = CategoryEntity(
            id = c.id,
            name = c.name,
            icon = c.icon,
            colorHex = c.colorHex,
            monthlyBudget = c.monthlyBudget,
            needType = c.needType.name,
        )
    }
}
