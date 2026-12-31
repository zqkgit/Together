package com.together.app.modules.profile.ui

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.together.app.app.TogetherApplication
import com.together.app.core.component.CoverImage
import com.together.app.core.component.EmptyStateView
import com.together.app.core.component.LoadingView
import com.together.app.core.component.resolveImageUrl
import com.together.app.core.design.AppColors
import com.together.app.core.design.AppDimens
import com.together.app.core.design.KubaiIcons
import com.together.app.core.model.ConversationItem
import com.together.app.services.MessageService
import com.together.app.services.ProfileService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 老师主页 ViewModel（对齐 iOS TeacherProfileViewController）
 */
class TeacherProfileViewModel(app: Application) : AndroidViewModel(app) {

    data class UiState(
        val loading: Boolean = true,
        val data: ProfileService.TeacherProfileData? = null,
        val works: List<ProfileService.WorkItem> = emptyList(),
        val studentWorks: List<ProfileService.WorkItem> = emptyList(),
        val reviews: List<ProfileService.TeacherReview> = emptyList(),
        val worksHasMore: Boolean = false,
        val studentWorksHasMore: Boolean = false,
        val reviewsHasMore: Boolean = false,
        val error: String? = null,
        // 登录用户（用于判断是否展示「咨询」按钮）
        val myUserId: String? = null,
        val chatCreating: Boolean = false
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var teacherId = ""
    private var workPage = 1
    private var studentWorkPage = 1
    private var reviewPage = 1

    private val tokenStore get() = getApplication<TogetherApplication>().tokenStore

    init {
        viewModelScope.launch {
            val uid = try { tokenStore.getUserIdSync() } catch (_: Exception) { null }
            _uiState.value = _uiState.value.copy(myUserId = uid)
        }
    }

    fun init(teacherId: String) {
        if (this.teacherId == teacherId && _uiState.value.data != null) return
        this.teacherId = teacherId
        loadAll()
    }

    private fun loadAll() {
        loadHomepage(reset = true)
        loadStudentWorks(reset = true)
        loadReviews(reset = true)
    }

    private fun loadHomepage(reset: Boolean) {
        if (reset) workPage = 1
        viewModelScope.launch {
            try {
                val data = ProfileService.fetchTeacherHomepage(teacherId, workPage)
                val newWorks = if (reset || workPage <= 1) data.works?.list ?: emptyList()
                else _uiState.value.works + (data.works?.list ?: emptyList())
                val studentList = if (reset || studentWorkPage <= 1) data.studentWorks?.list
                else null
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    data = data,
                    works = newWorks,
                    worksHasMore = newWorks.size < (data.works?.total ?: 0),
                    // 首页接口自带学员作品第一页（同 iOS）
                    studentWorks = studentList ?: _uiState.value.studentWorks,
                    studentWorksHasMore = studentList?.let { it.size < (data.studentWorks?.total ?: 0) }
                        ?: _uiState.value.studentWorksHasMore,
                    error = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(loading = false, error = e.message ?: "加载失败")
            }
        }
    }

    private fun loadStudentWorks(reset: Boolean) {
        if (reset) studentWorkPage = 1
        viewModelScope.launch {
            try {
                val page = ProfileService.fetchTeacherStudentWorks(teacherId, studentWorkPage)
                val newList = if (reset || studentWorkPage <= 1) page.list ?: emptyList()
                else _uiState.value.studentWorks + (page.list ?: emptyList())
                _uiState.value = _uiState.value.copy(
                    studentWorks = newList,
                    studentWorksHasMore = newList.size < (page.total ?: 0)
                )
            } catch (_: Exception) { }
        }
    }

    private fun loadReviews(reset: Boolean) {
        if (reset) reviewPage = 1
        viewModelScope.launch {
            try {
                val data = ProfileService.fetchTeacherReviews(teacherId, reviewPage)
                val newList = if (reset || reviewPage <= 1) data.list ?: emptyList()
                else _uiState.value.reviews + (data.list ?: emptyList())
                _uiState.value = _uiState.value.copy(
                    reviews = newList,
                    reviewsHasMore = newList.size < (data.total ?: 0)
                )
            } catch (_: Exception) { }
        }
    }

    fun loadMoreWorks() {
        if (!_uiState.value.worksHasMore) return
        workPage++
        loadHomepage(reset = false)
    }

    fun loadMoreStudentWorks() {
        if (!_uiState.value.studentWorksHasMore) return
        studentWorkPage++
        loadStudentWorks(reset = false)
    }

    fun loadMoreReviews() {
        if (!_uiState.value.reviewsHasMore) return
        reviewPage++
        loadReviews(reset = false)
    }

    /** 咨询老师：创建会话（对齐 iOS didTapChat） */
    fun createConversation(onResult: (ConversationItem?) -> Unit) {
        val peerUserId = _uiState.value.data?.user?.userId
        if (peerUserId.isNullOrEmpty()) {
            onResult(null)
            return
        }
        if (_uiState.value.chatCreating) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(chatCreating = true)
            val conversation = try { MessageService.createConversation(peerUserId) } catch (_: Exception) { null }
            _uiState.value = _uiState.value.copy(chatCreating = false)
            onResult(conversation)
        }
    }
}

