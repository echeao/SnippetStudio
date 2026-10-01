import os
import sys
import math
sys.stdout.reconfigure(encoding='utf-8')
from PIL import Image, ImageDraw, ImageFilter

def create_hyperos_squircle_mask(size, card_size, power=4.2):
    """
    生成超椭圆连续曲率高精度抗锯齿 Mask
    """
    scale = 4 # 4x 超采样
    w = size * scale
    h = size * scale
    cx = w / 2.0
    cy = h / 2.0
    rx = (card_size * scale) / 2.0
    ry = (card_size * scale) / 2.0

    mask = Image.new('L', (w, h), 0)
    draw = ImageDraw.Draw(mask)

    # 绘制高精度超椭圆多边形
    points = []
    steps = 720
    for i in range(steps):
        theta = 2.0 * math.pi * i / steps
        cos_t = math.cos(theta)
        sin_t = math.sin(theta)
        
        # 超椭圆方程: |x/rx|^p + |y/ry|^p = 1
        # 参数方程: x = rx * sgn(cos)*|cos|^(2/p), y = ry * sgn(sin)*|sin|^(2/p)
        sgn_cos = 1.0 if cos_t >= 0 else -1.0
        sgn_sin = 1.0 if sin_t >= 0 else -1.0
        
        x = cx + rx * sgn_cos * (abs(cos_t) ** (2.0 / power))
        y = cy + ry * sgn_sin * (abs(sin_t) ** (2.0 / power))
        points.append((x, y))

    draw.polygon(points, fill=255)
    # 缩回目标大小，获得完美电影级亚像素平滑边缘
    return mask.resize((size, size), Image.Resampling.LANCZOS)

def build_hyperos_light_app_icon():
    canvas_size = 1024
    card_size = 850 # 卡片主体约占 83% 视野，留出自然漫反射投影区域
    
    # 1. 创建超椭圆白玉浅色微晶底板 (渐变从纯白 #FFFFFF 至极浅微蓝白 #EEF3FA)
    # 渐变底板
    plate = Image.new('RGBA', (canvas_size, canvas_size), (0, 0, 0, 0))
    plate_pixels = plate.load()

    for y in range(canvas_size):
        # 纵向与轻微对角渐变
        t = (y * 0.7 + (canvas_size - y) * 0.3) / float(canvas_size)
        # #FFFFFF (255, 255, 255) -> #EDF3FB (237, 243, 251)
        r = int(255 * (1.0 - t) + 237 * t)
        g = int(255 * (1.0 - t) + 243 * t)
        b = int(255 * (1.0 - t) + 251 * t)
        for x in range(canvas_size):
            plate_pixels[x, y] = (r, g, b, 255)

    # 应用 HyperOS 超椭圆蒙版
    squircle_mask = create_hyperos_squircle_mask(canvas_size, card_size, power=4.2)
    
    # 纯净卡片
    card_layer = Image.new('RGBA', (canvas_size, canvas_size), (0, 0, 0, 0))
    r_ch, g_ch, b_ch, _ = plate.split()
    card_layer = Image.merge('RGBA', (r_ch, g_ch, b_ch, squircle_mask))

    # 2. 生成 HyperOS 标志性柔和悬浮景深环境投影 (Ambient Soft Shadow)
    # 阴影层位于卡片下方，向下偏移 20px，大半径高斯柔化
    shadow_layer = Image.new('RGBA', (canvas_size, canvas_size), (0, 0, 0, 0))
    # 提取黑色 mask 作为阴影基础
    shadow_mask = squircle_mask.filter(ImageFilter.GaussianBlur(28.0))
    # 阴影色调：高质感深冷墨灰 (#1E293B / #0F172A)，带轻微冷光
    shadow_color = Image.new('RGBA', (canvas_size, canvas_size), (20, 32, 55, int(255 * 0.22)))
    shadow_r, shadow_g, shadow_b, _ = shadow_color.split()
    shadow_layer = Image.merge('RGBA', (shadow_r, shadow_g, shadow_b, shadow_mask))
    
    # 3. 合成背景卡片与环境投影
    final_canvas = Image.new('RGBA', (canvas_size, canvas_size), (0, 0, 0, 0))
    # 阴影整体下沉 20 像素
    final_canvas.paste(shadow_layer, (0, 20), shadow_layer)
    final_canvas.paste(card_layer, (0, 0), card_layer)

    # 4. 加载用户提供的原生 1254x1254 玻璃霓虹 S 标志
    src_logo_path = 'docs/assets/glass_neon_s.png'
    neon_logo = Image.open(src_logo_path).convert('RGBA')
    
    # 裁剪紧致有效主体边界并等比缩放
    bbox = neon_logo.getbbox()
    cropped_s = neon_logo.crop(bbox)
    
    # 在 850px 的超椭圆卡片内部，S 标志的目标高度约为 600px (占卡片 70% 黄金视域)
    target_h = 600
    ratio = target_h / float(cropped_s.height)
    target_w = int(cropped_s.width * ratio)
    
    resized_s = cropped_s.resize((target_w, target_h), Image.Resampling.LANCZOS)
    
    # 居中贴合在卡片正中央 (卡片中心为 512, 512)
    offset_x = (canvas_size - target_w) // 2
    offset_y = (canvas_size - target_h) // 2 - 2 # 视觉重心向上微调 2px
    
    final_canvas.paste(resized_s, (offset_x, offset_y), resized_s)

    # 保存 1024 浅色 HyperOS 风格 Master 图像
    out_path = 'docs/assets/logo_hyperos_light_1024.png'
    final_canvas.save(out_path, 'PNG', optimize=True)
    print(f'✅ 成功渲染浅色背景 HyperOS 风格 Master 图标: {out_path}')

if __name__ == '__main__':
    build_hyperos_light_app_icon()
