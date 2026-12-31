package com.together.app.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// MARK: - 课程详情

@Serializable
data class CourseDetail(
    @SerialName("course_id") val courseId: String = "",
    @SerialName("title") val title: String = "",
    @SerialName("cover") val cover: String? = null,
    @SerialName("intro") val intro: String? = null,
    @SerialName("price") val price: Int = 0,
    @SerialName("original_price") val originalPrice: Int? = null,
    @SerialName("rating") val rating: Double? = null,
    @SerialName("sales") val sales: Int? = null,
    @SerialName("age_min") val ageMin: Int? = null,
    @SerialName("age_max") val ageMax: Int? = null,
    @SerialName("total_lessons") val totalLessons: Int? = null,
    @SerialName("lesson_minutes") val lessonMinutes: Int? = null,
    @SerialName("class_size") val classSize: Int? = null,
    @SerialName("duration_min") val durationMin: Int? = null,
    @SerialName("tags") val tags: List<String>? = null,
    @SerialName("images") val images: List<String>? = null,
    @SerialName("studio") val studio: CourseStudio? = null,
    @SerialName("teacher") val teacher: CourseTeacher? = null,
    @SerialName("packages") val packages: List<PackageItem>? = null,
    @SerialName("classes") val classes: List<CourseClassItem>? = null,
    @SerialName("lessons") val lessons: List<CourseLesson>? = null,
    @SerialName("reviews") val reviews: List<CourseReviewItem>? = null,
    @SerialName("schedule") val schedule: List<CourseScheduleSummary>? = null
) {
    val priceText: String get() = if (price > 0) price.fenToYuanText() else "价格咨询"
    val ratingText: String
        get() {
            val r = rating ?: return "新课程"
            return if (r > 0) String.format("%.1f", r) else "新课程"
        }
    val ageRangeText: String?
        get() {
            val min = ageMin
            val max = ageMax
            if (min != null && max != null && max > min) return "${min}-${max}岁"
            if (min != null) return "${min}岁+"
            if (max != null) return "${max}岁以内"
            return null
        }
    /** 班型标签「小班 N 人」 */
    val classSizeText: String?
        get() {
            val s = classSize ?: return null
            return if (s > 0) "小班 ${s}人" else null
        }
    /** 标签行（年龄 · 班型） */
    val tagTexts: List<String>
        get() = listOfNotNull(ageRangeText, classSizeText)
    /** 课时标题行「1. xxx」；无课时数据返回 null */
    val lessonTitles: List<String>?
        get() {
            val ls = lessons ?: return null
            if (ls.isEmpty()) return null
            return ls.sortedBy { it.lessonNo ?: 0 }
                .map { l -> "${l.lessonNo ?: 0}. ${l.title?.takeIf { it.isNotEmpty() } ?: "第${l.lessonNo ?: 0}课"}" }
        }
    /** 副标题：机构 · 总课时 */
    val subtitleText: String
        get() {
            val parts = mutableListOf<String>()
            studio?.name?.takeIf { it.isNotEmpty() }?.let { parts.add(it) }
            totalLessons?.takeIf { it > 0 }?.let { parts.add("$it 课时") }
            return parts.joinToString(" · ")
        }
    val studioName: String get() = studio?.name ?: ""
    val teacherName: String get() = teacher?.realName ?: ""
}

/** 课程课时（详情页课时安排） */
@Serializable
data class CourseLesson(
    @SerialName("lesson_id") val lessonId: String? = null,
    @SerialName("lesson_no") val lessonNo: Int? = null,
    @SerialName("title") val title: String? = null
)

// MARK: - 课程套餐

@Serializable
data class PackageItem(
    @SerialName("package_id") val packageId: String = "",
    @SerialName("title") val title: String = "",
    @SerialName("lessons") val lessons: Int = 0,
    @SerialName("price") val price: Int = 0,
    @SerialName("original_price") val originalPrice: Int? = null,
    @SerialName("status") val status: Int = 1,
    @SerialName("sort_order") val sortOrder: Int? = null
) {
    val priceText: String get() = price.fenToYuanText()
    val originalPriceText: String?
        get() {
            val op = originalPrice ?: return null
            return if (op > price) op.fenToYuanText() else null
        }
    val perLessonText: String
        get() = if (lessons > 0) "¥${String.format("%.1f", price / 100.0 / lessons)}/节" else priceText
    val descText: String get() = "${lessons}节 · ${priceText}"
}

// MARK: - 课程班级