/**
 * 老师主页（家长视角，公开接口）
 * 对齐 iOS TeacherProfileViewController：深绿渐变头部 + 统计卡 + 作品/学员作品/评价三 tab
 */
@Composable
fun TeacherProfileScreen(
    teacherId: String,
    viewModel: TeacherProfileViewModel = viewModel(),
    onBack: () -> Unit = {},
    onPostClick: (String) -> Unit = {},
    onChat: (ConversationItem) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(teacherId) { viewModel.init(teacherId) }

    if (state.loading) {
        LoadingView()
        return
    }

    val profile = state.data?.profile
    val user = state.data?.user
    val myUserId = state.myUserId
    val peerUserId = user?.userId

    Column(modifier = Modifier.fillMaxSize().background(AppColors.Bg)) {
        // 渐变头部
        TeacherProfileHeader(
            name = profile?.displayName ?: user?.nickname ?: "老师",
            avatar = user?.avatar,
            subjects = profile?.subjectsText ?: "",
            years = profile?.yearsText ?: "",
            rating = profile?.rating ?: 0.0,
            studentCount = profile?.studentCount ?: 0,
            workCount = state.data?.works?.total ?: 0,
            showChat = !peerUserId.isNullOrEmpty() && peerUserId != myUserId,
            onBack = onBack,
            onChat = {
                viewModel.createConversation { conversation ->
                    if (conversation != null) {
                        onChat(conversation)
                    } else {
                        Toast.makeText(context, "创建会话失败", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )

        // 分段控件
        TeacherSegment(
            titles = listOf("作品", "学员作品", "评价"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it }
        )

        // 内容区
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> {
                    if (state.works.isEmpty()) {
                        EmptyStateView(message = "还没有作品\n老师发布作品后会展示在这里")
                    } else {
                        val listState = rememberLazyListState()
                        snapshotFlowCheck(listState) { viewModel.loadMoreWorks() }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = AppDimens.Xl)
                        ) {
                            items(state.works, key = { it.postId }) { work ->
                                TeacherWorkCard(work = work, onTap = { onPostClick(work.postId) })
                            }
                        }
                    }
                }
                1 -> {
                    if (state.studentWorks.isEmpty()) {
                        EmptyStateView(message = "暂无学员作品\n老师发布学员作品后会展示在这里")
                    } else {
                        val listState = rememberLazyListState()
                        snapshotFlowCheck(listState) { viewModel.loadMoreStudentWorks() }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = AppDimens.Xl)
                        ) {
                            items(state.studentWorks, key = { it.postId }) { work ->
                                TeacherWorkCard(work = work, onTap = { onPostClick(work.postId) })
                            }
                        }
                    }
                }
                else -> {
                    if (state.reviews.isEmpty()) {
                        EmptyStateView(message = "暂无评价\n家长评价后会展示在这里")
                    } else {
                        val listState = rememberLazyListState()
                        snapshotFlowCheck(listState) { viewModel.loadMoreReviews() }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = AppDimens.Xl)
                        ) {
                            items(state.reviews, key = { it.reviewId ?: "" }) { review ->
                                TeacherReviewCard(review)
                            }
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 头部（对齐 iOS TeacherHeaderView）

@Composable
private fun TeacherProfileHeader(
    name: String,
    avatar: String?,
    subjects: String,
    years: String,
    rating: Double,
    studentCount: Int,
    workCount: Int,
    showChat: Boolean,
    onBack: () -> Unit,
    onChat: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(AppColors.Brand, AppColors.BrandDark)))
    ) {
        // 装饰圆
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 30.dp, y = 8.dp)
                .size(100.dp)
                .background(AppColors.Wood.copy(alpha = 0.15f), CircleShape)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = AppDimens.L)
                .padding(bottom = AppDimens.L)
        ) {
            // 顶部按钮行：返回 / 咨询
            Row(
                modifier = Modifier.fillMaxWidth().height(40.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        KubaiIcons.painter("arrow-left"),
                        contentDescription = "返回",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (showChat) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(AppColors.Brand.copy(alpha = 0.6f))
                            .clickable { onChat() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            KubaiIcons.painter("message-square"),
                            contentDescription = "咨询",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(AppDimens.S))

            // 头像 + 名字 / 擅长方向 / 教龄
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    if (!avatar.isNullOrBlank()) {
                        AsyncImage(
                            model = resolveImageUrl(avatar),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            name.take(1),
                            color = AppColors.Brand,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(AppDimens.M))
                Column(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
                    Text(
                        name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subjects.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            subjects,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (years.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            years,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(AppDimens.L))

            // 统计卡：学员数 / 作品数 / 评分
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(AppDimens.RadiusCard))
                    .background(Color.White.copy(alpha = 0.13f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatColumn(label = "学员数", value = "$studentCount", modifier = Modifier.weight(1f))
                StatDivider()
                StatColumn(label = "作品数", value = "$workCount", modifier = Modifier.weight(1f))
                StatDivider()
                StatColumn(
                    label = "评分",
                    value = if (rating > 0) String.format("%.1f", rating) else "—",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.75f))
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .width(0.5.dp)
            .height(28.dp)
            .background(Color.White.copy(alpha = 0.16f))
    )
}

// MARK: - 分段控件（对齐 iOS UISegmentedControl）

@Composable
private fun TeacherSegment(titles: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.L)
            .padding(top = AppDimens.M)
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(AppColors.SurfaceAlt)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        titles.forEachIndexed { index, title ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) AppColors.Brand else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (selected) Color.White else AppColors.Ink
                )
            }
        }
    }
}

