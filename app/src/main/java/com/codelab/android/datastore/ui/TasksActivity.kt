/*
 * Copyright 2020 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.codelab.android.datastore.ui

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DividerItemDecoration
import com.codelab.android.datastore.data.SortOrder
import com.codelab.android.datastore.data.TasksRepository
import com.codelab.android.datastore.data.UserPreferencesRepository
import com.codelab.android.datastore.databinding.ActivityTasksBinding

class TasksActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTasksBinding
    private val adapter = TasksAdapter()

    private lateinit var viewModel: TasksViewModel
    private var isUpdatingUi = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTasksBinding.inflate(layoutInflater)
        val view = binding.root
        setContentView(view)

        applySystemBarAndCutoutInsets()

        viewModel = ViewModelProvider(
            this,
            TasksViewModelFactory(TasksRepository, UserPreferencesRepository.getInstance(this))
        )[TasksViewModel::class.java]

        if (savedInstanceState != null) {
            viewModel.showCompletedTasks(
                savedInstanceState.getBoolean(KEY_SHOW_COMPLETED, false)
            )
        }

        setupRecyclerView()
        setupFilterListeners(viewModel)
        setupSort()

        viewModel.tasksUiModel.observe(this) { tasksUiModel ->
            adapter.submitList(tasksUiModel.tasks)
            isUpdatingUi = true
            try {
                updateSort(tasksUiModel.sortOrder)
                if (binding.showCompletedSwitch.isChecked != tasksUiModel.showCompleted) {
                    binding.showCompletedSwitch.isChecked = tasksUiModel.showCompleted
                }
            } finally {
                isUpdatingUi = false
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_SHOW_COMPLETED, binding.showCompletedSwitch.isChecked)
    }

    private fun applySystemBarAndCutoutInsets() {
        val isNightMode = (resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, window.decorView)?.apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = !isNightMode
        }

        val actionBarContainer =
            findViewById<View>(androidx.appcompat.R.id.action_bar_container)
        val actionBarInitialTop = actionBarContainer?.paddingTop ?: 0
        val actionBarInitialLeft = actionBarContainer?.paddingLeft ?: 0
        val actionBarInitialRight = actionBarContainer?.paddingRight ?: 0

        val sortInitialBottom = binding.sort.paddingBottom
        val rootInitialLeft = binding.root.paddingLeft
        val rootInitialRight = binding.root.paddingRight
        val rootInitialTop = binding.root.paddingTop

        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { _, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            if (actionBarContainer != null) {
                actionBarContainer.updatePadding(
                    left = actionBarInitialLeft + insets.left,
                    top = actionBarInitialTop + insets.top,
                    right = actionBarInitialRight + insets.right
                )
            } else {
                binding.root.updatePadding(top = rootInitialTop + insets.top)
            }

            binding.root.updatePadding(
                left = rootInitialLeft + insets.left,
                right = rootInitialRight + insets.right
            )
            binding.sort.updatePadding(
                bottom = sortInitialBottom + insets.bottom
            )
            windowInsets
        }
        ViewCompat.requestApplyInsets(window.decorView)
    }

    private fun setupFilterListeners(viewModel: TasksViewModel) {
        binding.showCompletedSwitch.setOnCheckedChangeListener { _, checked ->
            if (!isUpdatingUi) {
                viewModel.showCompletedTasks(checked)
            }
        }
    }

    private fun setupRecyclerView() {
        // add dividers between RecyclerView's row items
        val decoration = DividerItemDecoration(this, DividerItemDecoration.VERTICAL)
        binding.list.addItemDecoration(decoration)

        binding.list.adapter = adapter
    }

    private fun setupSort() {
        binding.sortDeadline.setOnCheckedChangeListener { _, checked ->
            if (!isUpdatingUi) {
                viewModel.enableSortByDeadline(checked)
            }
        }
        binding.sortPriority.setOnCheckedChangeListener { _, checked ->
            if (!isUpdatingUi) {
                viewModel.enableSortByPriority(checked)
            }
        }
    }

    private fun updateSort(sortOrder: SortOrder) {
        val sortByDeadline =
            sortOrder == SortOrder.BY_DEADLINE || sortOrder == SortOrder.BY_DEADLINE_AND_PRIORITY
        val sortByPriority =
            sortOrder == SortOrder.BY_PRIORITY || sortOrder == SortOrder.BY_DEADLINE_AND_PRIORITY

        if (binding.sortDeadline.isChecked != sortByDeadline) {
            binding.sortDeadline.isChecked = sortByDeadline
        }
        if (binding.sortPriority.isChecked != sortByPriority) {
            binding.sortPriority.isChecked = sortByPriority
        }
    }

    companion object {
        private const val KEY_SHOW_COMPLETED = "key_show_completed"
    }
}
