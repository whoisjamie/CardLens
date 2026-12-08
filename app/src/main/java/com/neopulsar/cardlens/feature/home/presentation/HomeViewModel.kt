package com.neopulsar.cardlens.feature.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import com.neopulsar.cardlens.core.data.CardLensRepository
import com.neopulsar.cardlens.core.domain.Contact
import com.neopulsar.cardlens.core.domain.FollowUp
import java.time.LocalDate
import java.time.ZoneId

data class HomeUiState(
    val contacts: List<Contact> = emptyList(),
    val dueToday: List<FollowUp> = emptyList(),
    val upcomingCount: Int = 0,
    val isLoading: Boolean = true,
)

class HomeViewModel(
    private val repository: CardLensRepository,
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        repository.observeContacts().catch { emit(emptyList()) },
        repository.observeFollowUps().catch { emit(emptyList()) },
    ) { contacts, followUps ->
        try {
            val tomorrowStartsAt = LocalDate.now().plusDays(1)
                .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val due = followUps.filter { !it.completed && it.dueAt < tomorrowStartsAt }
            val upcoming = followUps.count { !it.completed && it.dueAt >= tomorrowStartsAt }
            HomeUiState(
                contacts = contacts,
                dueToday = due,
                upcomingCount = upcoming,
                isLoading = false,
            )
        } catch (_: Exception) {
            HomeUiState(contacts = contacts, isLoading = false)
        }
    }.catch { emit(HomeUiState(isLoading = false)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
