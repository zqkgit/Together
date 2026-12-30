#!/usr/bin/env node
/**
 * Kubai Icons 统一图标资源层生成器（无第三方依赖）
 *
 * 唯一真源：kubai-line-manifest.json
 * 源 SVG   ：svg-line/*.svg（kubai-icons-static@0.39.1 / svg-line，MIT）
 *
 * 用法：
 *   node generate.js                       # 用仓库内 svg-line/ 重新生成两端资源与封装
 *   node generate.js --src /path/svg-line  # 从解包的 npm 静态包同步源 SVG 后再生成
 *
 * 产物：
 *   iOS     Assets.xcassets/KubaiIcons/ki_*.imageset/{Contents.json,ki_*.svg}
 *   iOS     Core/Design/KubaiIcon.swift
 *   Android res/drawable/ki_*.xml
 *   Android core/design/KubaiIcon.kt
 *
 * 处理规则（两端一致）：
 *   - 统一 24×24 viewport、线性描边 1.5px、圆头圆角；填充型小圆点保留 fill。
 *   - 源包的 defs / mask / g 只用于设计工具的「挖空」效果，Xcode SVG 与
 *     VectorDrawable 均不支持，统一剥离；这类图标（如 sliders）线条会与旋钮略有重叠。
 *   - currentColor → iOS #000000（template 渲染由 tintColor 上色）／Android #FF2B2621
 *     （Compose Icon 的 tint 可整体覆盖）。
 *   - 两端资源名恒为 ki_<name>（连字符转下划线），保证语义一一对应。
 */
const fs = require("fs");
const path = require("path");

const ROOT = __dirname;
const manifest = JSON.parse(fs.readFileSync(path.join(ROOT, "kubai-line-manifest.json"), "utf8"));
const SRC_DIR = path.join(ROOT, "svg-line");
const OUT = manifest.output;
const R = manifest.rendering;

function outPath(p) {
  return path.resolve(ROOT, p);
}
function write(p, content) {
  const full = outPath(p);
  fs.mkdirSync(path.dirname(full), { recursive: true });
  fs.writeFileSync(full, content, "utf8");
}
function resName(name) {
  return R.resourcePrefix + name.replace(/-/g, "_");
}
function swiftCase(name) {
  const parts = name.split("-");
  return parts[0] + parts.slice(1).map((s) => s.charAt(0).toUpperCase() + s.slice(1)).join("");
}
function upperCamel(name) {
  return name.split("-").map((s) => s.charAt(0).toUpperCase() + s.slice(1)).join("");
}

/** 解析 SVG：剥离 Xcode / VectorDrawable 都不支持的 defs、mask、g，只保留 path */
function parsePaths(svg) {
  const flat = svg
    .replace(/<defs>[\s\S]*?<\/defs>/g, "")
    .replace(/\s+mask="url\(#[^)]*\)"/g, "")
    .replace(/<\/?g[^>]*>/g, "");
  const out = [];
  for (const m of flat.matchAll(/<path\s+([^>]*?)\/>/g)) {
    const attrs = m[1];
    const d = (attrs.match(/\bd="([^"]*)"/) || [, ""])[1];
    if (!d) continue;
    const fill = (attrs.match(/\bfill="([^"]*)"/) || [, "none"])[1];
    out.push({ d, filled: fill !== "none" });
  }
  return out;
}

function iosSvg(paths) {
  const body = paths
    .map((p) =>
      p.filled
        ? `  <path d="${p.d}" fill="${R.ink}"/>`
        : `  <path d="${p.d}" fill="none" stroke="${R.ink}" stroke-width="${R.strokeWidth}" stroke-linecap="round" stroke-linejoin="round"/>`
    )
    .join("\n");
  return `<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="${manifest.source.viewBox}" fill="none">\n${body}\n</svg>\n`;
}

function contentsJson(filename) {
  return JSON.stringify(
    {
      images: [{ filename, idiom: "universal" }],
      info: { author: "xcode", version: 1 },
      properties: {
        "template-rendering-intent": "template",
        "preserves-vector-representation": R.preservesVectorRepresentation
      }
    },
    null,
    2
  ) + "\n";
}

function androidVector(paths) {
  const body = paths
    .map((p) => {
      if (p.filled) {
        return `    <path\n        android:pathData="${p.d}"\n        android:fillColor="${R.androidInk}" />`;
      }
      return `    <path\n        android:pathData="${p.d}"\n        android:fillColor="@android:color/transparent"\n        android:strokeColor="${R.androidInk}"\n        android:strokeWidth="${R.strokeWidth}"\n        android:strokeLineCap="round"\n        android:strokeLineJoin="round" />`;
    })
    .join("\n");
  return `<?xml version="1.0" encoding="utf-8"?>\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="24dp"\n    android:height="24dp"\n    android:viewportWidth="24"\n    android:viewportHeight="24">\n${body}\n</vector>\n`;
}

