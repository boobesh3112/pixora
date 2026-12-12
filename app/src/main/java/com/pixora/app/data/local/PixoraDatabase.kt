package com.pixora.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.pixora.app.data.local.dao.CartDao
import com.pixora.app.data.local.dao.CategoryDao
import com.pixora.app.data.local.dao.ProductDao
import com.pixora.app.data.local.dao.ShareHistoryDao
import com.pixora.app.data.local.entity.CartItemEntity
import com.pixora.app.data.local.entity.CategoryEntity
import com.pixora.app.data.local.entity.ProductEntity
import com.pixora.app.data.local.entity.ShareHistoryEntity

@Database(
    entities = [
        ProductEntity::class,
        CategoryEntity::class,
        CartItemEntity::class,
        ShareHistoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(PixoraTypeConverters::class)
abstract class PixoraDatabase : RoomDatabase() {

    abstract fun productDao(): ProductDao
    abstract fun categoryDao(): CategoryDao
    abstract fun cartDao(): CartDao
    abstract fun shareHistoryDao(): ShareHistoryDao

    companion object {
        private const val DATABASE_NAME = "pixora_catalogue.db"

        @Volatile
        private var instance: PixoraDatabase? = null

        fun getInstance(context: Context): PixoraDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PixoraDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
    }
}
