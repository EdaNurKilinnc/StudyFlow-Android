package com.example.uygulamaodev5.data

import android.content.Context
import androidx.room.*
import com.example.uygulamaodev5.Ders
import com.example.uygulamaodev5.DersNotu
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

@Entity(tableName = "notes", indices = [Index("owner")])
data class NoteEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val owner: String,
    val title: String, val content: String, val date: String, val done: Boolean, val type: String)

@Entity(tableName = "courses", indices = [Index("owner")])
data class CourseEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val owner: String,
    val name: String, val day: String, val time: String, val classroom: String)

@Entity(tableName = "legacy_imports")
data class LegacyImport(@PrimaryKey val owner: String)

@Dao
interface PlanDao {
    @Query("SELECT * FROM notes WHERE owner = :owner ORDER BY id DESC")
    fun notes(owner: String): Flow<List<NoteEntity>>
    @Query("SELECT * FROM courses WHERE owner = :owner ORDER BY id ASC")
    fun courses(owner: String): Flow<List<CourseEntity>>
    @Insert suspend fun addNote(note: NoteEntity)
    @Insert suspend fun addCourse(course: CourseEntity)
    @Query("UPDATE notes SET title=:title, content=:content WHERE owner=:owner AND id=:id")
    suspend fun editNote(owner: String, id: Long, title: String, content: String)
    @Query("UPDATE notes SET done=:done WHERE owner=:owner AND id=:id")
    suspend fun completeNote(owner: String, id: Long, done: Boolean)
    @Query("DELETE FROM notes WHERE owner=:owner AND id=:id")
    suspend fun deleteNote(owner: String, id: Long)
    @Query("UPDATE courses SET name=:name, day=:day, time=:time, classroom=:classroom WHERE owner=:owner AND id=:id")
    suspend fun editCourse(owner: String, id: Long, name: String, day: String, time: String, classroom: String)
    @Query("DELETE FROM courses WHERE owner=:owner AND id=:id")
    suspend fun deleteCourse(owner: String, id: Long)
    @Query("SELECT EXISTS(SELECT 1 FROM legacy_imports WHERE owner=:owner)")
    suspend fun imported(owner: String): Boolean
    @Insert suspend fun markImported(record: LegacyImport)
}

@Database(entities = [NoteEntity::class, CourseEntity::class, LegacyImport::class], version = 1, exportSchema = false)
abstract class StudyFlowDatabase : RoomDatabase() {
    abstract fun planDao(): PlanDao
    companion object {
        @Volatile private var instance: StudyFlowDatabase? = null
        fun get(context: Context): StudyFlowDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, StudyFlowDatabase::class.java, "studyflow.db")
                .build().also { instance = it }
        }
    }
}

class PlanRepository(private val context: Context, private val owner: String) {
    private val database = StudyFlowDatabase.get(context)
    private val dao = database.planDao()
    val notes = dao.notes(owner).map { list -> list.map { DersNotu(it.title, it.content, it.date, it.done, it.type, it.id) } }
    val courses = dao.courses(owner).map { list -> list.map { Ders(it.name, it.day, it.time, it.classroom, it.id) } }

    // The marker and inserts share one transaction: retrying after an interruption cannot duplicate data.
    suspend fun migrateLegacy() = database.withTransaction {
        if (dao.imported(owner)) return@withTransaction
        val old = context.getSharedPreferences("plan_$owner", Context.MODE_PRIVATE)
        val notes = JSONArray(old.getString("notlar", "[]") ?: "[]")
        for (i in notes.length() - 1 downTo 0) {
            val n = notes.getJSONObject(i)
            dao.addNote(NoteEntity(owner = owner, title = n.getString("baslik"), content = n.getString("icerik"),
                date = n.getString("tarih"), done = n.optBoolean("tamamlandi"), type = n.optString("tur", "eski")))
        }
        val courses = JSONArray(old.getString("dersler", "[]") ?: "[]")
        for (i in 0 until courses.length()) {
            val c = courses.getJSONObject(i)
            dao.addCourse(CourseEntity(owner = owner, name = c.getString("ad"), day = c.getString("gun"),
                time = c.getString("saat"), classroom = c.getString("sinif")))
        }
        dao.markImported(LegacyImport(owner))
    }

    suspend fun addNote(n: DersNotu) = dao.addNote(NoteEntity(owner = owner, title = n.baslik,
        content = n.icerik, date = n.tarih, done = n.tamamlandi, type = n.tur))
    suspend fun editNote(id: Long, title: String, content: String) = dao.editNote(owner, id, title, content)
    suspend fun completeNote(id: Long, done: Boolean) = dao.completeNote(owner, id, done)
    suspend fun deleteNote(id: Long) = dao.deleteNote(owner, id)
    suspend fun addCourse(c: Ders) = dao.addCourse(CourseEntity(owner = owner, name = c.dersAdi,
        day = c.gun, time = c.saat, classroom = c.sinif))
    suspend fun editCourse(id: Long, c: Ders) = dao.editCourse(owner, id, c.dersAdi, c.gun, c.saat, c.sinif)
    suspend fun deleteCourse(id: Long) = dao.deleteCourse(owner, id)
}

