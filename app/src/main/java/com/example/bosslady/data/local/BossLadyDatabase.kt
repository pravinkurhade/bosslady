package com.example.bosslady.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.bosslady.domain.DiscountKind
import com.example.bosslady.domain.PaymentMode

class EnumConverters {
    @TypeConverter
    fun fromDiscount(kind: DiscountKind): String = kind.name

    @TypeConverter
    fun toDiscount(value: String): DiscountKind = DiscountKind.valueOf(value)

    @TypeConverter
    fun fromPayment(mode: PaymentMode): String = mode.name

    @TypeConverter
    fun toPayment(value: String): PaymentMode = PaymentMode.valueOf(value)
}

@Database(
    entities = [ProductEntity::class, InvoiceEntity::class, InvoiceLineEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(EnumConverters::class)
abstract class BossLadyDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun invoiceDao(): InvoiceDao

    companion object {
        fun create(context: Context): BossLadyDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                BossLadyDatabase::class.java,
                "boss-lady.db",
            ).build()
        }
    }
}
