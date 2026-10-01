import os
import sys
import base64
sys.stdout.reconfigure(encoding='utf-8')
from PIL import Image

def distribute_assets():
    # 1. 浅色 HyperOS 完整图标 Master
    full_icon_path = 'docs/assets/logo_hyperos_light_1024.png'
    master_full = Image.open(full_icon_path).convert('RGBA')

    # 2. 原版透明玻璃霓虹 S 标志
    neon_s_path = 'docs/assets/glass_neon_s.png'
    neon_s = Image.open(neon_s_path).convert('RGBA')
    s_bbox = neon_s.getbbox()
    s_cropped = neon_s.crop(s_bbox)

    print('Distributing Web PWA icons...')
    pwa_targets = [
        ('web/public/pwa-512x512.png', 512),
        ('web/public/pwa-256x256.png', 256),
        ('web/public/pwa-192x192.png', 192),
        ('web/public/apple-touch-icon.png', 180),
        ('web/public/favicon.png', 64),
    ]
    for path, sz in pwa_targets:
        os.makedirs(os.path.dirname(path), exist_ok=True)
        master_full.resize((sz, sz), Image.Resampling.LANCZOS).save(path, 'PNG', optimize=True)
        print(f'  ✓ {path}')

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
        target_h = int(canvas_sz * 0.68)
        ratio = target_h / float(s_cropped.height)
        target_w = int(s_cropped.width * ratio)
        s_res = s_cropped.resize((target_w, target_h), Image.Resampling.LANCZOS)

        canvas = Image.new('RGBA', (canvas_sz, canvas_sz), (0, 0, 0, 0))
        offset_x = (canvas_sz - target_w) // 2
        offset_y = (canvas_sz - target_h) // 2
        canvas.paste(s_res, (offset_x, offset_y), s_res)

        out_webp = os.path.join(dir_path, 'ic_launcher_foreground.webp')
        canvas.save(out_webp, 'WEBP', lossless=True)
        print(f'  ✓ Foreground: {out_webp}')

    # 更新 web/public/favicon.svg (内嵌高清纯净玻璃霓虹 S)
    print('Updating favicon.svg...')
    s_512 = Image.new('RGBA', (512, 512), (0, 0, 0, 0))
    ratio_512 = 420.0 / float(s_cropped.height)
    w_512 = int(s_cropped.width * ratio_512)
    s_res_512 = s_cropped.resize((w_512, 420), Image.Resampling.LANCZOS)
    s_512.paste(s_res_512, ((512 - w_512) // 2, 46), s_res_512)
    
    tmp_png = 'docs/assets/temp_fav.png'
    s_512.save(tmp_png, 'PNG')
    with open(tmp_png, 'rb') as f:
        b64_fav = base64.b64encode(f.read()).decode('utf-8')
    os.remove(tmp_png)

    svg_content = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="100%" height="100%">
  <!-- SnippetStudio 玻璃霓虹代码之 S 标志 (HyperOS 旗舰风格) -->
  <image href="data:image/png;base64,{b64_fav}" width="512" height="512" />
</svg>
'''
    with open('web/public/favicon.svg', 'w', encoding='utf-8') as f:
        f.write(svg_content)
    # 生成 Windows 原生多分辨率金字塔 app.ico 与 favicon.ico
    print('Generating Windows native multi-resolution app.ico and favicon.ico...')
    ico_sizes = [(16, 16), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)]
    master_full.save('web/public/app.ico', format='ICO', sizes=ico_sizes)
    master_full.save('web/public/favicon.ico', format='ICO', sizes=ico_sizes)
    print('  ✓ web/public/app.ico (16~256px 6-tier multi-resolution ICO)')
    print('  ✓ web/public/favicon.ico (16~256px 6-tier multi-resolution ICO)')

    print('🎉 所有平台与资产无缝分发完毕！')

if __name__ == '__main__':
    distribute_assets()
