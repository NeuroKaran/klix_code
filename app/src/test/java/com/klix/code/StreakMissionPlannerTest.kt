package com.klix.code

import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.challenges.ChallengeCatalog
import com.klix.code.data.stats.StreakMissionKind
import com.klix.code.data.stats.StreakMissionPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StreakMissionPlannerTest {

    @Test
    fun `when sandbox is not installed recommends offline game without setup wall`() {
        val mission = StreakMissionPlanner.selectMission(
            streakCount = 0,
            dayOfYear = 10,
            isSandboxInstalled = false,
            isPythonInstalled = false,
            workspaceRunnableFile = File("main.py"),
            unsolvedChallenges = ChallengeCatalog.dailyChallenges
        )

        assertEquals(StreakMissionKind.PLAY_GAME, mission.kind)
        assertEquals(ArenaGameType.SCHULTE_TABLE, mission.arenaGameType)
        assertEquals(3, mission.schulteGridSize)
        assertTrue(mission.promptLine.contains("60s focus game"))
        assertEquals("PLAY 60S FOCUS", mission.ctaLabel)
    }

    @Test
    fun `when open tab is runnable code prioritizes running that file`() {
        val mission = StreakMissionPlanner.selectMission(
            streakCount = 4,
            dayOfYear = 11,
            isSandboxInstalled = true,
            isPythonInstalled = true,
            openFileName = "hello.py",
            openFilePath = "/workspaces/default/hello.py",
            openFileChallenge = null,
            isOpenFileRunnable = true,
            unsolvedChallenges = ChallengeCatalog.dailyChallenges
        )

        assertEquals(StreakMissionKind.RUN_CODE, mission.kind)
        assertEquals("hello.py", mission.targetFileName)
        assertEquals("RUN HELLO.PY", mission.ctaLabel)
        assertTrue(mission.promptLine.contains("save today's streak"))
    }

    @Test
    fun `when open tab is a daily challenge prioritizes finishing that challenge`() {
        val twoSum = ChallengeCatalog.findById("two_sum_on")!!
        val mission = StreakMissionPlanner.selectMission(
            streakCount = 2,
            dayOfYear = 12,
            isSandboxInstalled = true,
            isPythonInstalled = true,
            openFileName = twoSum.fileName,
            openFilePath = "/workspaces/default/challenges/two_sum.py",
            openFileChallenge = twoSum,
            isOpenFileRunnable = true,
            unsolvedChallenges = ChallengeCatalog.dailyChallenges
        )

        assertEquals(StreakMissionKind.COMPLETE_CHALLENGE, mission.kind)
        assertEquals("two_sum_on", mission.challengeId)
        assertEquals("CONTINUE TWO-SUM", mission.ctaLabel)
    }

    @Test
    fun `rotates single mission across challenge game and code run when all ready`() {
        val sampleFile = File("/workspaces/default/app.py")
        val seenKinds = mutableSetOf<StreakMissionKind>()

        for (day in 0..5) {
            val mission = StreakMissionPlanner.selectMission(
                streakCount = 1,
                dayOfYear = day,
                isSandboxInstalled = true,
                isPythonInstalled = true,
                workspaceRunnableFile = sampleFile,
                unsolvedChallenges = ChallengeCatalog.dailyChallenges
            )
            seenKinds.add(mission.kind)
        }

        assertEquals(
            setOf(
                StreakMissionKind.COMPLETE_CHALLENGE,
                StreakMissionKind.PLAY_GAME,
                StreakMissionKind.RUN_CODE
            ),
            seenKinds
        )
    }

    @Test
    fun `findRunnableWorkspaceFile ignores internal folders and picks installed runnable file`() {
        val root = File(System.getProperty("java.io.tmpdir"), "klix_planner_test_${System.nanoTime()}").apply {
            mkdirs()
        }
        try {
            File(root, "README.md").writeText("# docs")
            File(root, ".hidden.py").writeText("print(1)")
            File(root, "challenges").apply { mkdirs() }.let {
                File(it, "two_sum.py").writeText("print(2)")
            }
            File(root, ".klix").apply { mkdirs() }.let {
                File(it, "meta.py").writeText("print(3)")
            }

            // No runnable user files yet
            assertNull(StreakMissionPlanner.findRunnableWorkspaceFile(root) { true })

            // Create a C++ file when cpp is NOT installed, and an older Python file when python3 IS installed
            val pyFile = File(root, "solve.py").apply {
                writeText("print('hi')")
                setLastModified(1_000_000L)
            }
            File(root, "fast.cpp").apply {
                writeText("int main(){return 0;}")
                setLastModified(2_000_000L)
            }

            val picked = StreakMissionPlanner.findRunnableWorkspaceFile(root) { tool -> tool == "python3" }
            assertNotNull(picked)
            assertEquals(pyFile.name, picked?.name)
        } finally {
            root.deleteRecursively()
        }
    }
}

