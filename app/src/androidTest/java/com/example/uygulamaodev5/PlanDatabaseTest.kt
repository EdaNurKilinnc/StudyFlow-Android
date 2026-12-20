package com.example.uygulamaodev5

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.uygulamaodev5.data.CourseEntity
import com.example.uygulamaodev5.data.NoteEntity
import com.example.uygulamaodev5.data.StudyFlowDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlanDatabaseTest {
    @Test
    fun noteTaskAndCourseCrudAreScopedToOwner() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, StudyFlowDatabase::class.java).build()
        try {
            val dao = database.planDao()
            val owner = "test-owner"
            val other = "other-owner"
            dao.addNote(NoteEntity(owner = owner, title = "Note", content = "Content", date = "Today", done = false, type = "not"))
            dao.addNote(NoteEntity(owner = owner, title = "Task", content = "Content", date = "Today", done = false, type = "gorev"))
            dao.addNote(NoteEntity(owner = other, title = "Private", content = "", date = "Today", done = false, type = "not"))
            val notes = dao.notes(owner).first()
            assertEquals(2, notes.size)
            val task = notes.first { it.title == "Task" }
            dao.completeNote(owner, task.id, true)
            dao.editNote(owner, task.id, "Updated task", "New content")
            val updated = dao.notes(owner).first().first { it.id == task.id }
            assertTrue(updated.done)
            assertEquals("Updated task", updated.title)
            dao.deleteNote(other, task.id)
            assertEquals(2, dao.notes(owner).first().size)
            dao.deleteNote(owner, task.id)
            assertEquals(1, dao.notes(owner).first().size)
            assertEquals(1, dao.notes(other).first().size)

            dao.addCourse(CourseEntity(owner = owner, name = "Math", day = "Monday", time = "10:00", classroom = "A"))
            val course = dao.courses(owner).first().single()
            dao.editCourse(owner, course.id, "Physics", "Tuesday", "11:00", "B")
            assertEquals("Physics", dao.courses(owner).first().single().name)
            dao.deleteCourse(other, course.id)
            assertEquals(1, dao.courses(owner).first().size)
            dao.deleteCourse(owner, course.id)
            assertTrue(dao.courses(owner).first().isEmpty())
        } finally {
            database.close()
        }
    }
}