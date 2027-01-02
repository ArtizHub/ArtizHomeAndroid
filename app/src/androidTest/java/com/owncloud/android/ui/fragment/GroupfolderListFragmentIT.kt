/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2025 Alper Ozturk <alper.ozturk@nextcloud.com>
 * SPDX-FileCopyrightText: 2023 Tobias Kaminsky <tobias@kaminsky.me>
 * SPDX-FileCopyrightText: 2023 Nextcloud GmbH
 * SPDX-License-Identifier: AGPL-3.0-or-later OR GPL-2.0-only
 */
package com.owncloud.android.ui.fragment

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import androidx.test.core.app.launchActivity
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import com.nextcloud.test.TestActivity
import com.owncloud.android.AbstractIT
import com.owncloud.android.R
import com.owncloud.android.resources.groupfolders.GroupfolderData
import com.owncloud.android.utils.ScreenshotTest
import org.junit.Assert.assertFalse
import org.junit.Test

class GroupfolderListFragmentIT : AbstractIT() {
    private val testClassName = "com.owncloud.android.ui.fragment.GroupfolderListFragmentIT"

    @Test
    @ScreenshotTest
    fun showGroupfolder() {
        launchActivity<TestActivity>().use { scenario ->
            var activity: TestActivity? = null
            scenario.onActivity { testActivity ->
                activity = testActivity
                val sut = GroupfolderListFragment()
                activity.addFragment(sut)
                activity.supportFragmentManager.executePendingTransactions()

                sut.setAdapter(null)
                sut.setData(
                    mapOf(
                        "2" to GroupfolderData(2L, "/subfolder/group", MEGABYTE * 256, GIGABYTE)
                    )
                )
            }

            val screenShotName = createName(testClassName + "_" + "showGroupfolder", "")
            onView(isRoot()).check(matches(isDisplayed()))
            screenshotViaName(activity, screenShotName)
        }
    }

    @Test
    @ScreenshotTest
    fun showGroupfolders() {
        launchActivity<TestActivity>().use { scenario ->
            var activity: TestActivity? = null
            scenario.onActivity { testActivity ->
                activity = testActivity
                val sut = GroupfolderListFragment()
                activity.addFragment(sut)
                activity.supportFragmentManager.executePendingTransactions()
                sut.setAdapter(null)
                sut.setData(
                    mapOf(
                        "1" to GroupfolderData(1L, "/test/", MEGABYTE * 694, GIGABYTE * 10),
                        "2" to GroupfolderData(2L, "/subfolder/group", MEGABYTE * 512, 0L)
                    )
                )
            }

            val screenShotName = createName(testClassName + "_" + "showGroupfolders", "")
            onView(isRoot()).check(matches(isDisplayed()))
            screenshotViaName(activity, screenShotName)
        }
    }

    @Test
    fun refreshDoesNotDelegateToActivityListener() {
        launchActivity<TestActivity>().use { scenario ->
            scenario.onActivity { testActivity ->
                val sut = GroupfolderListFragment()
                testActivity.addFragment(sut)
                testActivity.supportFragmentManager.executePendingTransactions()

                sut.onRefresh()
            }
        }
    }

    @Test
    fun setDataStopsRefreshingIndicator() {
        launchActivity<TestActivity>().use { scenario ->
            scenario.onActivity { testActivity ->
                val sut = GroupfolderListFragment()
                testActivity.addFragment(sut)
                testActivity.supportFragmentManager.executePendingTransactions()
                sut.setAdapter(null)

                sut.setLoading(true)
                sut.setData(emptyMap())

                val swipeRefreshLayout = sut.requireView()
                    .findViewById<SwipeRefreshLayout>(R.id.swipe_containing_list)
                assertFalse(swipeRefreshLayout.isRefreshing)
            }
        }
    }

    companion object {
        private const val KILOBYTE = 1024L
        private const val MEGABYTE = KILOBYTE * 1024
        private const val GIGABYTE = MEGABYTE * 1024
    }
}