@Serializable
data class CourseClassItem(
    @SerialName("class_id") val classId: String = "",
    @SerialName("name") val name: String? = null,
    @SerialName("course_id") val courseId: String? = null,
    @SerialName("course_title") val courseTitle: String? = null,
    @SerialName("teacher_id") val teacherId: String? = null,
    @SerialName("teacher_name") val teacherName: String? = null,
    @SerialName("studio_id") val studioId: String? = null,
    @SerialName("studio_name") val studioName: String? = null,
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("time") val time: String? = null,
    @SerialName("capacity") val capacity: Int = 0,
    @SerialName("enrolled") val enrolled: Int = 0,
    @SerialName("status") val status: Int = 1
) {
    /** 班级名（对齐 iOS `name ?? "未命名班级"`） */
    val displayName: String get() = name?.takeIf { it.isNotEmpty() } ?: "未命名班级"

    val remainingSlots: Int get() = (capacity - enrolled).coerceAtLeast(0)

    /** 满员：capacity 未知（0/null）时视为未满，对齐 iOS isFull */
    val isFull: Boolean get() = capacity > 0 && enrolled >= capacity

    val seatText: String get() = if (capacity > 0) "$enrolled/$capacity" else ""

    /** 副标题：老师 · 时段 · 人数（对齐 iOS CourseClassItem.subtitleText） */
    val subtitleText: String
        get() {
            val parts = mutableListOf<String>()
            teacherName?.takeIf { it.isNotEmpty() }?.let { parts.add(it) }
            parts.add(time?.takeIf { it.isNotEmpty() } ?: "时间待定")
            if (capacity > 0) parts.add(seatText)
            return parts.joinToString(" · ")
        }
}

// MARK: - 课程评价

@Serializable
data class CourseReviewItem(
    @SerialName("review_id") val reviewId: String = "",
    @SerialName("course_id") val courseId: String? = null,
    @SerialName("course_title") val courseTitle: String? = null,
    @SerialName("child_id") val childId: String? = null,
    @SerialName("child_name") val childName: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("nickname") val nickname: String = "",
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("rating") val rating: Int = 0,
    @SerialName("content") val content: String = "",
    @SerialName("images") val images: List<String>? = null,
    @SerialName("reply_content") val replyContent: String? = null,
    @SerialName("teacher_reply_content") val teacherReplyContent: String? = null,
    @SerialName("created_at") val createdAt: String? = null
) {
    val timeText: String get() = createdAt.shortRelativeTime()
    val authorName: String get() = nickname.takeIf { it.isNotEmpty() } ?: "艺启家长"
}

// MARK: - 我的课程

@Serializable
data class MyCourseItem(
    @SerialName("balance_id") val balanceId: String = "",
    @SerialName("child_id") val childId: String? = null,
    @SerialName("child_name") val childName: String? = null,
    @SerialName("course_id") val courseId: String = "",
    @SerialName("course_title") val courseTitle: String = "",
    @SerialName("course_cover") val courseCover: String? = null,
    @SerialName("studio_id") val studioId: String? = null,
    @SerialName("studio_name") val studioName: String? = null,
    @SerialName("teacher_id") val teacherId: String? = null,
    @SerialName("teacher_name") val teacherName: String? = null,
    @SerialName("total_lessons") val totalLessons: Int = 0,
    @SerialName("consumed_lessons") val consumedLessons: Int = 0,
    @SerialName("remaining_lessons") val remainingLessons: Int = 0,
    @SerialName("percent") val percent: Int = 0,
    @SerialName("valid_from") val validFrom: String? = null,
    @SerialName("valid_to") val validTo: String? = null,
    @SerialName("status") val status: Int = 1,
    @SerialName("status_text") val statusText: String? = null,
    @SerialName("next_lesson") val nextLesson: NextLessonItem? = null
) {
    val progressPercent: Int
        get() = if (totalLessons > 0) minOf(100, (consumedLessons * 100 / totalLessons)) else 0
    val progressText: String get() = "已上 $consumedLessons/$totalLessons 节"
    val validText: String?
        get() {
            val from = validFrom?.take(10) ?: return null
            val to = validTo?.take(10) ?: return null
            return "有效期 $from ~ $to"
        }
    /** 机构 · 老师（老师缺失时只显示机构） */
    val studioTeacherText: String
        get() {
            val studio = studioName?.takeIf { it.isNotEmpty() }
            val teacher = teacherName?.takeIf { it.isNotEmpty() && it != "-" }
            return if (studio != null && teacher != null) "$studio·$teacher" else studio ?: "未知机构"
        }
    /** 下次课文案 */
    val nextLessonText: String
        get() {
            val next = nextLesson ?: return "待开课"
            val date = next.lessonDate?.takeIf { it.isNotEmpty() } ?: return "待开课"
            val wd = date.weekdayText()
            return "${wd} ${next.startTime ?: ""}".trim()
        }
}

