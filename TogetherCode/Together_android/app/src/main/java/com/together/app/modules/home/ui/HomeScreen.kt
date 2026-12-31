package com.together.app.modules.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.together.app.core.component.AppPullRefreshBox
import com.together.app.core.component.LoadingView
import com.together.app.core.component.CoverImage
import com.together.app.core.component.TogetherAvatar
import com.together.app.core.component.resolveImageUrl
import com.together.app.core.design.AppColors
import com.together.app.core.design.AppDimens
import com.together.app.core.design.KubaiIcons
import com.together.app.core.model.ChildItem
import com.together.app.core.model.CourseItem
import com.together.app.core.model.PostItem
import com.together.app.core.model.StudioItem
import com.together.app.core.model.shortRelativeTime
import com.together.app.modules.home.HomeViewModel
import java.time.LocalTime

/**
 * 首页（严格对齐 iOS HomeViewController / HomeCardViews）
 *
 * 结构：
 * - 顶部 360dp 纵向渐变（brand → brandLight → bg），渐变从屏幕顶部铺开
 * - 搜索栏固定在渐变上（safeArea + 12），不随列表滚动
 * - 列表：Hero(问候+孩子卡) / 公告 / 为你推荐 / 附近热门工作室 / 老师动态
 */

private val HomeCardShape = RoundedCornerShape(AppDimens.RadiusCard)

/** iOS 卡片统一外观：白底 + 1pt line 描边 + 暖阴影 */
private fun Modifier.yiqiCard(): Modifier = this
    .shadow(elevation = 4.dp, shape = HomeCardShape)
    .clip(HomeCardShape)
    .background(AppColors.Surface)
    .border(1.dp, AppColors.Line, HomeCardShape)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onChildClick: (ChildItem) -> Unit = {},
    onAddChild: () -> Unit = {},
    onSearch: () -> Unit = {},
    onAllCourses: () -> Unit = {},
    onAllStudios: () -> Unit = {},
    onAllPosts: () -> Unit = {},
    onCourseClick: (CourseItem) -> Unit = {},
    onStudioClick: (StudioItem) -> Unit = {},
    onPostClick: (PostItem) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    if (uiState.loading && uiState.data.courses.isEmpty()) {
        LoadingView()
        return
    }

    val data = uiState.data

    Box(modifier = Modifier.fillMaxSize().background(AppColors.Bg)) {
        // 顶部渐变（对齐 iOS gradientView：360pt，locations [0, 0.7, 1]）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.verticalGradient(
                        0f to AppColors.Brand,
                        0.7f to AppColors.BrandLight,
                        1f to AppColors.Bg
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            // 导航栏标题（对齐 iOS：透明导航栏 + 白色「主页」17 semibold 居中）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "主页",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            // 搜索栏（固定，不随列表滚动；距导航栏 12）
            Spacer(modifier = Modifier.height(AppDimens.M))
            HomeSearchBar(onSearch = onSearch)

            AppPullRefreshBox(
                isRefreshing = uiState.loading,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 120.dp)
                ) {
                    item {
                        HomeHeroSection(
                            nickname = uiState.nickname,
                            children = data.children,
                            onChildClick = onChildClick,
                            onAddChild = onAddChild
                        )
                    }

                    if (data.announcements.isNotEmpty()) {
                        item { HomeNoticeBar(title = data.announcements.first().title) }
                    }

                    if (data.courses.isNotEmpty()) {
                        item { HomeSectionTitle(title = "为你推荐", moreText = "全部", onMore = onAllCourses) }
                        item { HomeCourseRow(courses = data.courses, onCourseClick = onCourseClick) }
                    }

                    if (data.studios.isNotEmpty()) {
                        item { HomeSectionTitle(title = "附近热门工作室", moreText = "更多", onMore = onAllStudios) }
                        items(data.studios.size) { index ->
                            HomeStudioRow(
                                item = data.studios[index],
                                onClick = { onStudioClick(data.studios[index]) }
                            )
                        }
                    }

                    if (data.posts.isNotEmpty()) {
                        item { HomeSectionTitle(title = "老师动态", moreText = "更多", onMore = onAllPosts) }
                        items(data.posts.size) { index ->
                            HomePostCard(
                                item = data.posts[index],
                                onClick = { onPostClick(data.posts[index]) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 搜索栏（对齐 iOS HomeSearchBar：高 44 / 白 15% / 圆角 14）

@Composable
private fun HomeSearchBar(onSearch: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.M)
            .height(44.dp)
            .clip(RoundedCornerShape(AppDimens.RadiusInput))
            .background(Color.White.copy(alpha = 0.15f))
            .clickable { onSearch() }
            .padding(horizontal = AppDimens.M),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = KubaiIcons.painter("search"),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(AppDimens.S))
        Text(
            text = "搜索课程、工作室、作品",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 14.sp
        )
    }
}

// MARK: - Hero（问候语 + 孩子进度卡）

@Composable
private fun HomeHeroSection(
    nickname: String,
    children: List<ChildItem>,
    onChildClick: (ChildItem) -> Unit,
    onAddChild: () -> Unit
) {
    val name = nickname.ifEmpty { "家长" }
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "早上好"
        in 12..17 -> "下午好"
        else -> "晚上好"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.M)
    ) {
        // 问候语（顶部 16）
        Spacer(modifier = Modifier.height(AppDimens.L))
        Text(
            text = "$greeting，$name",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        // 副标题（距问候语 16）
        Spacer(modifier = Modifier.height(AppDimens.L))
        Text(
            text = "让每一次创作，都被看见",
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 13.sp,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(AppDimens.M))

        if (children.isEmpty()) {
            NoChildCard(onClick = onAddChild)
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.M)
            ) {
                children.forEach { child ->
                    ChildProgressCard(item = child, onClick = { onChildClick(child) })
                }
                AddChildCard(onClick = onAddChild)
                // 末尾留白（对齐 iOS stack trailing 24）
                Spacer(modifier = Modifier.width(AppDimens.Xl))
            }
        }
    }
}

