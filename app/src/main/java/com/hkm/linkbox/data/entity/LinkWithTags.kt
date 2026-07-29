package com.hkm.linkbox.data.entity

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class LinkWithTags(
    @Embedded val link: LinkEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = LinkTagCrossRef::class,
            parentColumn = "linkId",
            entityColumn = "tagId",
        ),
    )
    val tagEntities: List<TagEntity>,
) {
    val id: Long get() = link.id
    val title: String get() = link.title
}
