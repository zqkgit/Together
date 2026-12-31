package com.together.app.modules.course.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.together.app.core.component.LoadingView
import com.together.app.core.design.AppColors
import com.together.app.core.design.AppDimens
import com.together.app.core.design.KubaiIcons
import com.together.app.core.model.CourseDetail
import com.together.app.modules.course.CourseEnrollViewModel

/**
 * 课程报名页（对齐 iOS CourseEnrollViewController，独立页面而非弹窗）
 * 顶栏 → 课程信息卡 → 选择孩子 → 选择班级 → 底部金额+提交报名
 */
@Composable
fun CourseEnrollScreen(
    courseId: String,
    viewModel: CourseEnrollViewModel = viewModel(),
    onBack: () -> Unit = {},
    onEnrollSuccess: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(courseId) { viewModel.load(courseId) }

    if (uiState.loading) {
        Box(modifier = Modifier.fillMaxSize().background(AppColors.Bg), contentAlignment = Alignment.Center) {
            LoadingView()
        }
        return
    }

    val course = uiState.course
    val classList = course?.classes ?: emptyList()
    val ready = uiState.selectedChildId.isNotEmpty() && uiState.selectedClassId.isNotEmpty()

    Column(modifier = Modifier.fillMaxSize().background(AppColors.Bg)) {
        EnrollTopBar(onBack = onBack)

        LazyColumn(modifier = Modifier.weight(1f)) {
            // 课程信息卡
            item {
                if (course != null) {
                    CourseEnrollHeader(course = course)
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(AppDimens.Xl),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(uiState.error ?: "课程不存在", color = AppColors.Muted, fontSize = 14.sp)
                    }
                }
            }

            // 选择孩子
            item { EnrollSectionHeader("选择孩子") }
            if (uiState.children.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AppColors.Surface)
                            .padding(horizontal = AppDimens.L, vertical = 18.dp)
                    ) {
                        Text("暂无孩子，请先在「我的-孩子管理」添加", color = AppColors.Muted, fontSize = 13.sp)
                    }
                }
            } else {
                items(uiState.children, key = { it.childId }) { child ->
                    EnrollOptionRow(
                        title = child.nickname.ifEmpty { "宝宝" },
                        subtitle = child.ageText ?: "",
                        selected = child.childId == uiState.selectedChildId,
                        onClick = { viewModel.selectChild(child.childId) }
                    )
                }
            }

            // 选择班级
            item { Spacer(modifier = Modifier.height(AppDimens.S)) }
            item { EnrollSectionHeader("选择班级") }
            if (classList.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AppColors.Surface)
                            .padding(horizontal = AppDimens.L, vertical = 18.dp)
                    ) {
                        Text("暂无可报名班级", color = AppColors.Muted, fontSize = 13.sp)
                    }
                }
            } else {
                items(classList, key = { it.classId }) { cls ->
                    EnrollOptionRow(
                        title = cls.displayName,
                        subtitle = if (cls.isFull) "已满员" else cls.subtitleText,
                        selected = cls.classId == uiState.selectedClassId,
                        disabled = cls.isFull,
                        onClick = {
                            if (cls.isFull) {
                                Toast.makeText(context, "该班级已满员", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.selectClass(cls.classId)
                            }
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(AppDimens.Xl)) }
        }

        // 底部金额 + 提交报名
        EnrollBottomBar(
            priceText = course?.let { priceDisplay(it) } ?: "",
            enabled = ready,
            enrolling = uiState.enrolling,
            onSubmit = {
                viewModel.submit(
                    courseId = courseId,
                    onSuccess = { orderId ->
                        Toast.makeText(context, "报名成功，请线下付款后上传凭证", Toast.LENGTH_SHORT).show()
                        onEnrollSuccess(orderId)
                    },
                    onMessage = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                )
            }
        )
    }
}

// MARK: - 顶栏

@Composable
private fun EnrollTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(AppDimens.TopBarHeight)
            .padding(horizontal = AppDimens.S),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                KubaiIcons.painter("arrow-left"),
                contentDescription = "返回",
                tint = AppColors.Ink,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(AppDimens.S))
        Text("报名课程", color = AppColors.Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

// MARK: - 课程信息卡

@Composable
private fun CourseEnrollHeader(course: CourseDetail) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.Surface)
            .padding(horizontal = AppDimens.CardInner, vertical = AppDimens.L)
    ) {
        Text(
            course.title,
            color = AppColors.Ink,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 25.sp
        )
        if (course.subtitleText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(course.subtitleText, color = AppColors.Muted, fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(priceDisplay(course), color = AppColors.Clay, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

// MARK: - 分组标题

@Composable
private fun EnrollSectionHeader(title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = AppDimens.L),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(title, color = AppColors.Sub, fontSize = 13.sp)
    }
}

// MARK: - 单选行

@Composable
private fun EnrollOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    disabled: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.Surface)
            .clickable { onClick() }
            .padding(horizontal = AppDimens.L, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = when {
                    selected -> AppColors.Brand
                    disabled -> AppColors.Muted
                    else -> AppColors.Ink
                },
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    subtitle,
                    color = if (disabled) AppColors.Muted else AppColors.Sub,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Spacer(modifier = Modifier.width(AppDimens.S))
            Icon(
                KubaiIcons.painter("circle-check"),
                contentDescription = null,
                tint = AppColors.Brand,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

// MARK: - 底部提交栏

@Composable
private fun EnrollBottomBar(
    priceText: String,
    enabled: Boolean,
    enrolling: Boolean,
    onSubmit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, spotColor = Color.Black.copy(alpha = 0.06f))
            .background(AppColors.Surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = AppDimens.L, end = AppDimens.M, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                priceText,
                color = AppColors.Clay,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .size(width = 140.dp, height = 46.dp)
                    .alpha(if (enabled || enrolling) 1f else 0.5f)
                    .clip(RoundedCornerShape(AppDimens.RadiusButton))
                    .background(AppColors.Brand)
                    .clickable(enabled = enabled && !enrolling) { onSubmit() },
                contentAlignment = Alignment.Center
            ) {
                if (enrolling) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("提交报名", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

// MARK: - 文案

private fun priceDisplay(course: CourseDetail): String {
    val lessons = course.totalLessons ?: 0
    return if (lessons > 0) "${course.priceText}/${lessons}节" else course.priceText
}
