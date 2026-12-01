package com.example.engine

import com.example.data.model.ProjectState
import com.example.data.model.RenderState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object RenderProgressBus {
    private val _renderState = MutableStateFlow<RenderState>(RenderState.Idle)
    val renderState: StateFlow<RenderState> = _renderState.asStateFlow()

    @Volatile
    var pendingProject: ProjectState? = null

    fun updateState(state: RenderState) {
        _renderState.value = state
    }

    fun reset() {
        _renderState.value = RenderState.Idle
    }
}
