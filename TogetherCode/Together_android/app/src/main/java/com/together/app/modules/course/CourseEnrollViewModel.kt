package com.together.app.modules.course

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.together.app.core.model.ChildItem
import com.together.app.core.model.CourseDetail
import com.together.app.services.CourseService
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * 报名页 ViewModel（对齐 iOS CourseEnrollViewController）
 * 并发拉取课程详情 + 我的孩子；默认不预选（iOS 亦如此）
 */
class CourseEnrollViewModel(app: Application) : AndroidViewModel(app) {

    data class UiState(
        val loading: Boolean = true,
        val course: CourseDetail? = null,
        val children: List<ChildItem> = emptyList(),
        val selectedChildId: String = "",
        val selectedClassId: String = "",
        val enrolling: Boolean = false,
        val error: String? = null
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState

    fun load(courseId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null)
            var detailError: String? = null
            val (course, children) = coroutineScope {
                val detailTask = async {
                    try {
                        CourseService.fetchDetail(courseId)
                    } catch (e: Exception) {
                        detailError = e.message ?: "加载失败"
                        null
                    }
                }
                val childrenTask = async {
                    try {
                        CourseService.fetchChildren()
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
                detailTask.await() to childrenTask.await()
            }
            _uiState.value = _uiState.value.copy(
                loading = false,
                course = course,
                children = children,
                error = detailError
            )
        }
    }

    fun selectChild(childId: String) {
        _uiState.value = _uiState.value.copy(selectedChildId = childId)
    }

    fun selectClass(classId: String) {
        _uiState.value = _uiState.value.copy(selectedClassId = classId)
    }

    /** 提交报名（校验顺序与提示语同 iOS didTapSubmit） */
    fun submit(courseId: String, onSuccess: (String) -> Unit, onMessage: (String) -> Unit) {
        val s = _uiState.value
        if (s.enrolling) return
        if (s.selectedChildId.isEmpty()) {
            onMessage("请选择孩子")
            return
        }
        if (s.selectedClassId.isEmpty()) {
            onMessage("请选择上课班级")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(enrolling = true, error = null)
            try {
                val orderId = CourseService.createOrder(
                    childId = s.selectedChildId,
                    courseId = courseId,
                    classId = s.selectedClassId
                )
                _uiState.value = _uiState.value.copy(enrolling = false)
                if (orderId.isEmpty()) {
                    onMessage("报名失败，请稍后重试")
                } else {
                    onSuccess(orderId)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    enrolling = false,
                    error = e.message ?: "报名失败，请稍后重试"
                )
                onMessage(e.message ?: "报名失败，请稍后重试")
            }
        }
    }
}
