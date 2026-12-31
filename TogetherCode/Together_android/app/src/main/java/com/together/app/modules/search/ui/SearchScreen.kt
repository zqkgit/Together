package com.together.app.modules.search.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.together.app.core.component.EmptyStateView
import com.together.app.core.component.LoadingView
import com.together.app.core.component.resolveImageUrl
import com.together.app.core.design.AppColors
import com.together.app.core.design.AppDimens
import com.together.app.core.design.KubaiIcons
import com.together.app.core.model.CourseItem
import com.together.app.core.model.StudioItem
import com.together.app.core.model.TeacherItem
import com.together.app.modules.search.SearchViewModel
import com.together.app.services.SearchService

/**
 * 综合搜索页：品牌色头部（导航标题 + 搜索框 + 三Tab）+ 热词历史 + 行卡结果列表
 * 严格对齐 iOS SearchViewController
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel = viewModel(),
    onBack: () -> Unit = {},
    onCourseClick: (String) -> Unit = {},
    onStudioClick: (String) -> Unit = {},
    onTeacherClick: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // iOS：doSearch 时 resignFirstResponder —— 提交搜索后收起键盘
    val submitSearch: (String) -> Unit = { kw ->
        if (kw.isNotBlank()) {
            keyboard?.hide()
            focusManager.clearFocus()
            viewModel.search(kw)
        }
    }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AppColors.Bg)) {
        // 品牌色头部（状态栏 + 导航标题 + 搜索行 + Tab栏）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.Brand)
                .statusBarsPadding()
        ) {
            // 导航栏：返回 + 居中「搜索」（对齐 iOS 沉浸式导航，标题白色 17 semibold）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Icon(
                    KubaiIcons.painter("arrow-left"),
                    contentDescription = "返回",
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = AppDimens.M)
                        .size(24.dp)
                        .clickable { onBack() }
                )
                Text(
                    text = "搜索",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // 搜索行（高 52，搜索框高 40、圆角 20、白 20% 底；右侧白色「搜索」按钮 56x32）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = AppDimens.M),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.2f))
                        .padding(start = 12.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        KubaiIcons.painter("search"),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (inputText.isEmpty()) {
                            Text(
                                text = "搜索课程、工作室、老师",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            textStyle = TextStyle(fontSize = 14.sp, color = Color.White),
                            singleLine = true,
                            cursorBrush = SolidColor(Color.White),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                submitSearch(inputText)
                            })
                        )
                    }
                    if (inputText.isNotEmpty()) {
                        Icon(
                            KubaiIcons.painter("circle-x"),
                            contentDescription = "清除",
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    inputText = ""
                                    viewModel.clearKeyword()
                                }
                        )
                    }
                }

                Spacer(modifier = Modifier.width(AppDimens.S))
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .clickable { submitSearch(inputText) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("搜索", fontSize = 14.sp, color = AppColors.Brand, fontWeight = FontWeight.SemiBold)
                }
            }

            // Tab 栏（高 40，三等分，选中白色加粗 + 24x3 白色下划线）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
            ) {
                SearchViewModel.SearchTab.entries.forEach { tab ->
                    val selected = state.currentTab == tab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable { viewModel.selectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tab.title,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(if (selected) Color.White else Color.Transparent)
                        )
                    }
                }
            }
        }

        // 内容区
        Box(modifier = Modifier.weight(1f)) {
            when (state.state) {
                SearchViewModel.ListState.IDLE -> {
                    // 热词与历史都为空：给空态提示，避免整页空白（对齐 iOS setupEmptyTip）
                    if (state.hotKeywords.isEmpty() && state.history.isEmpty()) {
                        IdleEmptyTip()
                        return@Box
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = AppDimens.M, vertical = AppDimens.M),
                        verticalArrangement = Arrangement.spacedBy(AppDimens.M)
                    ) {
                        // 热词卡片
                        if (state.hotKeywords.isNotEmpty()) {
                            item {
                                SearchCardContainer {
                                    Text(
                                        "🔥 搜索热词",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AppColors.Ink
                                    )
                                    Spacer(modifier = Modifier.height(AppDimens.M))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(AppDimens.S),
                                        verticalArrangement = Arrangement.spacedBy(AppDimens.S)
                                    ) {
                                        state.hotKeywords.forEach { keyword ->
                                            KeywordChip(keyword, hot = true) {
                                                inputText = keyword
                                                submitSearch(keyword)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // 历史卡片
                        if (state.history.isNotEmpty()) {
                            item {
                                SearchCardContainer {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "搜索历史",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.Ink
                                        )
                                        Text(
                                            "清空",
                                            fontSize = 12.sp,
                                            color = AppColors.Muted,
                                            modifier = Modifier.clickable { viewModel.clearHistory() }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(AppDimens.M))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(AppDimens.S),
                                        verticalArrangement = Arrangement.spacedBy(AppDimens.S)
                                    ) {
                                        state.history.forEach { keyword ->
                                            KeywordChip(keyword, hot = false) {
                                                inputText = keyword
                                                submitSearch(keyword)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SearchViewModel.ListState.SEARCHING -> LoadingView()

                SearchViewModel.ListState.EMPTY -> {
                    val msg = when (state.currentTab) {
                        SearchViewModel.SearchTab.COURSE -> "暂无相关课程"
                        SearchViewModel.SearchTab.STUDIO -> "暂无相关工作室"
                        SearchViewModel.SearchTab.TEACHER -> "暂无相关老师"
                    }
                    EmptyStateView(message = msg)
                }

                SearchViewModel.ListState.RESULT -> {
                    val listState = rememberLazyListState()
                    // 滚动到底部加载更多（靠近末尾即触发，避免只加载一页）
                    LaunchedEffect(listState, state.currentTab) {
                        snapshotFlow {
                            val info = listState.layoutInfo
                            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
                            last to info.totalItemsCount
                        }.collect { (last, total) ->
                            if (last >= total - 3 && total > 0) viewModel.loadMore()
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = AppDimens.M)
                    ) {
                        when (state.currentTab) {
                            SearchViewModel.SearchTab.COURSE -> items(state.courses, key = { it.courseId }) { course ->
                                SearchCourseCard(course) { onCourseClick(course.courseId) }
                            }
                            SearchViewModel.SearchTab.STUDIO -> items(state.studios, key = { it.studioId }) { studio ->
                                SearchStudioCard(studio) { onStudioClick(studio.studioId) }
                            }
                            SearchViewModel.SearchTab.TEACHER -> items(state.teachers, key = { it.teacherId }) { teacher ->
                                SearchTeacherCard(teacher) { onTeacherClick(teacher.teacherId) }
                            }
                        }
                        if (state.loading) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text("加载中…", fontSize = 12.sp, color = AppColors.Muted) }
                            }
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 默认态空提示（无热词且无历史时，对齐 iOS setupEmptyTip）

@Composable
private fun IdleEmptyTip() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 120.dp, start = AppDimens.Xl, end = AppDimens.Xl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            KubaiIcons.painter("search"),
            contentDescription = null,
            tint = AppColors.Muted,
            modifier = Modifier.size(32.dp)
        )
        Spacer(modifier = Modifier.height(AppDimens.M))
        Text("暂无搜索记录", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AppColors.Sub)
        Spacer(modifier = Modifier.height(AppDimens.S))
        Text(
            "输入关键词，搜索课程、工作室或老师",
            fontSize = 13.sp,
            color = AppColors.Muted
        )
    }
}

// MARK: - 卡片容器（对齐 iOS：白底 + 圆角 16 + 阴影，无描边）

@Composable
private fun SearchCardContainer(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(AppDimens.RadiusCard))
            .clip(RoundedCornerShape(AppDimens.RadiusCard))
            .background(AppColors.Surface)
            .padding(AppDimens.CardInner),
        content = content
    )
}

// MARK: - 关键词 chip（对齐 iOS TagFlowView：hot = brand 底白字，history = 米白底描边）

@Composable
private fun KeywordChip(text: String, hot: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .then(
                if (hot) Modifier.background(AppColors.Brand)
                else Modifier
                    .background(AppColors.Surface.copy(alpha = 0.9f))
                    .border(0.5.dp, AppColors.Muted.copy(alpha = 0.3f), shape)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            color = if (hot) Color.White else AppColors.Ink
        )
    }
}

// MARK: - 课程行卡（iOS SearchCourseCell：cell 131，卡 115，封面 100x75）

@Composable
private fun SearchCourseCard(item: CourseItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppDimens.S)
            .height(115.dp)
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(AppDimens.RadiusCard))
            .clip(RoundedCornerShape(AppDimens.RadiusCard))
            .background(AppColors.Surface)
            .clickable { onClick() }
            .padding(AppDimens.M),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CourseCover(item.cover)
        Spacer(modifier = Modifier.width(AppDimens.M))
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                item.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(AppDimens.S))
            Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.Xs)) {
                (item.tags ?: emptyList())
                    .take(3)
                    .map { SearchService.cachedTagName(it) }
                    .filter { it.isNotEmpty() }
                    .forEach { tag -> TagPill(tag) }
                item.ageRangeText?.let { TagPill(it) }
            }
            Spacer(modifier = Modifier.height(AppDimens.S))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (item.price > 0) item.priceText else "免费",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Danger
                )
                item.originalPriceText?.let {
                    Spacer(modifier = Modifier.width(AppDimens.S))
                    Text(
                        it,
                        fontSize = 12.sp,
                        color = AppColors.Muted,
                        textDecoration = TextDecoration.LineThrough,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// MARK: - 工作室行卡（iOS SearchStudioCell）

@Composable
private fun SearchStudioCard(item: StudioItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppDimens.S)
            .height(115.dp)
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(AppDimens.RadiusCard))
            .clip(RoundedCornerShape(AppDimens.RadiusCard))
            .background(AppColors.Surface)
            .clickable { onClick() }
            .padding(AppDimens.M),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CourseCover(item.cover)
        Spacer(modifier = Modifier.width(AppDimens.M))
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                item.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(AppDimens.S))
            Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.Xs)) {
                (item.typeTags ?: emptyList()).take(3).forEach { tag -> TagPill(tag) }
            }
            Spacer(modifier = Modifier.height(AppDimens.S))
            Text(
                item.rowMetaText,
                fontSize = 12.sp,
                color = AppColors.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// MARK: - 老师行卡（iOS SearchTeacherCell：cell 96，卡 80，48 圆头像 + 姓名 + 科目 pill + 工作室）

@Composable
private fun SearchTeacherCard(item: TeacherItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppDimens.S)
            .height(80.dp)
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(AppDimens.RadiusCard))
            .clip(RoundedCornerShape(AppDimens.RadiusCard))
            .background(AppColors.Surface)
            .clickable { onClick() }
            .padding(AppDimens.M),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = resolveImageUrl(item.avatar),
            contentDescription = null,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(AppColors.BrandSoft),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.width(AppDimens.M))
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.displayName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.Ink,
                    maxLines = 1
                )
                if (item.subjectText.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(AppDimens.S))
                    TagPill(item.subjectText)
                }
            }
            Spacer(modifier = Modifier.height(AppDimens.Xs))
            val studioText = (item.studios ?: emptyList()).mapNotNull { it.name }.take(2).joinToString("·")
            Text(
                if (studioText.isNotEmpty()) studioText else "暂无工作室",
                fontSize = 12.sp,
                color = AppColors.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// MARK: - 通用小组件

@Composable
private fun CourseCover(cover: String?, size: androidx.compose.ui.unit.Dp = 100.dp) {
    Box(
        modifier = Modifier
            .size(size, size * 0.75f)
            .clip(RoundedCornerShape(AppDimens.RadiusIcon))
            .background(AppColors.SurfaceAlt),
        contentAlignment = Alignment.Center
    ) {
        if (!cover.isNullOrBlank()) {
            AsyncImage(
                model = resolveImageUrl(cover),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                KubaiIcons.painter("image"),
                contentDescription = null,
                tint = AppColors.Muted,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun TagPill(text: String) {
    Box(
        modifier = Modifier
            .height(20.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.BrandSoft)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, fontSize = 10.sp, color = AppColors.Brand, maxLines = 1)
    }
}
