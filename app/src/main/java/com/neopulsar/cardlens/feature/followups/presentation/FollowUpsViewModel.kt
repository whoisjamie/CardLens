package com.neopulsar.cardlens.feature.followups.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.neopulsar.cardlens.core.data.CardLensRepository
import com.neopulsar.cardlens.core.domain.Contact
import com.neopulsar.cardlens.core.domain.FollowUp
import java.time.LocalDate
import java.time.ZoneId

data class FollowUpsUiState(
    val contacts: List<Contact> = emptyList(),
    val followUps: List<FollowUp> = emptyList(),
) {
    // Use one boundary for every section in this state snapshot. A reminder
    // must never occur twice in the LazyColumn with the same item key.
    private val tomorrowStartsAt = LocalDate.now().plusDays(1)
        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val dueToday: List<FollowUp>
        get() = followUps.filter { !it.completed && it.dueAt < tomorrowStartsAt }

    val upcoming: List<FollowUp>
        get() = followUps.filter { !it.completed && it.dueAt >= tomorrowStartsAt }

    val completed: List<FollowUp>
        get() = followUps.filter { it.completed }
}

sealed interface FollowUpsAction {
    data class CompleteFollowUp(val followUp: FollowUp) : FollowUpsAction
}

class FollowUpsViewModel(
    private val repository: CardLensRepository,
) : ViewModel() {

    val state: StateFlow<FollowUpsUiState> = combine(
        repository.observeContacts().catch { emit(emptyList()) },
        repository.observeFollowUps().catch { emit(emptyList()) },
    ) { contacts, followUps ->
        FollowUpsUiState(contacts = contacts, followUps = followUps)
    }.catch { emit(FollowUpsUiState()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FollowUpsUiState())

    fun onAction(action: FollowUpsAction) {
        when (action) {
            is FollowUpsAction.CompleteFollowUp -> viewModelScope.launch {
                try { repository.completeFollowUp(action.followUp.id, action.followUp.contactId) } catch (_: Exception) {}
            }
        }
    }
}
