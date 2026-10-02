import os
import sys
from collections import deque
from PIL import Image, ImageFilter, ImageDraw

# 保证控制台 UTF-8 输出
sys.stdout.reconfigure(encoding='utf-8')

def extract_and_generate_brand():
    """
    基于 AI 高清原生渲染的 S 徽标母图，执行纯净透明通道剥离与全端资产分发。
    核心算法：
    1. 连通域漫水填充 (Flood-fill)：从外部四角注入，精准阻断在主体外部，严密保护中心内嵌纯白代码符号 </>;
    2. 亚像素抗锯齿平滑 (Subpixel Anti-aliasing)：消除硬边缘锯齿与白边残留；
    3. 生成 1024x1024 超椭圆 HyperOS 白玉微晶母版；
    4. 调用 distribute_hyperos_brand.py 完成全端 Android mipmap 与 Web PWA 无损分发。
    """
    src_path = r'C:\Users\83836\.gemini\antigravity-ide\brain\1dab9b71-bd2d-4f67-91b5-6bc4337ed632\hyperos_s_ribbon_1790947573060.jpg'
    if not os.path.exists(src_path):
        raise FileNotFoundError(f"找不到渲染源文件: {src_path}")

    print("1. 正在读取 AI 渲染高清母版...")
    img = Image.open(src_path).convert('RGB')
    w, h = img.size

    # 1. 识别潜在背景像素（纯白、浅灰白及底部极淡弥散阴影）
    bin_img = Image.new('L', (w, h), 0)
    bin_pixels = bin_img.load()
    img_pixels = img.load()

    for y in range(h):
        for x in range(w):
            r, g, b = img_pixels[x, y]
            chroma = max(r, g, b) - min(r, g, b)
            brightness = (r + g + b) / 3.0
            # S 主体于 y=828 处结束，y >= 830 为地面投影及弥散脏斑区，一律识别为背景进行剥离
            is_bottom_shadow = (y >= 830)
            if (brightness > 240 and chroma < 18) or is_bottom_shadow:
                bin_pixels[x, y] = 255

    # 2. 外部连通域漫水填充（保护中心内嵌白色代码符号）
    print("2. 执行连通域边界分析，保护中心代码符号 </>...")
    visited = set()
    q = deque()
    # 将四边边缘所有候选背景点入队
    for x in range(w):
        if bin_pixels[x, 0] == 255: q.append((x, 0)); visited.add((x, 0))
        if bin_pixels[x, h-1] == 255: q.append((x, h-1)); visited.add((x, h-1))
    for y in range(h):
        if bin_pixels[0, y] == 255: q.append((0, y)); visited.add((0, y))
        if bin_pixels[w-1, y] == 255: q.append((w-1, y)); visited.add((w-1, y))

    bg_mask = Image.new('L', (w, h), 255) # 255 为保留前景，0 为透明背景
    bg_pixels = bg_mask.load()

    while q:
        cx, cy = q.popleft()
        bg_pixels[cx, cy] = 0
        for dx, dy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
            nx, ny = cx + dx, cy + dy
            if 0 <= nx < w and 0 <= ny < h and (nx, ny) not in visited:
                if bin_pixels[nx, ny] == 255:
                    visited.add((nx, ny))
                    q.append((nx, ny))

    # 显式物理安全截断：强制清零 y >= 830 区域所有残留脏像素（确保 100% 纯净度）
    for y in range(830, h):
        for x in range(w):
            bg_pixels[x, y] = 0

    # 3. 亚像素抗锯齿高斯羽化
    print("3. 应用亚像素抗锯齿平滑，消除毛刺与白边...")
    smooth_mask = bg_mask.filter(ImageFilter.GaussianBlur(radius=0.9))

    rgba = img.convert('RGBA')
    rgba.putalpha(smooth_mask)

    # 保存纯净透明 S 标志
    os.makedirs('docs/assets', exist_ok=True)
    out_s_path = 'docs/assets/glass_neon_s.png'
    rgba.save(out_s_path, 'PNG', optimize=True)
    print(f"  ✓ 纯净透明主体已保存: {out_s_path}")

    # 4. 构建 1024x1024 HyperOS 3D 磨砂微拟态白玉旗舰完整母版
    print("4. 构建 1024x1024 HyperOS 3D 磨砂微拟态白玉旗舰完整图标...")
    canvas_sz = 1024
    s_bbox = rgba.getbbox()
    s_cropped = rgba.crop(s_bbox)

    # 1. 超椭圆基础轮廓遮罩
    mask = Image.new('L', (canvas_sz, canvas_sz), 0)
    mask_draw = ImageDraw.Draw(mask)
    mask_draw.rounded_rectangle([32, 32, canvas_sz - 32, canvas_sz - 32], radius=220, fill=255)

    # 2. 对角线 45° 环境光磨砂白玉基底 (#FFFFFF 阳光面 -> #EDF2F7 中间过渡 -> #DFE7F2 阴影面)
    grad_layer = Image.new('RGBA', (canvas_sz, canvas_sz), (0, 0, 0, 0))
    g_draw = ImageDraw.Draw(grad_layer)
    for y in range(canvas_sz):
        for x in range(0, canvas_sz, 4):
            t = (x + y) / (2.0 * canvas_sz)
            r = int(255 * (1 - t) + 225 * t)
            g = int(255 * (1 - t) + 234 * t)
            b = int(255 * (1 - t) + 245 * t)
            g_draw.rectangle([x, y, x + 3, y], fill=(r, g, b, 255))
    grad_layer.putalpha(mask)

    # 3. 四周边缘 3D 实体倒角微拟态内陷柔阴影 (营造磨砂实体厚度)
    inner_shadow = Image.new('RGBA', (canvas_sz, canvas_sz), (0, 0, 0, 0))
    is_draw = ImageDraw.Draw(inner_shadow)
    is_draw.rounded_rectangle([32, 32, canvas_sz - 32, canvas_sz - 32], radius=220, outline=(148, 163, 184, 90), width=18)
    inner_shadow = inner_shadow.filter(ImageFilter.GaussianBlur(radius=16))
    inner_shadow.putalpha(mask)

    # 4. 中心双色极光漫射光床 (托举 S 标志的蓝紫反光，呈现磨砂玻璃折射)
    glow_bed = Image.new('RGBA', (canvas_sz, canvas_sz), (0, 0, 0, 0))
    gl_draw = ImageDraw.Draw(glow_bed)
    center = canvas_sz // 2
    gl_draw.ellipse([center - 280, center - 280, center + 280, center + 280], fill=(0, 210, 255, 65))
    gl_draw.ellipse([center - 190, center - 190, center + 190, center + 190], fill=(147, 51, 234, 45))
    glow_bed = glow_bed.filter(ImageFilter.GaussianBlur(radius=85))
    glow_bed.putalpha(mask)

    # 合成底板
    bg_composite = Image.new('RGBA', (canvas_sz, canvas_sz), (0, 0, 0, 0))
    bg_composite.alpha_composite(grad_layer)
    bg_composite.alpha_composite(inner_shadow)
    bg_composite.alpha_composite(glow_bed)

    # 5. S 主体与 3D 物理悬浮柔和接触阴影 (50.5% 黄金安全比例)
    target_h = int(canvas_sz * 0.505)
    ratio = target_h / float(s_cropped.height)
    target_w = int(s_cropped.width * ratio)
    s_resized = s_cropped.resize((target_w, target_h), Image.Resampling.LANCZOS)

    offset_x = (canvas_sz - target_w) // 2
    offset_y = (canvas_sz - target_h) // 2

    # 物理悬浮柔和接触阴影
    contact_shadow = Image.new('RGBA', (canvas_sz, canvas_sz), (0, 0, 0, 0))
    s_alpha = s_resized.split()[3]
    s_tint = Image.new('RGBA', s_resized.size, (25, 35, 60, 0))
    tint_alpha = s_alpha.point(lambda p: int(p * 0.35))
    s_tint.putalpha(tint_alpha)

    contact_shadow.paste(s_tint, (offset_x, offset_y + 22), s_tint)
    contact_shadow = contact_shadow.filter(ImageFilter.GaussianBlur(radius=32))

    # 叠合阴影与主体
    bg_composite.alpha_composite(contact_shadow)
    bg_composite.paste(s_resized, (offset_x, offset_y), s_resized)

    out_full_path = 'docs/assets/logo_hyperos_light_1024.png'
    bg_composite.save(out_full_path, 'PNG', optimize=True)
    print(f"  ✓ 完整 3D 磨砂微拟态母版已保存: {out_full_path}")

    # 5. 执行项目全端无损分发
    print("5. 调度 distribute_hyperos_brand.py 执行多端自动化分发...")
    from distribute_hyperos_brand import distribute_assets
    distribute_assets()

if __name__ == '__main__':
    extract_and_generate_brand()
