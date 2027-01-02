/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2025 Alper Ozturk <alper.ozturk@nextcloud.com>
 * SPDX-FileCopyrightText: 2023 Tobias Kaminsky <tobias@kaminsky.me>
 * SPDX-FileCopyrightText: 2023 Nextcloud GmbH
 * SPDX-License-Identifier: AGPL-3.0-or-later OR GPL-2.0-only
 */
package com.owncloud.android.ui.adapter

import android.content.Context
import android.graphics.drawable.LayerDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.nextcloud.android.common.ui.theme.utils.ColorRole
import com.nextcloud.utils.HumanReadableFormatter
import com.nextcloud.utils.extensions.normalizedPath
import com.nextcloud.utils.extensions.quotaState
import com.owncloud.android.R
import com.owncloud.android.databinding.ListItemBinding
import com.owncloud.android.resources.groupfolders.GroupfolderData
import com.owncloud.android.resources.groupfolders.GroupfolderQuota
import com.owncloud.android.ui.adapter.filelist.item.FileItemViewHolder
import com.owncloud.android.ui.interfaces.GroupfolderListInterface
import com.owncloud.android.utils.MimeTypeUtil
import com.owncloud.android.utils.theme.ViewThemeUtils
import java.io.File

class GroupFolderListAdapter(
    val context: Context,
    val viewThemeUtils: ViewThemeUtils,
    private val groupFolderListInterface: GroupfolderListInterface,
    private val isDarkMode: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var list: List<GroupfolderData> = listOf()

    fun setData(result: Map<String, GroupfolderData>) {
        list = result.values.sortedBy { it.mountPoint }
    }

    private fun getFolderIcon(): LayerDrawable? {
        val overlayDrawableId = R.drawable.ic_folder_overlay_account_group
        return MimeTypeUtil.getFolderIcon(isDarkMode, overlayDrawableId, context, viewThemeUtils)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val binding = ListItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        binding.groupfolderQuotaProgress.max = MAX_PROGRESS
        viewThemeUtils.material.colorProgressBar(binding.groupfolderQuotaProgress, ColorRole.PRIMARY)
        return FileItemViewHolder(binding)
    }

    override fun getItemCount(): Int = list.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val groupFolder = list[position]
        val listHolder = holder as FileItemViewHolder

        val path = groupFolder.normalizedPath()
        val file = File(path)

        listHolder.apply {
            filename.text = file.name
            bindQuota(groupFolder)
            binding.fileSeparator.visibility = View.GONE
            binding.lastMod.visibility = View.GONE
            checkbox.visibility = View.GONE
            binding.overflowMenu.visibility = View.GONE
            shared.visibility = View.GONE
            binding.sharedAvatars.visibility = View.GONE
            localFileIndicator.visibility = View.GONE
            favorite.visibility = View.GONE

            val folderIcon = getFolderIcon()
            thumbnail.setImageDrawable(folderIcon)
            itemLayout.setOnClickListener { groupFolderListInterface.onFolderClick(path) }
        }
    }

    private fun FileItemViewHolder.bindQuota(groupFolder: GroupfolderData) {
        val sizeText = groupFolder.size.takeIf { it >= 0 }?.let { HumanReadableFormatter.formatBytes(it) }
        val progress = binding.groupfolderQuotaProgress
        binding.fileSize.visibility = View.VISIBLE

        when (val quota = groupFolder.quotaState()) {
            is GroupfolderQuota.Limited -> {
                binding.fileSize.text = context.getString(
                    R.string.groupfolder_quota,
                    sizeText ?: "",
                    HumanReadableFormatter.formatBytes(quota.limit)
                )
                progress.visibility = View.VISIBLE
                progress.progress = progressOf(groupFolder.size, quota.limit)
            }

            GroupfolderQuota.NoSpace -> {
                binding.fileSize.text = context.getString(R.string.groupfolder_quota_no_space)
                progress.visibility = View.GONE
            }

            GroupfolderQuota.Unlimited -> {
                binding.fileSize.text = context.getString(R.string.groupfolder_quota_unlimited, sizeText ?: "")
                progress.visibility = View.GONE
            }

            GroupfolderQuota.Unknown -> {
                binding.fileSize.text = sizeText
                binding.fileSize.visibility = if (sizeText != null) View.VISIBLE else View.GONE
                progress.visibility = View.GONE
            }
        }
    }

    private fun progressOf(size: Long, limit: Long): Int =
        ((size.coerceAtLeast(0).toDouble() / limit) * MAX_PROGRESS).toInt().coerceIn(0, MAX_PROGRESS)

    companion object {
        private const val MAX_PROGRESS = 100
    }
}
