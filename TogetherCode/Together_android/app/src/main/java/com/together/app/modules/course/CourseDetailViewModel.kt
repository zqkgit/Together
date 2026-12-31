package com.together.app.modules.course

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.together.app.app.TogetherApplication
import com.together.app.core.model.CourseDetail
import com.together.app.core.model.CourseReviewItem
import com.together.app.services.CourseService
import com.together.app.services.MessageService
import com.together.app.core.model.ConversationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * 课程详情 ViewModel（对齐 iOS CourseDetailViewController）
 */
class CourseDetailViewModel(app: Application) : AndroidViewModel(app) {

    data class UiState(
        val loading: Boolean = true,
        val course: CourseDetail? = null,
        val reviews: List<CourseReviewItem> = emptyList(),
        val reviewSummary: CourseService.CourseReviewSummary? = null,
        val error: String? = null,
        // 咨询工作室
        val chatCreating: Boolean = false,
        val chatError: String? = null
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState

    private val tokenStore get() = getApplication<TogetherApplication>().tokenStore

    /** 仅家长角色可报名 */
    private var _canEnroll = true
    val canEnroll: Boolean get() = _canEnroll

    init {
        viewModelScope.launch {
            _canEnroll = try { tokenStore.getRoleSync() == 1 } catch (_: Exception) { true }
        }
    }

    fun load(courseId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null)
            try {
                val detail = CourseService.fetchDetail(courseId)
                val (reviews, summary) = try {
                    CourseService.fetchReviews(courseId)
                } catch (_: Exception) {
                    emptyList<CourseReviewItem>() to null
                }
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    course = detail,
                    reviews = reviews,
                    reviewSummary = summary
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(loading = false, error = e.message ?: "加载失败")
            }
        }
    }

    /** 咨询工作室：创建会话（对齐 iOS didTapChat） */
    fun createConversation(peerUserId: String, onResult: (ConversationItem?) -> Unit) {
        if (_uiState.value.chatCreating) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(chatCreating = true, chatError = null)
            try {
                val conversation = MessageService.createConversation(peerUserId)
                _uiState.value = _uiState.value.copy(chatCreating = false)
                onResult(conversation)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(chatCreating = false, chatError = e.message ?: "创建会话失败")
                onResult(null)
            }
        }
    }
}