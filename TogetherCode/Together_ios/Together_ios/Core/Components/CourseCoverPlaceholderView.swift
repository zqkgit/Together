//
//  CourseCoverPlaceholderView.swift
//  Together_ios
//
//  图片类封面占位（双端统一）：米色底 + 居中 Kubai 线性图标
//  课程用 ki_image、工作室用 ki_store、老师用 ki_user_round，
//  替代此前直接把模板图塞进 scaleAspectFill 的 UIImageView（会被拉伸变形）
//

import UIKit
import SnapKit

final class CourseCoverPlaceholderView: UIView {

    private let iconView = UIImageView()

    /// - Parameters:
    ///   - icon: Kubai 图标（课程传 .image，工作室 .store，老师 .userRound）
    ///   - iconSize: 图标边长
    ///   - cornerRadius: 需要自带圆角时传入（外层已裁切可传 0）
    init(icon: KubaiIcon.Name = .image, iconSize: CGFloat = 24, cornerRadius: CGFloat = 0) {
        super.init(frame: .zero)

        backgroundColor = Theme.Color.surfaceAlt
        clipsToBounds = true
        if cornerRadius > 0 { layer.cornerRadius = cornerRadius }

        iconView.image = KubaiIcon.image(icon)
        iconView.tintColor = Theme.Color.muted.withAlphaComponent(0.45)
        iconView.contentMode = .scaleAspectFit
        addSubview(iconView)
        iconView.snp.makeConstraints {
            $0.center.equalToSuperview()
            $0.width.height.equalTo(iconSize)
        }
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) has not been implemented") }
}
