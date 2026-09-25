/**
 * ============================================================================
 * Windows 标准 ICO 图标生成工具
 * 将 pwa-192x192.png 封装为 Windows 规范的 app.ico，用于桌面快捷方式与任务栏
 * ============================================================================
 */

const fs = require('fs');
const path = require('path');

const pngPath = path.resolve(__dirname, '../public/pwa-256x256.png');
const icoPath = path.resolve(__dirname, '../public/app.ico');

if (!fs.existsSync(pngPath)) {
  console.error('未找到 pwa-256x256.png，请先运行 generate_pwa_icons.cjs');
  process.exit(1);
}

const pngData = fs.readFileSync(pngPath);

// ICO Header: 6 bytes
const icoHeader = Buffer.alloc(6);
icoHeader.writeUInt16LE(0, 0); // 保留字段，必须为 0
icoHeader.writeUInt16LE(1, 2); // 资源类型：1 表示图标 (ICO)
icoHeader.writeUInt16LE(1, 4); // 包含的图像总数：1

// Directory Entry: 16 bytes
const dirEntry = Buffer.alloc(16);
dirEntry.writeUInt8(0, 0);                 // 宽度（0 表示 256 或自动缩放）
dirEntry.writeUInt8(0, 1);                 // 高度（0 表示 256 或自动缩放）
dirEntry.writeUInt8(0, 2);                 // 调色板颜色数（0 表示无调色板）
dirEntry.writeUInt8(0, 3);                 // 保留字段，必须为 0
dirEntry.writeUInt16LE(1, 4);              // 颜色平面数 (1)
dirEntry.writeUInt16LE(32, 6);             // 位深度 (32位 RGBA)
dirEntry.writeUInt32LE(pngData.length, 8); // PNG 二进制字节长度
dirEntry.writeUInt32LE(22, 12);            // 图像数据在文件中的偏移量 (6 + 16 = 22)

const icoData = Buffer.concat([icoHeader, dirEntry, pngData]);
fs.writeFileSync(icoPath, icoData);
console.log('✅ 成功生成 Windows 原生 app.ico，文件大小:', icoData.length, 'bytes');
