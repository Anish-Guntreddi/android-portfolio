package dev.anish.knowflow.data.db

import androidx.room.Embedded

data class TagWithCount(
    @Embedded val tag: TagEntity,
    val noteCount: Int,
)
