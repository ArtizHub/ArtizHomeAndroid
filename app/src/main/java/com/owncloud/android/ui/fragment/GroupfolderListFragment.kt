/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2023 Tobias Kaminsky <tobias@kaminsky.me>
 * SPDX-FileCopyrightText: 2023 Nextcloud GmbH
 * SPDX-License-Identifier: AGPL-3.0-or-later OR GPL-2.0-only
 */
package com.owncloud.android.ui.fragment

import android.annotation.SuppressLint
import android.content.Intent
import android.content.Intent.ACTION_VIEW
import android.os.Bundle
import android.os.Handler
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.nextcloud.client.di.Injectable
import com.nextcloud.client.logger.Logger
import com.nextcloud.utils.extensions.normalizeGroupfolderPath
import com.owncloud.android.R
import com.owncloud.android.resources.groupfolders.GetGroupfoldersWithQuotaRemoteOperation
import com.owncloud.android.resources.groupfolders.GroupfolderData
import com.owncloud.android.ui.EmptyRecyclerView
import com.owncloud.android.ui.activity.FileDisplayActivity
import com.owncloud.android.ui.adapter.GroupFolderListAdapter
import com.owncloud.android.ui.interfaces.GroupfolderListInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * A Fragment that lists groupfolders
 */
class GroupfolderListFragment :
    OCFileListFragment(),
    Injectable,
    GroupfolderListInterface {

    private lateinit var groupFolderAdapter: GroupFolderListAdapter
    private var loadJob: Job? = null

    @Inject
    lateinit var logger: Logger

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isSearchFragment = true
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        currentSearchType = SearchType.GROUPFOLDER
        menuItemAddRemoveValue = MenuItemAddRemove.REMOVE_GRID_AND_SORT
        requireActivity().invalidateOptionsMenu()

        search()
    }

    public override fun setAdapter(args: Bundle?) {
        groupFolderAdapter =
            GroupFolderListAdapter(requireContext(), viewThemeUtils, this, preferences.isDarkModeEnabled)
        setRecyclerViewAdapter(groupFolderAdapter)

        val layoutManager = LinearLayoutManager(context)
        recyclerView?.layoutManager = layoutManager
        (recyclerView as EmptyRecyclerView).setHasFooter(false)
    }

    private fun search() {
        val context = context ?: return
        val user = accountManager.user

        loadJob?.cancel()
        loadJob = viewLifecycleOwner.lifecycleScope.launch {
            setEmptyListMessage(EmptyListState.LOADING)
            setLoading(true)

            val result = withContext(Dispatchers.IO) {
                GroupfoldersLoadResult.from(
                    GetGroupfoldersWithQuotaRemoteOperation().executeNextcloudClient(user, context)
                )
            }

            if (!isAdded || view == null) return@launch
            showResult(result)
        }
    }

    private fun showResult(result: GroupfoldersLoadResult) {
        when (result) {
            is GroupfoldersLoadResult.Success -> setData(result.groupfolders)

            GroupfoldersLoadResult.Empty -> setEmptyListMessage(SearchType.GROUPFOLDER)

            GroupfoldersLoadResult.Error -> {
                logger.e(TAG, "Failed to load groupfolders")
                setEmptyListMessage(EmptyListState.ERROR)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Handler().post {
            if (activity is FileDisplayActivity) {
                val fileDisplayActivity = activity as FileDisplayActivity
                fileDisplayActivity.setActionBarTitle(
                    getString(R.string.drawer_item_groupfolders)
                )
                fileDisplayActivity.setMainFabVisible(false)
            }
        }
    }

    override fun onRefresh() {
        search()
    }

    @SuppressLint("NotifyDataSetChanged")
    fun setData(result: Map<String, GroupfolderData>) {
        groupFolderAdapter.setData(result)
        groupFolderAdapter.notifyDataSetChanged()
        setLoading(false)
    }

    override fun onFolderClick(path: String) {
        Intent(
            context,
            FileDisplayActivity::class.java
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            action = ACTION_VIEW
            putExtra(FileDisplayActivity.KEY_FILE_PATH, normalizeGroupfolderPath(path))
            startActivity(this)
        }
    }

    companion object {
        private const val TAG = "GroupfolderListFragment"
    }
}