@Serializable
data class NextLessonItem(
    @SerialName("schedule_id") val scheduleId: String? = null,
    @SerialName("lesson_date") val lessonDate: String? = null,
    @SerialName("start_time") val startTime: String? = null,
    @SerialName("end_time") val endTime: String? = null
)

// MARK: - 课程排课

@Serializable
data class CourseScheduleSummary(
    @SerialName("schedule_id") val scheduleId: String = "",
    @SerialName("class_id") val classId: String? = null,
    @SerialName("class_title") val classTitle: String? = null,
    @SerialName("lesson_no") val lessonNo: Int = 0,
    @SerialName("total_lessons") val totalLessons: Int? = null,
    @SerialName("lesson_date") val lessonDate: String? = null,
    @SerialName("start_time") val startTime: String? = null,
    @SerialName("end_time") val endTime: String? = null,
    @SerialName("status") val status: Int = 0,
    @SerialName("status_text") val statusText: String? = null,
    @SerialName("teacher_name") val teacherName: String? = null,
    @SerialName("studio_name") val studioName: String? = null
) {
    val dateText: String
        get() {
            val d = lessonDate?.take(10) ?: return ""
            val wd = lessonDate.weekdayText()
            return if (wd.isNotEmpty()) "$d $wd" else d
        }
    val timeText: String
        get() {
            val s = startTime?.take(5) ?: return ""
            val e = endTime?.take(5) ?: return s
            return "$s - $e"
        }
    val lessonText: String
        get() {
            val t = totalLessons ?: return "第${lessonNo}节"
            return "第${lessonNo}/$t 节"
        }
}

// MARK: - 课时进度（课程学习页）

@Serializable
data class CourseScheduleItem(
    @SerialName("schedule_id") val scheduleId: String? = null,
    @SerialName("class_id") val classId: String? = null,
    @SerialName("lesson_no") val lessonNo: Int = 0,
    @SerialName("lesson_title") val lessonTitle: String? = null,
    @SerialName("lesson_date") val lessonDate: String? = null,
    @SerialName("start_time") val startTime: String? = null,
    @SerialName("end_time") val endTime: String? = null,
    /** 0 待上 / 1 已上 / 2 今天 / 3 待排课 */
    @SerialName("status") val status: Int = 0,
    /** 请假状态：0 无 / 1 待处理 / 2 已同意 / 3 已婉拒 / 4 已取消 */
    @SerialName("leave_status") val leaveStatus: Int = 0
) {
    val titleText: String
        get() {
            val t = lessonTitle?.takeIf { it.isNotEmpty() && it != "第${lessonNo}课" }
            return if (t != null) "第${lessonNo}课·$t" else "第${lessonNo}课"
        }
    val dateText: String get() = lessonDate?.takeIf { it.length >= 10 }?.substring(5, 10) ?: ""
    val timeText: String get() = startTime?.take(5) ?: ""
}

@Serializable
data class CourseStudySummary(
    @SerialName("child_id") val childId: String? = null,
    @SerialName("child_name") val childName: String? = null,
    @SerialName("course_id") val courseId: String? = null,
    @SerialName("course_title") val courseTitle: String? = null,
    @SerialName("course_cover") val courseCover: String? = null,
    @SerialName("class_id") val classId: String? = null,
    @SerialName("studio_name") val studioName: String? = null,
    @SerialName("teacher_name") val teacherName: String? = null,
    @SerialName("total_lessons") val totalLessons: Int = 0,
    @SerialName("consumed_lessons") val consumedLessons: Int = 0,
    @SerialName("remaining_lessons") val remainingLessons: Int = 0,
    @SerialName("scheduled_count") val scheduledCount: Int? = null,
    @SerialName("pending_lessons") val pendingLessons: Int? = null,
    @SerialName("list") val list: List<CourseScheduleItem> = emptyList()
) {
    /** 机构 · 老师 */
    val studioTeacherText: String
        get() {
            val studio = studioName?.takeIf { it.isNotEmpty() }
            val teacher = teacherName?.takeIf { it.isNotEmpty() && it != "-" }
            return if (studio != null && teacher != null) "$studio·$teacher" else studio ?: "未知机构"
        }
}

// MARK: - 请假

@Serializable
data class LeaveRequest(
    @SerialName("schedule_id") val scheduleId: String = "",
    @SerialName("child_id") val childId: String = "",
    @SerialName("reason") val reason: String = ""
)