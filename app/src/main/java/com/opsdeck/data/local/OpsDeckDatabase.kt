package com.opsdeck.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConnectionEntity::class,
        SupabaseOrganizationEntity::class,
        SupabaseProjectEntity::class,
        RenderOwnerEntity::class,
        RenderServiceEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class OpsDeckDatabase : RoomDatabase() {
    abstract fun dao(): OpsDeckDao
}