// MARK: - 作品卡（对齐 iOS TeacherWorkListCell）

@Composable
private fun TeacherWorkCard(work: ProfileService.WorkItem, onTap: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.M)
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(AppDimens.RadiusCard))
            .background(AppColors.Surface)
            .clickable { onTap() }
            .padding(AppDimens.M),
        verticalAlignment = Alignment.Top
    ) {
        CoverImage(
            cover = work.firstImage,
            contentDescription = work.content,
            modifier = Modifier.size(80.dp).clip(RoundedCornerShape(AppDimens.RadiusIcon)),
            iconSize = 24.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(top = 2.dp)) {
            Text(
                work.content?.takeIf { it.isNotEmpty() } ?: "作品",
                fontSize = 14.sp,
                color = AppColors.Ink,
                lineHeight = 20.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(work.dateText, fontSize = 11.sp, color = AppColors.Muted)
            val stats = listOfNotNull(
                work.likeText.takeIf { it.isNotEmpty() },
                work.commentText.takeIf { it.isNotEmpty() }
            ).joinToString("  ")
            if (stats.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(stats, fontSize = 11.sp, color = AppColors.Sub, maxLines = 1)
            }
        }
    }
}

// MARK: - 评价卡（对齐 iOS TeacherReviewCell）

@Composable
private fun TeacherReviewCard(review: ProfileService.TeacherReview) {
    val name = review.user?.nickname?.takeIf { it.isNotEmpty() } ?: "家长"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.M)
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(AppDimens.RadiusCard))
            .background(AppColors.Surface)
            .padding(AppDimens.CardInner)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(AppColors.BrandSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(name.take(1), fontSize = 14.sp, color = AppColors.Brand)
            }
            Spacer(modifier = Modifier.width(AppDimens.S))
            Text(name, fontSize = 14.sp, color = AppColors.Ink)
            Spacer(modifier = Modifier.width(6.dp))
            Text(review.starsText, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AppColors.Clay)
            Spacer(modifier = Modifier.weight(1f))
            Text(review.dateText, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = AppColors.Muted)
        }

        review.content?.takeIf { it.isNotEmpty() }?.let {
            Spacer(modifier = Modifier.height(AppDimens.S))
            Text(it, fontSize = 14.sp, color = AppColors.Ink, lineHeight = 20.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
        }

        review.course?.title?.takeIf { it.isNotEmpty() }?.let { title ->
            Spacer(modifier = Modifier.height(AppDimens.S))
            Box(
                modifier = Modifier
                    .height(22.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(AppColors.BrandSoft)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("关联课程·$title", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = AppColors.Brand)
            }
        }
        if (review.content.isNullOrEmpty() && review.course?.title.isNullOrEmpty()) {
            // 保持底部 16pt 留白（对齐 iOS avatar bottom + 16）
            Spacer(modifier = Modifier.height(AppDimens.S))
        }
    }
}

/** LazyListState 滚动到底部触发加载更多的辅助（供 profile 包内复用） */
@Composable
internal fun snapshotFlowCheck(listState: androidx.compose.foundation.lazy.LazyListState, onLoadMore: () -> Unit) {
    LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            last >= total - 3 && total > 0
        }.collect { shouldLoad -> if (shouldLoad) onLoadMore() }
    }
}
