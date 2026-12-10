package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    AdminAccountEntity::class,
    CustomerEntity::class,
    ProductEntity::class,
    CartItemEntity::class,
    OrderEntity::class,
    OrderItemEntity::class,
    StoreSettingsEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun adminDao(): AdminDao
  abstract fun customerDao(): CustomerDao
  abstract fun productDao(): ProductDao
  abstract fun cartDao(): CartDao
  abstract fun orderDao(): OrderDao
  abstract fun settingsDao(): SettingsDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE orders ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'COD'")
          db.execSQL("ALTER TABLE orders ADD COLUMN paymentStatus TEXT NOT NULL DEFAULT 'PENDING'")
          db.execSQL("ALTER TABLE orders ADD COLUMN paymentReference TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE orders ADD COLUMN paymentVerifiedAt INTEGER")
          db.execSQL("ALTER TABLE store_settings ADD COLUMN upiId TEXT NOT NULL DEFAULT ''")
          db.execSQL(
            "ALTER TABLE store_settings ADD COLUMN upiPayeeName TEXT NOT NULL DEFAULT 'Ghorer Bazar'"
          )
          db.execSQL("ALTER TABLE store_settings ADD COLUMN qrCodeImagePath TEXT NOT NULL DEFAULT ''")
        }
      }

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "ghorer_bazar_db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
