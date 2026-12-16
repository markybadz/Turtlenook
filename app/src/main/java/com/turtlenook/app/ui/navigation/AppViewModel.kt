package com.turtlenook.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.turtlenook.app.AppContainer
import com.turtlenook.app.data.db.ChildProfileEntity
import com.turtlenook.app.data.db.ParentEntity
import com.turtlenook.app.data.db.SensoryPreferenceEntity
import com.turtlenook.app.data.repository.SessionStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface AppState {
    data object Loading : AppState
    data object NeedsOnboarding : AppState
    data class NeedsChild(val parent: ParentEntity) : AppState
    data class Ready(
        val parent: ParentEntity,
        val child: ChildProfileEntity,
        val children: List<ChildProfileEntity>,
        val sensory: SensoryPreferenceEntity,
    ) : AppState
}

/** App-wide state: who the parent is, which child is active, and that child's sensory settings. */
@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(private val container: AppContainer) : ViewModel() {

    val state: StateFlow<AppState> = container.parentRepository.observeParent()
        .flatMapLatest { parent ->
            if (parent == null) {
                flowOf(AppState.NeedsOnboarding)
            } else {
                combine(
                    container.childRepository.observeChildren(parent.id),
                    container.session.activeChildId,
                ) { children, activeId -> children to activeId }
                    .flatMapLatest { (children, activeId) ->
                        if (children.isEmpty()) {
                            flowOf(AppState.NeedsChild(parent))
                        } else {
                            val child = children.firstOrNull { it.id == activeId } ?: children.first()
                            if (child.id != activeId) container.session.setActiveChild(child.id)
                            container.childRepository.observeSensory(child.id).map { sensory ->
                                AppState.Ready(parent, child, children, sensory ?: SensoryPreferenceEntity(childId = child.id))
                            }
                        }
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppState.Loading)

    fun selectChild(childId: Long) = container.session.setActiveChild(childId)

    val noChild = SessionStore.NO_CHILD
}
