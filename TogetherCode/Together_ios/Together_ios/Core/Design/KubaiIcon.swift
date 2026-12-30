// 自动生成，请勿手工修改 —— 运行 node Together-icons/generate.js 重新生成
// 图标来源：Kubai Icons 0.39.1 / svg-line（MIT）
import UIKit

/// iOS / Android 共用的 Kubai 线性图标资源层。
/// Assets.xcassets/KubaiIcons 下的 imageset 以 template 渲染，可直接用 tintColor 上色。
enum KubaiIcon {
    enum Name: String {
        case home = "ki_home"
        case compass = "ki_compass"
        case search = "ki_search"
        case plus = "ki_plus"
        case x = "ki_x"
        case check = "ki_check"
        case chevronRight = "ki_chevron_right"
        case chevronDown = "ki_chevron_down"
        case chevronLeft = "ki_chevron_left"
        case arrowLeft = "ki_arrow_left"
        case arrowRight = "ki_arrow_right"
        case arrowUp = "ki_arrow_up"
        case arrowDown = "ki_arrow_down"
        case moreHorizontal = "ki_more_horizontal"
        case moreVertical = "ki_more_vertical"
        case menu = "ki_menu"
        case settings = "ki_settings"
        case list = "ki_list"
        case user = "ki_user"
        case users = "ki_users"
        case userRound = "ki_user_round"
        case userPlus = "ki_user_plus"
        case userCheck = "ki_user_check"
        case userX = "ki_user_x"
        case userCog = "ki_user_cog"
        case userPen = "ki_user_pen"
        case userRoundPen = "ki_user_round_pen"
        case usersRound = "ki_users_round"
        case circle = "ki_circle"
        case circlePlus = "ki_circle_plus"
        case circleCheck = "ki_circle_check"
        case circleX = "ki_circle_x"
        case circleAlert = "ki_circle_alert"
        case circleHelp = "ki_circle_help"
        case triangleAlert = "ki_triangle_alert"
        case info = "ki_info"
        case graduationCap = "ki_graduation_cap"
        case school = "ki_school"
        case baby = "ki_baby"
        case book = "ki_book"
        case bookOpen = "ki_book_open"
        case bookOpenText = "ki_book_open_text"
        case bookmark = "ki_bookmark"
        case bookmarkCheck = "ki_bookmark_check"
        case calendar = "ki_calendar"
        case calendarDays = "ki_calendar_days"
        case calendarCheck = "ki_calendar_check"
        case calendarClock = "ki_calendar_clock"
        case calendarRange = "ki_calendar_range"
        case clock = "ki_clock"
        case palette = "ki_palette"
        case brush = "ki_brush"
        case image = "ki_image"
        case camera = "ki_camera"
        case headphones = "ki_headphones"
        case inbox = "ki_inbox"
        case fileText = "ki_file_text"
        case clipboardList = "ki_clipboard_list"
        case clipboardCheck = "ki_clipboard_check"
        case receipt = "ki_receipt"
        case notebookPen = "ki_notebook_pen"
        case pencil = "ki_pencil"
        case pencilLine = "ki_pencil_line"
        case squarePen = "ki_square_pen"
        case messageCircle = "ki_message_circle"
        case messageSquare = "ki_message_square"
        case mail = "ki_mail"
        case bell = "ki_bell"
        case bellRing = "ki_bell_ring"
        case bellDot = "ki_bell_dot"
        case send = "ki_send"
        case share2 = "ki_share_2"
        case megaphone = "ki_megaphone"
        case heart = "ki_heart"
        case star = "ki_star"
        case gift = "ki_gift"
        case sparkles = "ki_sparkles"
        case wifi = "ki_wifi"
        case wifiOff = "ki_wifi_off"
        case mapPin = "ki_map_pin"
        case mapPinOff = "ki_map_pin_off"
        case map = "ki_map"
        case scanLine = "ki_scan_line"
        case scanner = "ki_scanner"
        case qrCode = "ki_qr_code"
        case wallet = "ki_wallet"
        case creditCard = "ki_credit_card"
        case banknote = "ki_banknote"
        case coins = "ki_coins"
        case landmark = "ki_landmark"
        case shoppingCart = "ki_shopping_cart"
        case store = "ki_store"
        case lock = "ki_lock"
        case keyRound = "ki_key_round"
        case shieldCheck = "ki_shield_check"
        case eye = "ki_eye"
        case eyeOff = "ki_eye_off"
        case upload = "ki_upload"
        case download = "ki_download"
        case undo = "ki_undo"
        case rotateCw = "ki_rotate_cw"
        case rotateCcw = "ki_rotate_ccw"
        case filter = "ki_filter"
        case copy = "ki_copy"
        case trash = "ki_trash"
        case briefcase = "ki_briefcase"
        case presentation = "ki_presentation"
        case sliders = "ki_sliders"
        case layoutGrid = "ki_layout_grid"
        case chartLine = "ki_chart_line"
        case chartBar = "ki_chart_bar"
        case phone = "ki_phone"
        case tabletSmartphone = "ki_tablet_smartphone"
        case building = "ki_building"
    }