// MARK: - 孩子进度卡（对齐 iOS ChildProgressCard：无头像，名字/课种/进度/剩余）

@Composable
private fun ChildProgressCard(item: ChildItem, onClick: () -> Unit = {}) {
    val balance = item.mainBalance
    Column(
        modifier = Modifier
            .widthIn(min = 140.dp)
            .fillMaxHeight()
            .clip(HomeCardShape)
            .background(Color.White.copy(alpha = 0.18f))
            .clickable { onClick() }
            .padding(AppDimens.M)
    ) {
        Text(
            text = item.nickname,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(AppDimens.Xs))
        Text(
            text = balance?.courseText ?: "未报名课程",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (balance != null) {
            Spacer(modifier = Modifier.height(AppDimens.S))
            // 进度条（高 6）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((balance.progressPercent / 100f).coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.9f))
                )
            }
            Spacer(modifier = Modifier.height(AppDimens.S))
            Text(
                text = "剩余课时 ${balance.remainingLessons} 节 · 学期 ${balance.progressPercent}%",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Spacer(modifier = Modifier.height(AppDimens.S))
            Text(
                text = "暂无课程 · 去报名",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}

/** 管理孩子卡（白 18% + plus + 文案，宽 100） */
@Composable
private fun AddChildCard(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(100.dp)
            .fillMaxHeight()
            .heightIn(min = 88.dp)
            .clip(HomeCardShape)
            .background(Color.White.copy(alpha = 0.18f))
            .clickable { onClick() }
            .padding(AppDimens.M),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = KubaiIcons.painter("plus"),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(AppDimens.Xs))
        Text("管理孩子", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
    }
}

/** 无孩子提示卡（白 12% + 白色 30% 虚线边框，高 52） */
@Composable
private fun NoChildCard(onClick: () -> Unit) {
    val dashColor = Color.White.copy(alpha = 0.3f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = AppDimens.Xxl)
            .height(52.dp)
            .clip(HomeCardShape)
            .background(Color.White.copy(alpha = 0.12f))
            .drawBehind {
                drawRoundRect(
                    color = dashColor,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f
                        )
                    ),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                )
            }
            .clickable { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "添加孩子，开始记录成长",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.width(AppDimens.Xs))
        Icon(
            painter = KubaiIcons.painter("chevron-right"),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.size(8.dp)
        )
    }
}

