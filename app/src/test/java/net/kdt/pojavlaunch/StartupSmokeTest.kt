package net.kdt.pojavlaunch

import android.content.Intent
import android.os.Looper
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
class StartupSmokeTest {
    @Test(timeout = 20000)
    fun testStorageAndLauncherActivityStartWithoutCrash() {
        val storageController = Robolectric.buildActivity(TestStorageActivity::class.java).create().start().resume()
        val storageActivity = storageController.get()
        assert(!storageActivity.isDestroyed)

        val intent = Intent(storageActivity, LauncherActivity::class.java).apply {
            putExtra(LauncherActivity.EXTRA_PLAY_INTRO, true)
        }
        val launcherController = Robolectric.buildActivity(LauncherActivity::class.java, intent).create().start().resume()
        shadowOf(Looper.getMainLooper()).runOneTask()
        val launcherActivity = launcherController.get()
        assert(!launcherActivity.isDestroyed)

        val members = net.kdt.pojavlaunch.aerix.ui.screens.AerixContribution.members
        assert(members.size == 1 && members.first().name == "tiger_god")
        assert(Tools.APP_NAME == "Tiger Launcher")
    }
}
