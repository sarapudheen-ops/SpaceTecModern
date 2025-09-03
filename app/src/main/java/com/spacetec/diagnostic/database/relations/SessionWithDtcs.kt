package com.spacetec.diagnostic.database.relations

import androidx.room.Embedded
import androidx.room.Relation
import com.spacetec.diagnostic.database.entities.DiagnosticSessionEntity
import com.spacetec.diagnostic.database.entities.DtcEntity

data class SessionWithDtcs(
    @Embedded val session: DiagnosticSessionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId"
    )
    val dtcs: List<DtcEntity>
)