function swiftWrapper() {
  const cases = manifest.icons.map((n) => `        case ${swiftCase(n)} = "${resName(n)}"`).join("\n");
  const aliases = Object.entries(manifest.iosSymbols)
    .map(([k, v]) => `            "${k}": "${resName(v)}"`)
    .join(",\n");
  return `// 自动生成，请勿手工修改 —— 运行 node Together-icons/generate.js 重新生成
// 图标来源：Kubai Icons ${manifest.source.version} / ${manifest.source.style}（MIT）
import UIKit

/// iOS / Android 共用的 Kubai 线性图标资源层。
/// Assets.xcassets/KubaiIcons 下的 imageset 以 template 渲染，可直接用 tintColor 上色。
enum KubaiIcon {
    enum Name: String {
${cases}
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
${aliases}
    ]
}
`;
}

function kotlinWrapper() {
  const vals = manifest.icons
    .map((n) => `    @DrawableRes val ${upperCamel(n)}: Int = R.drawable.${resName(n)}`)
    .join("\n");
  const nameMap = manifest.icons.map((n) => `            "${n}" to R.drawable.${resName(n)}`).join(",\n");
  const materialMap = Object.entries(manifest.materialIcons)
    .map(([k, v]) => `            "${k}" to R.drawable.${resName(v)}`)
    .join(",\n");
  return `// 自动生成，请勿手工修改 —— 运行 node Together-icons/generate.js 重新生成
// 图标来源：Kubai Icons ${manifest.source.version} / ${manifest.source.style}（MIT）
package com.together.app.core.design

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.together.app.R

// iOS / Android 共用的 Kubai 线性图标资源层。
// VectorDrawable 内部为 ink 色，Compose Icon(..., tint = ...) 可整体着色。
object KubaiIcons {
${vals}

    private val byName: Map<String, Int> = mapOf(
${nameMap}
    )

    /// 旧 Material 图标名 → Kubai 图标，便于逐步替换现有调用
    private val byMaterial: Map<String, Int> = mapOf(
${materialMap}
    )

    @DrawableRes
    fun resId(name: String): Int? = byName[name]

    @DrawableRes
    fun resIdForMaterial(name: String): Int? = byMaterial[name]

    @Composable
    fun painter(name: String): Painter = painterResource(id = resId(name) ?: R.drawable.ki_circle)
}
`;
}

// --- 可选：从解包的 npm 静态包同步源 SVG ---
const srcIdx = process.argv.indexOf("--src");
if (srcIdx > -1 && process.argv[srcIdx + 1]) {
  const external = process.argv[srcIdx + 1];
  fs.mkdirSync(SRC_DIR, { recursive: true });
  for (const name of manifest.icons) {
    const file = path.join(external, name + ".svg");
    if (!fs.existsSync(file)) throw new Error("缺少源 SVG: " + file);
    fs.copyFileSync(file, path.join(SRC_DIR, name + ".svg"));
  }
  console.log(`已同步 ${manifest.icons.length} 个源 SVG 到 svg-line/`);
}

// --- 生成 ---
let assets = 0;
let drawables = 0;
let filledCount = 0;
for (const name of manifest.icons) {
  const src = path.join(SRC_DIR, name + ".svg");
  if (!fs.existsSync(src)) throw new Error("缺少源 SVG: " + src + "\n请先执行: node generate.js --src /path/to/svg-line");
  const paths = parsePaths(fs.readFileSync(src, "utf8"));
  if (!paths.length) throw new Error("无可用 path: " + name);
  filledCount += paths.filter((p) => p.filled).length;

  const filename = resName(name) + ".svg";
  write(`${OUT.iosAssets}/${resName(name)}.imageset/Contents.json`, contentsJson(filename));
  write(`${OUT.iosAssets}/${resName(name)}.imageset/${filename}`, iosSvg(paths));
  assets++;

  write(`${OUT.androidDrawables}/${resName(name)}.xml`, androidVector(paths));
  drawables++;
}

write(OUT.iosWrapper, swiftWrapper());
write(OUT.androidWrapper, kotlinWrapper());

console.log(`iOS imageset : ${assets}`);
console.log(`Android vector drawable : ${drawables}`);
console.log(`填充型 path : ${filledCount}`);
console.log(`封装 : ${OUT.iosWrapper} / ${OUT.androidWrapper}`);
