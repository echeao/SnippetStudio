/**
 * ============================================================================
 * 纯 Node.js 原生 PWA 规范图标生成器 (微晶代码超级符号「S」旗舰版)
 * 核心目标：
 * 1. 严格对齐 Xiaomi 17 手机端 ic_launcher_foreground.xml 品牌设计
 * 2. 宏观呈现大写科技「S」，微观体现「<」与「>」在 45° 黄金光隙中的空间咬合
 * 3. 纯原生 zlib 与 Buffer 打包，零第三方库依赖，20ms 瞬间生成
 * ============================================================================
 */

const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

// 标准 CRC32 表生成
const crcTable = [];
for (let n = 0; n < 256; n++) {
  let c = n;
  for (let k = 0; k < 8; k++) {
    c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
  }
  crcTable[n] = c;
}

function crc32(buf) {
  let crc = 0xffffffff;
  for (let i = 0; i < buf.length; i++) {
    crc = crcTable[(crc ^ buf[i]) & 0xff] ^ (crc >>> 8);
  }
  return (crc ^ 0xffffffff) >>> 0;
}

function createChunk(type, data) {
  const typeBuf = Buffer.from(type, 'ascii');
  const lenBuf = Buffer.alloc(4);
  lenBuf.writeUInt32BE(data.length, 0);

  const body = Buffer.concat([typeBuf, data]);
  const crcVal = crc32(body);
  const crcBuf = Buffer.alloc(4);
  crcBuf.writeUInt32BE(crcVal, 0);

  return Buffer.concat([lenBuf, body, crcBuf]);
}

/**
 * 判断点 (px, py) 是否在带圆角的超椭圆矩形内
 */
function getRoundedRectDist(x, y, w, h, r) {
  const dx = Math.max(Math.abs(x - w / 2) - (w / 2 - r), 0);
  const dy = Math.max(Math.abs(y - h / 2) - (h / 2 - r), 0);
  return Math.sqrt(dx * dx + dy * dy);
}

/**
 * 点到线段距离计算
 */
function distToSegment(px, py, x1, y1, x2, y2) {
  const l2 = (x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1);
  if (l2 === 0) return Math.hypot(px - x1, py - y1);
  let t = ((px - x1) * (x2 - x1) + (py - y1) * (y2 - y1)) / l2;
  t = Math.max(0, Math.min(1, t));
  return Math.hypot(px - (x1 + t * (x2 - x1)), py - (y1 + t * (y2 - y1)));
}

/**
 * 生成与手机端 100% 视觉对齐的微晶代码「S」PNG
 */
