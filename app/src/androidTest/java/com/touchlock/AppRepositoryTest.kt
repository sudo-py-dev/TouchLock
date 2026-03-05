package com.touchlock

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.touchlock.data.local.AppDatabase
import com.touchlock.data.local.entity.AppEntry
import com.touchlock.data.local.dao.AppDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var appDao: AppDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        appDao = db.appDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun upsert_and_observe_approved_apps() = runTest {
        val app = AppEntry(packageName = "com.example.app", appName = "Example", isApproved = true)
        appDao.upsert(app)

        val approved = appDao.observeApproved().first()
        assertEquals(1, approved.size)
        assertEquals("com.example.app", approved[0].packageName)
    }

    @Test
    fun setApproved_changes_approval_status() = runTest {
        val app = AppEntry(packageName = "com.test.app", appName = "Test App", isApproved = false)
        appDao.upsert(app)

        appDao.setApproved("com.test.app", true)

        val found = appDao.findByPackage("com.test.app")
        assertNotNull(found)
        assertTrue(found!!.isApproved)
    }

    @Test
    fun unapproved_app_not_in_approved_flow() = runTest {
        appDao.upsert(AppEntry(packageName = "com.denied", appName = "Denied", isApproved = false))

        val approved = appDao.observeApproved().first()
        assertTrue(approved.isEmpty())
    }

    @Test
    fun delete_removes_app_from_db() = runTest {
        val app = AppEntry(packageName = "com.remove.me", appName = "Remove Me", isApproved = true)
        appDao.upsert(app)
        appDao.delete(app)

        val found = appDao.findByPackage("com.remove.me")
        assertNull(found)
    }

    @Test
    fun upsert_overwrites_existing_entry() = runTest {
        val original = AppEntry(packageName = "com.update.me", appName = "Old Name", isApproved = false)
        val updated  = original.copy(appName = "New Name", isApproved = true)
        appDao.upsert(original)
        appDao.upsert(updated)

        val found = appDao.findByPackage("com.update.me")
        assertEquals("New Name", found?.appName)
        assertTrue(found?.isApproved == true)
    }

    @Test
    fun approvedCount_reflects_state() = runTest {
        appDao.upsert(AppEntry("com.a", "A", isApproved = true))
        appDao.upsert(AppEntry("com.b", "B", isApproved = true))
        appDao.upsert(AppEntry("com.c", "C", isApproved = false))

        assertEquals(2, appDao.approvedCount())
    }
}
