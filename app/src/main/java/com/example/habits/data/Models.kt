package com.example.habits.data

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String,
    val category: String,
    val targetPerDay: Int = 1,      // مثال: 8 أكواب مياه
    val unit: String = "مرة",
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val isDefault: Boolean = false
)

// epochDay = رقم اليوم، عشان نتجنب مشاكل التوقيت
@Entity(tableName = "logs", primaryKeys = ["habitId", "epochDay"])
data class HabitLog(val habitId: Long, val epochDay: Long, val count: Int)

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY id") fun observeHabits(): Flow<List<Habit>>
    @Query("SELECT * FROM logs") fun observeLogs(): Flow<List<HabitLog>>
    @Query("SELECT count FROM logs WHERE habitId=:id AND epochDay=:day")
    suspend fun getCount(id: Long, day: Long): Int?
    @Insert suspend fun insertHabit(h: Habit): Long
    @Insert suspend fun insertAll(h: List<Habit>)
    @Delete suspend fun deleteHabit(h: Habit)
    @Query("DELETE FROM logs WHERE habitId=:id") suspend fun deleteLogs(id: Long)
    @Upsert suspend fun upsertLog(l: HabitLog)
}

@Database(entities = [Habit::class, HabitLog::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): HabitDao

    companion object {
        @Volatile private var inst: AppDb? = null
        fun get(ctx: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(ctx.applicationContext, AppDb::class.java, "habits.db")
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        @OptIn(kotlinx.coroutines.DelicateCoroutinesApi::class)
                        GlobalScope.launch(Dispatchers.IO) { inst?.dao()?.insertAll(DefaultHabits.list) }
                    }
                }).build().also { inst = it }
        }
    }
}

object DefaultHabits {
    val list = listOf(
        Habit(name = "شرب الماء", emoji = "💧", category = "التغذية", targetPerDay = 8, unit = "كوب", isDefault = true),
        Habit(name = "المشي", emoji = "🚶", category = "اللياقة", targetPerDay = 30, unit = "دقيقة", isDefault = true),
        Habit(name = "تمارين رياضية", emoji = "🏋️", category = "اللياقة", isDefault = true),
        Habit(name = "النوم 7-8 ساعات", emoji = "😴", category = "النوم", isDefault = true),
        Habit(name = "النوم بدري", emoji = "🌙", category = "النوم", isDefault = true),
        Habit(name = "أكل فواكه وخضار", emoji = "🥗", category = "التغذية", targetPerDay = 5, unit = "حصة", isDefault = true),
        Habit(name = "تقليل السكر", emoji = "🚫🍬", category = "التغذية", isDefault = true),
        Habit(name = "الفطار الصحي", emoji = "🍳", category = "التغذية", isDefault = true),
        Habit(name = "تأمل / تنفس عميق", emoji = "🧘", category = "الصحة النفسية", targetPerDay = 10, unit = "دقيقة", isDefault = true),
        Habit(name = "قراءة", emoji = "📚", category = "تطوير الذات", targetPerDay = 20, unit = "دقيقة", isDefault = true),
        Habit(name = "تقليل وقت الشاشة", emoji = "📵", category = "الصحة النفسية", isDefault = true),
        Habit(name = "تمدد / إطالة", emoji = "🤸", category = "اللياقة", targetPerDay = 10, unit = "دقيقة", isDefault = true),
        Habit(name = "التعرض للشمس", emoji = "☀️", category = "الصحة", targetPerDay = 15, unit = "دقيقة", isDefault = true),
        Habit(name = "الأذكار", emoji = "🤲", category = "روحانيات", isDefault = true)
    )
}
