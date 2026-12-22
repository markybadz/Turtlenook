package com.turtlenook.app

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.turtlenook.app.data.db.AppDatabase
import com.turtlenook.app.data.repository.ActivityRepository
import com.turtlenook.app.data.repository.ChildRepository
import com.turtlenook.app.data.repository.Outcome
import com.turtlenook.app.data.repository.ParentRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on a device/emulator against an in-memory database. */
@RunWith(AndroidJUnit4::class)
class PlanDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var parents: ParentRepository
    private lateinit var children: ChildRepository
    private lateinit var activities: ActivityRepository

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
        activities = ActivityRepository(db)
        parents = ParentRepository(db)
        children = ChildRepository(db, activities)
    }

    @After fun tearDown() = db.close()

    @Test fun newChildGetsStarterPlanAndSensoryDefaults() = runBlocking {
        val parentId = (parents.register("Ana", "2580") as Outcome.Ok).value
        val childId = (children.createChild(parentId, "Mia", "7", "🐢", "Bunny") as Outcome.Ok).value

        val plan = activities.observePlan(childId).first()
        assertTrue(plan.isNotEmpty())
        assertTrue(plan.any { it.enabled })
        assertEquals(true, children.getSensory(childId).soundsEnabled) // sound choices shown by default; nothing plays until tapped
    }

    @Test fun customActivityIsFirstAndEnabled() = runBlocking {
        val parentId = (parents.register("Ana", "2580") as Outcome.Ok).value
        val childId = (children.createChild(parentId, "Mia", "", "🐢", "") as Outcome.Ok).value
        activities.createCustom(parentId, childId, "Fish tank", "Watch the fish.", "🐾", "VISUAL")

        val first = activities.observePlan(childId).first().first()
        assertEquals("Fish tank", first.activity.title)
        assertTrue(first.enabled)
    }

    @Test fun deletingChildRemovesTheirData() = runBlocking {
        val parentId = (parents.register("Ana", "2580") as Outcome.Ok).value
        val childId = (children.createChild(parentId, "Mia", "", "🐢", "") as Outcome.Ok).value
        children.deleteChild(parentId, childId)
        assertNull(children.getChild(parentId, childId))
        assertTrue(activities.observePlan(childId).first().isEmpty())
    }

    @Test fun pinIsVerifiedNotStored() = runBlocking {
        parents.register("Ana", "2580")
        assertTrue(parents.verifyPin("2580"))
        assertEquals(false, parents.verifyPin("0000"))
        assertEquals(false, parents.getParent()!!.pinHash.contains("2580"))
    }
}