// MARK: - 公告条（对齐 iOS HomeNoticeCard：megaphone 图标 clay 色）

@Composable
private fun HomeNoticeBar(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.M)
            .padding(top = AppDimens.L)
            .height(44.dp)
            .clip(RoundedCornerShape(AppDimens.RadiusInput))
            .background(AppColors.SurfaceAlt)
            .clickable { }
            .padding(start = AppDimens.CardInner, end = AppDimens.L),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = KubaiIcons.painter("megaphone"),
            contentDescription = null,
            tint = AppColors.Clay,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(AppDimens.M))
        Text(
            text = title,
            color = AppColors.Ink,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(AppDimens.M))
        Icon(
            painter = KubaiIcons.painter("chevron-right"),
            contentDescription = null,
            tint = AppColors.Muted,
            modifier = Modifier.size(8.dp)
        )
    }
}

// MARK: - 区块标题（对齐 iOS SectionHeaderView：17 semibold + 12「更多 ›」）

@Composable
private fun HomeSectionTitle(title: String, moreText: String, onMore: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.M)
            .padding(top = AppDimens.Xl)
            .height(32.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = AppColors.Ink,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$moreText ›",
            color = AppColors.Sub,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clickable { onMore() }
        )
    }
}

// MARK: - 为你推荐：课程横滑

@Composable
private fun HomeCourseRow(courses: List<CourseItem>, onCourseClick: (CourseItem) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AppDimens.M)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = AppDimens.M),
        horizontalArrangement = Arrangement.spacedBy(AppDimens.M)
    ) {
        courses.forEach { course ->
            CourseCard(item = course, onClick = { onCourseClick(course) })
        }
    }
}

