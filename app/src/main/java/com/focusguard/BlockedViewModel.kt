package com.focusguard

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusguard.core.domain.model.BlockReason
import com.focusguard.core.domain.repository.UsageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BlockedViewModel
    @Inject
    constructor(
        private val usageRepository: UsageRepository,
    ) : ViewModel() {
        /** The block this screen last initialised for — see [initialize]. */
        private var initializedFor: Pair<String, BlockReason>? = null

        /**
         * Records the blocked attempt. Runs once per block, so recomposition and rotation don't
         * count it again.
         */
        fun initialize(
            packageName: String,
            reason: BlockReason,
        ) {
            val key = packageName to reason
            if (initializedFor == key) return
            initializedFor = key
            viewModelScope.launch {
                runCatching { usageRepository.recordBlockedAttempt(packageName) }
                    .onFailure { e -> Log.e(TAG, "Failed to record the blocked attempt", e) }
            }
        }

        private companion object {
            const val TAG = "BlockedViewModel"
        }
    }