function generatePrismSPng(size) {
  const signature = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);

  // IHDR: 13 字节
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(size, 0);
  ihdr.writeUInt32BE(size, 4);
  ihdr.writeUInt8(8, 8); // 8-bit
  ihdr.writeUInt8(6, 9); // RGBA
  ihdr.writeUInt8(0, 10);
  ihdr.writeUInt8(0, 11);
  ihdr.writeUInt8(0, 12);

  const ihdrChunk = createChunk('IHDR', ihdr);

  const rowSize = 1 + size * 4;
  const rawData = Buffer.alloc(size * rowSize);

  const cornerRadius = size * 0.22;
  const cx = size / 2;
  const cy = size / 2;

  for (let y = 0; y < size; y++) {
    const rowOffset = y * rowSize;
    rawData[rowOffset] = 0; // Filter: 0 (None)

    for (let x = 0; x < size; x++) {
      const pxOffset = rowOffset + 1 + x * 4;
      const distFromCorner = getRoundedRectDist(x, y, size, size, cornerRadius);

      // 超出超椭圆圆角边界 -> 透明
      if (distFromCorner > cornerRadius) {
        rawData[pxOffset] = 0;
        rawData[pxOffset + 1] = 0;
        rawData[pxOffset + 2] = 0;
        rawData[pxOffset + 3] = 0;
        continue;
      }

      // 1. 底板深空曜黑背景色 (OLED Pure Black #05070E 到 #0A0F1A)
      const bgProgress = (x + y) / (size * 2);
      let r = Math.round(5 * (1 - bgProgress) + 10 * bgProgress);
      let g = Math.round(7 * (1 - bgProgress) + 15 * bgProgress);
      let b = Math.round(14 * (1 - bgProgress) + 26 * bgProgress);
      let a = 255;

      // 2. 中心极光冷光微晕
      const distCenter = Math.hypot(x - cx, y - cy);
      const glowRadius = size * 0.35;
      if (distCenter < glowRadius) {
        const glowFactor = Math.pow(1 - distCenter / glowRadius, 1.8);
        r = Math.round(r + 0 * glowFactor * 0.15);
        g = Math.round(g + 242 * glowFactor * 0.15);
        b = Math.round(b + 254 * glowFactor * 0.25);
      }

      // 3. 微晶「S」骨架点阵测算（按标准 108 视口归一化到 0~1）
      const nx = x / size;
      const ny = y / size;

      // 上半环：左尖括号「<」科技变体 (主色：极光青至电光天蓝)
      // 骨架线：从 (0.35, 0.36) 向上拱到 (0.57, 0.24) 到 (0.78, 0.35) 折向中心 (0.50, 0.49)
      const dUp1 = distToSegment(nx, ny, 0.36, 0.36, 0.45, 0.25);
      const dUp2 = distToSegment(nx, ny, 0.45, 0.25, 0.68, 0.25);
      const dUp3 = distToSegment(nx, ny, 0.68, 0.25, 0.77, 0.35);
      const dUp4 = distToSegment(nx, ny, 0.77, 0.35, 0.50, 0.51);
      const minUpperDist = Math.min(dUp1, dUp2, dUp3, dUp4);

      // 下半环：右尖括号「>」科技变体 (主色：灵感紫罗兰至深邃湛蓝)
      // 骨架线：从中心 (0.54, 0.53) 起笔到 (0.76, 0.65) 到 (0.65, 0.79) 到 (0.42, 0.79) 到 (0.30, 0.70)
      const dLow1 = distToSegment(nx, ny, 0.54, 0.53, 0.77, 0.64);
      const dLow2 = distToSegment(nx, ny, 0.77, 0.64, 0.65, 0.79);
      const dLow3 = distToSegment(nx, ny, 0.65, 0.79, 0.42, 0.79);
      const dLow4 = distToSegment(nx, ny, 0.42, 0.79, 0.30, 0.70);
      const minLowerDist = Math.min(dLow1, dLow2, dLow3, dLow4);

      const strokeThickness = 0.082; // 笔画粗细

      // 上翼着色（< 翼：极光青至天蓝）
      if (minUpperDist < strokeThickness) {
        const factor = 1 - minUpperDist / strokeThickness;
        const gradT = (nx + ny) / 1.5;
        // #00F2FE -> #38BDF8 -> #2563EB
        const ur = Math.round(0 * (1 - gradT) + 37 * gradT);
        const ug = Math.round(242 * (1 - gradT) + 99 * gradT);
        const ub = Math.round(254 * (1 - gradT) + 235 * gradT);

        r = Math.round(r * (1 - factor) + ur * factor);
        g = Math.round(g * (1 - factor) + ug * factor);
        b = Math.round(b * (1 - factor) + ub * factor);

        // 迎光纯白微晶高光棱线
        if (minUpperDist < strokeThickness * 0.28) {
          const coreGlow = 1 - minUpperDist / (strokeThickness * 0.28);
          r = Math.min(255, Math.round(r + 255 * coreGlow * 0.8));
          g = Math.min(255, Math.round(g + 255 * coreGlow * 0.8));
          b = Math.min(255, Math.round(b + 255 * coreGlow * 0.8));
        }
      }

      // 下翼着色（> 翼：紫罗兰至湛蓝）
      if (minLowerDist < strokeThickness) {
        const factor = 1 - minLowerDist / strokeThickness;
        const gradT = (nx + ny) / 1.5;
        // #C084FC -> #8B5CF6 -> #1D4ED8
        const lr = Math.round(192 * (1 - gradT) + 29 * gradT);
        const lg = Math.round(132 * (1 - gradT) + 78 * gradT);
        const lb = Math.round(252 * (1 - gradT) + 216 * gradT);

        r = Math.round(r * (1 - factor) + lr * factor);
        g = Math.round(g * (1 - factor) + lg * factor);
        b = Math.round(b * (1 - factor) + lb * factor);

        // 下翼反光微光棱线
        if (minLowerDist < strokeThickness * 0.25) {
          const coreGlow = 1 - minLowerDist / (strokeThickness * 0.25);
          r = Math.min(255, Math.round(r + 255 * coreGlow * 0.6));
          g = Math.min(255, Math.round(g + 255 * coreGlow * 0.6));
          b = Math.min(255, Math.round(b + 255 * coreGlow * 0.6));
        }
      }

      // 4. 中心 45° 黄金光隙反光线 (M44,53 L58,40)
      const dGapRay = distToSegment(nx, ny, 0.43, 0.52, 0.57, 0.38);
      if (dGapRay < 0.018) {
        const rayGlow = (1 - dGapRay / 0.018) * 0.9;
        r = Math.min(255, Math.round(r + 240 * rayGlow));
        g = Math.min(255, Math.round(g + 250 * rayGlow));
        b = Math.min(255, Math.round(b + 255 * rayGlow));
      }

      // 5. 超椭圆边缘抗锯齿平滑
      const edgeDiff = cornerRadius - distFromCorner;
      if (edgeDiff < 1.5) {
        a = Math.round((edgeDiff / 1.5) * 255);
      }

      rawData[pxOffset] = r;
      rawData[pxOffset + 1] = g;
      rawData[pxOffset + 2] = b;
      rawData[pxOffset + 3] = a;
    }
  }

  const compressed = zlib.deflateSync(rawData);
  const idatChunk = createChunk('IDAT', compressed);
  const iendChunk = createChunk('IEND', Buffer.alloc(0));

  return Buffer.concat([signature, ihdrChunk, idatChunk, iendChunk]);
}

// 执行生成并输出到 public 目录
const publicDir = path.resolve(__dirname, '../public');
const icon192 = generatePrismSPng(192);
const icon256 = generatePrismSPng(256);
const icon512 = generatePrismSPng(512);

fs.writeFileSync(path.join(publicDir, 'pwa-192x192.png'), icon192);
fs.writeFileSync(path.join(publicDir, 'pwa-256x256.png'), icon256);
fs.writeFileSync(path.join(publicDir, 'pwa-512x512.png'), icon512);

console.log('✅ 成功将微晶代码「S」渲染为标准 pwa-192x192.png、pwa-256x256.png 与 pwa-512x512.png');