/** 课程卡（对齐 iOS CourseCardView：148×200，封面 96 上圆角，标题最多两行，年龄标签 brand 底白字） */
@Composable
private fun CourseCard(item: CourseItem, onClick: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .width(148.dp)
            .height(200.dp)
            .yiqiCard()
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(topStart = AppDimens.RadiusCard, topEnd = AppDimens.RadiusCard))
                .background(AppColors.SurfaceAlt)
        ) {
            // 封面（默认图统一：米色底 + 居中 ki_image，与 iOS CourseCoverPlaceholderView 一致）
            CoverImage(
                cover = item.cover,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                iconSize = 26.dp
            )
            item.ageRangeText?.let { age ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(AppDimens.S)
                        .height(18.dp)
                        .widthIn(min = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(AppColors.Brand.copy(alpha = 0.85f))
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(age, color = Color.White, fontSize = 10.sp, maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(AppDimens.S))
        // 内容区占满剩余高度：标题最多两行贴顶，工作室 + 价格贴底（与 iOS 一致）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = AppDimens.M)
                .padding(bottom = AppDimens.M)
        ) {
            Text(
                text = item.title,
                color = AppColors.Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = item.studioName,
                color = AppColors.Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(AppDimens.S))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = item.pricePerLessonsText,
                    color = AppColors.Clay,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                item.originalPriceText?.let { original ->
                    Spacer(modifier = Modifier.width(AppDimens.Xs))
                    Text(
                        text = original,
                        color = AppColors.Muted,
                        fontSize = 10.sp,
                        textDecoration = TextDecoration.LineThrough,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// MARK: - 附近热门工作室（对齐 iOS StudioRowView：48 头像 + 名称/标签 + 「进店 ›」）

@Composable
private fun HomeStudioRow(item: StudioItem, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.M)
            .padding(top = AppDimens.M)
            .height(76.dp)
            .yiqiCard()
            .clickable { onClick() }
            .padding(horizontal = AppDimens.M),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TogetherAvatar(url = item.cover, name = item.name, size = 48.dp)
        Spacer(modifier = Modifier.width(AppDimens.M))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                color = AppColors.Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.rowMetaText,
                color = AppColors.Sub,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(AppDimens.S))
        // 进店按钮（brandSoft 底 + brand 字 + 圆角 12）
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(AppDimens.RadiusButton))
                .background(AppColors.BrandSoft)
                .clickable { onClick() }
                .padding(horizontal = AppDimens.M, vertical = 6.dp)
        ) {
            Text(
                text = "进店 ›",
                color = AppColors.Brand,
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

// MARK: - 老师动态（对齐 iOS PostCardView）

@Composable
private fun HomePostCard(item: PostItem, onClick: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppDimens.M)
            .padding(top = AppDimens.M)
            .yiqiCard()
            .clickable { onClick() }
            .padding(AppDimens.M)
    ) {
        // 头部：头像 + 名字 + 角色徽章 + 时间
        Row(verticalAlignment = Alignment.CenterVertically) {
            TogetherAvatar(url = item.authorAvatar, name = item.authorName, size = 36.dp)
            Spacer(modifier = Modifier.width(AppDimens.M))
            Text(
                text = item.authorName,
                color = AppColors.Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            if (item.roleText.isNotEmpty()) {
                Spacer(modifier = Modifier.width(AppDimens.Xs))
                Box(
                    modifier = Modifier
                        .height(16.dp)
                        .widthIn(min = 28.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(AppColors.BrandSoft)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(item.roleText, color = AppColors.Brand, fontSize = 10.sp, maxLines = 1)
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = item.createdAt.shortRelativeTime(),
                color = AppColors.Muted,
                fontSize = 11.sp,
                maxLines = 1
            )
        }

        // 正文
        if (item.bodyText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(AppDimens.S))
            Text(
                text = item.bodyText,
                color = AppColors.Ink,
                fontSize = 14.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 图片九宫格
        if (item.imageList.isNotEmpty()) {
            Spacer(modifier = Modifier.height(AppDimens.S))
            PostImageGrid(urls = item.imageList)
        }

        // 底部：点赞 / 评论 / 关联文案
        Spacer(modifier = Modifier.height(AppDimens.M))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = KubaiIcons.painter("heart"),
                contentDescription = null,
                tint = AppColors.Muted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(AppDimens.Xs))
            Text(item.likeText, color = AppColors.Muted, fontSize = 11.sp)
            Spacer(modifier = Modifier.width(AppDimens.L))
            Icon(
                painter = KubaiIcons.painter("message-circle"),
                contentDescription = null,
                tint = AppColors.Muted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(AppDimens.Xs))
            Text(item.commentText, color = AppColors.Muted, fontSize = 11.sp)
            Spacer(modifier = Modifier.weight(1f))
            // 关联文案：宝宝优先，其次课程
            val relation = item.child?.nickname?.takeIf { it.isNotEmpty() }?.let { "宝宝 · $it" }
                ?: item.course?.title?.takeIf { it.isNotEmpty() }?.let { "课程 · $it" }
            if (relation != null) {
                Text(
                    text = relation,
                    color = AppColors.Brand,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** 微信式九宫格（对齐 iOS PostImageGridView：单张 2/3 宽 4:3，多张方图，间距 6） */
@Composable
private fun PostImageGrid(urls: List<String>) {
    if (urls.isEmpty()) return
    if (urls.size == 1) {
        AsyncImage(
            model = resolveImageUrl(urls.first()),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth(2f / 3f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(AppDimens.RadiusTag))
        )
        return
    }
    val columns = if (urls.size == 4) 2 else minOf(urls.size, 3)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        urls.take(9).chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowItems.forEach { img ->
                    AsyncImage(
                        model = resolveImageUrl(img),
                        contentDescription = null,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(AppDimens.RadiusTag))
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