    /// 取模板图（推荐：交给 UIImageView.tintColor 着色）
    static func image(_ name: Name) -> UIImage? {
        UIImage(named: name.rawValue)?.withRenderingMode(.alwaysTemplate)
    }

    static func image(named rawValue: String) -> UIImage? {
        guard let name = Name(rawValue: rawValue) else { return nil }
        return image(name)
    }

    /// 生成已着色的 UIImageView（24pt，等比缩放）
    static func imageView(
        _ name: Name,
        size: CGFloat = 24,
        tint: UIColor = .label
    ) -> UIImageView {
        let view = UIImageView(image: image(name))
        view.tintColor = tint
        view.contentMode = .scaleAspectFit
        view.translatesAutoresizingMaskIntoConstraints = false
        NSLayoutConstraint.activate([
            view.widthAnchor.constraint(equalToConstant: size),
            view.heightAnchor.constraint(equalToConstant: size)
        ])
        return view
    }

    /// 旧 SF Symbol 语义 → Kubai 图标，便于逐步替换现有调用
    static func name(forSymbol symbol: String) -> Name? {
        guard let raw = symbolMap[symbol] else { return nil }
        return Name(rawValue: raw)
    }

    /// 直接由旧 SF Symbol 名取模板图（兜底用；新代码推荐 image(Name) / image(named:)）
    static func image(forSymbol symbol: String) -> UIImage? {
        name(forSymbol: symbol).flatMap { image($0) }
    }

    private static let symbolMap: [String: String] = [
            "bell": "ki_bell",
            "book": "ki_book",
            "book.closed": "ki_book",
            "book.closed.fill": "ki_book",
            "bookmark": "ki_bookmark",
            "bookmark.fill": "ki_bookmark",
            "bubble.left": "ki_message_square",
            "bubble.right": "ki_message_circle",
            "building.2": "ki_building",
            "building.2.crop.circle": "ki_building",
            "building.2.fill": "ki_building",
            "calendar": "ki_calendar",
            "camera": "ki_camera",
            "camera.fill": "ki_camera",
            "checkmark.circle": "ki_circle_check",
            "checkmark.circle.fill": "ki_circle_check",
            "chevron.down": "ki_chevron_down",
            "chevron.right": "ki_chevron_right",
            "circle": "ki_circle",
            "clock.fill": "ki_clock",
            "ellipsis": "ki_more_horizontal",
            "exclamationmark.triangle.fill": "ki_triangle_alert",
            "gearshape": "ki_settings",
            "graduationcap.fill": "ki_graduation_cap",
            "heart": "ki_heart",
            "heart.fill": "ki_heart",
            "info.circle.fill": "ki_info",
            "keyboard.chevron.compact.down": "ki_chevron_down",
            "location.slash": "ki_map_pin_off",
            "magnifyingglass": "ki_search",
            "map.fill": "ki_map",
            "mappin.and.ellipse": "ki_map_pin",
            "megaphone.fill": "ki_megaphone",
            "paintbrush.pointed.fill": "ki_brush",
            "paintpalette.fill": "ki_palette",
            "paperplane.fill": "ki_send",
            "person.badge.key": "ki_key_round",
            "person.badge.plus": "ki_user_plus",
            "person.circle": "ki_user_round",
            "person.crop.circle": "ki_user_round",
            "person.crop.circle.fill": "ki_user_round",
            "person.fill": "ki_user",
            "phone": "ki_phone",
            "photo": "ki_image",
            "photo.fill": "ki_image",
            "photo.on.rectangle": "ki_image",
            "plus": "ki_plus",
            "plus.circle.fill": "ki_circle_plus",
            "storefront.fill": "ki_store",
            "tag": "ki_sparkles",
            "tag.fill": "ki_sparkles",
            "tray": "ki_inbox",
            "wifi.exclamationmark": "ki_wifi_off",
            "xmark": "ki_x",
            "xmark.circle.fill": "ki_circle_x"
    ]
}
