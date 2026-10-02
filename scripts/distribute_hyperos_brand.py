import os
import sys
import base64
sys.stdout.reconfigure(encoding='utf-8')
from PIL import Image, ImageFilter

def distribute_assets():
    # 1. 浅色 HyperOS 完整图标 Master
    full_icon_path = 'docs/assets/logo_hyperos_light_1024.png'
    master_full = Image.open(full_icon_path).convert('RGBA')

    # 2. 原版透明玻璃霓虹 S 标志
    neon_s_path = 'docs/assets/glass_neon_s.png'
    neon_s = Image.open(neon_s_path).convert('RGBA')
    s_bbox = neon_s.getbbox()
    s_cropped = neon_s.crop(s_bbox)

    # 3. 构建 Windows 11 Fluent 自由外形 Master (Icon as a Shape，纯透明底，88% 黄金饱满度)
    # 彻底告别安卓白底大方块，确保在 Windows 任务栏、桌面快捷方式与浏览器标签页中通透锐利
    fluent_sz = 1024
    master_fluent = Image.new('RGBA', (fluent_sz, fluent_sz), (0, 0, 0, 0))
    target_fluent_h = int(fluent_sz * 0.88)
    fluent_ratio = target_fluent_h / float(s_cropped.height)
    target_fluent_w = int(s_cropped.width * fluent_ratio)
    s_fluent_res = s_cropped.resize((target_fluent_w, target_fluent_h), Image.Resampling.LANCZOS)
    
    offset_fx = (fluent_sz - target_fluent_w) // 2
    offset_fy = (fluent_sz - target_fluent_h) // 2
    master_fluent.paste(s_fluent_res, (offset_fx, offset_fy), s_fluent_res)

    print('Distributing Windows 11 Fluent & Web PWA (Transparent Freeform) icons...')
    # Windows 桌面/浏览器标签页通用透明自由外形资产
    fluent_pwa_targets = [
        ('web/public/pwa-512x512.png', 512),
        ('web/public/pwa-256x256.png', 256),
        ('web/public/pwa-192x192.png', 192),
        ('web/public/favicon.png', 64),
    ]
    for path, sz in fluent_pwa_targets:
        os.makedirs(os.path.dirname(path), exist_ok=True)
        master_fluent.resize((sz, sz), Image.Resampling.LANCZOS).save(path, 'PNG', optimize=True)
        print(f'  ✓ Windows/Fluent: {path} ({sz}x{sz})')

    # 移动端浏览器 / iOS 屏幕专用的带白玉微晶底板资产 (Maskable & Apple Touch)
    print('Distributing Mobile PWA Maskable & Apple Touch icons...')
    maskable_targets = [
        ('web/public/pwa-maskable-512x512.png', 512),
        ('web/public/pwa-maskable-192x192.png', 192),
        ('web/public/apple-touch-icon.png', 180),
    ]
    for path, sz in maskable_targets:
        os.makedirs(os.path.dirname(path), exist_ok=True)
        master_full.resize((sz, sz), Image.Resampling.LANCZOS).save(path, 'PNG', optimize=True)
        print(f'  ✓ Mobile/Maskable: {path} ({sz}x{sz})')

    print('Distributing Android legacy desktop icons...')
    android_legacy = [
        ('app/src/main/res/mipmap-mdpi', 48),
        ('app/src/main/res/mipmap-hdpi', 72),
        ('app/src/main/res/mipmap-xhdpi', 96),
        ('app/src/main/res/mipmap-xxhdpi', 144),
        ('app/src/main/res/mipmap-xxxhdpi', 192),
    ]
    for dir_path, sz in android_legacy:
        os.makedirs(dir_path, exist_ok=True)
        resized = master_full.resize((sz, sz), Image.Resampling.LANCZOS)
        resized.save(os.path.join(dir_path, 'ic_launcher.webp'), 'WEBP', lossless=True)
        resized.save(os.path.join(dir_path, 'ic_launcher_round.webp'), 'WEBP', lossless=True)
        print(f'  ✓ {dir_path} ({sz}x{sz})')

    print('Distributing Android adaptive foreground layers...')
    android_fg = [
        ('app/src/main/res/mipmap-mdpi', 108),
        ('app/src/main/res/mipmap-hdpi', 162),
        ('app/src/main/res/mipmap-xhdpi', 216),
        ('app/src/main/res/mipmap-xxhdpi', 324),
        ('app/src/main/res/mipmap-xxxhdpi', 432),
    ]
    for dir_path, canvas_sz in android_fg:
        os.makedirs(dir_path, exist_ok=True)
        # 精准调整为 50.5% 黄金安全比例（确保即使在最严苛的原生圆形/超椭圆遮罩下，四角依然保有完美呼吸留白）
        target_h = int(canvas_sz * 0.505)
        ratio = target_h / float(s_cropped.height)
        target_w = int(s_cropped.width * ratio)
        s_res = s_cropped.resize((target_w, target_h), Image.Resampling.LANCZOS)

        canvas = Image.new('RGBA', (canvas_sz, canvas_sz), (0, 0, 0, 0))
        offset_x = (canvas_sz - target_w) // 2
        offset_y = (canvas_sz - target_h) // 2

        # 注入 3D 物理悬浮柔和接触阴影 (Contact AO & Soft Shadow)
        # 阴影向下微偏移约 2.2% 画布，带有冷靛蓝微晶环境色调，模糊半径 3.5% 画布
        shadow_layer = Image.new('RGBA', (canvas_sz, canvas_sz), (0, 0, 0, 0))
        s_alpha = s_res.split()[3]
        s_shadow_tint = Image.new('RGBA', s_res.size, (25, 35, 60, 0))
        # 32% 柔和透光率，既交代物理悬浮距离，又绝对纯净无硬斑
        shadow_alpha = s_alpha.point(lambda p: int(p * 0.32))
        s_shadow_tint.putalpha(shadow_alpha)
        
        shadow_dy = max(2, int(canvas_sz * 0.022))
        shadow_layer.paste(s_shadow_tint, (offset_x, offset_y + shadow_dy), s_shadow_tint)
        blur_rad = max(1.5, canvas_sz * 0.032)
        shadow_smooth = shadow_layer.filter(ImageFilter.GaussianBlur(radius=blur_rad))

        # 复合：接触阴影底层 + S 标志主体
        canvas.alpha_composite(shadow_smooth)
        canvas.paste(s_res, (offset_x, offset_y), s_res)

        out_webp = os.path.join(dir_path, 'ic_launcher_foreground.webp')
        canvas.save(out_webp, 'WEBP', lossless=True)
        print(f'  ✓ Foreground (with 3D Contact Shadow): {out_webp}')

    # 更新 web/public/favicon.svg (内嵌 Windows Fluent 纯净透明代码 S 标志)
    print('Updating favicon.svg (Fluent Transparent)...')
    s_512 = Image.new('RGBA', (512, 512), (0, 0, 0, 0))
    ratio_512 = 450.0 / float(s_cropped.height)
    w_512 = int(s_cropped.width * ratio_512)
    s_res_512 = s_cropped.resize((w_512, 450), Image.Resampling.LANCZOS)
    s_512.paste(s_res_512, ((512 - w_512) // 2, 31), s_res_512)
    
    tmp_png = 'docs/assets/temp_fav.png'
    s_512.save(tmp_png, 'PNG')
    with open(tmp_png, 'rb') as f:
        b64_fav = base64.b64encode(f.read()).decode('utf-8')
    os.remove(tmp_png)

    svg_content = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="100%" height="100%">
  <!-- SnippetStudio Windows Fluent 自由外形代码 S 标志 (去底板纯净透光) -->
  <image href="data:image/png;base64,{b64_fav}" width="512" height="512" />
</svg>
'''
    with open('web/public/favicon.svg', 'w', encoding='utf-8') as f:
        f.write(svg_content)

    # 生成 Windows 11 原生 7 阶多分辨率金字塔 app.ico 与 favicon.ico (包含 16, 24, 32, 48, 64, 128, 256)
    print('Generating Windows native 7-tier multi-resolution app.ico and favicon.ico...')
    ico_sizes = [(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)]
    master_fluent.save('web/public/app.ico', format='ICO', sizes=ico_sizes)
    master_fluent.save('web/public/favicon.ico', format='ICO', sizes=ico_sizes)
    print('  ✓ web/public/app.ico (Windows 11 Fluent 7-tier 16~256px ICO - 纯透明自由轮廓)')
    print('  ✓ web/public/favicon.ico (Windows 11 Fluent 7-tier 16~256px ICO - 纯透明自由轮廓)')

    print('🎉 所有平台与资产无缝分发完毕！')

if __name__ == '__main__':
    distribute_assets()
