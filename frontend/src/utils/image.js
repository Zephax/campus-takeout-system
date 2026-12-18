/**
 * 本地图片处理工具（商家上传菜品图片使用）。
 *
 * - validateImageFile：上传前类型 / 大小校验；
 * - compressImage：压缩为适合网页展示的 JPEG dataURL。
 * 演示模式 / 后端不可用时，前端直接把压缩后的 dataURL 存入菜品 image 字段，
 * 浏览器本地即可展示，不依赖后端存储。
 */

export const IMAGE_ACCEPT = ['image/jpeg', 'image/png', 'image/webp', 'image/gif']

const EXT_ACCEPT = ['jpg', 'jpeg', 'png', 'webp', 'gif']
const extOf = (file) => String(file?.name || '').split('.').pop()?.toLowerCase() || ''

export function validateImageFile(file, maxSizeMB = 5) {
  if (!file) return '未选择图片文件'
  const typeOk = IMAGE_ACCEPT.includes(file.type) || EXT_ACCEPT.includes(extOf(file))
  if (!typeOk) return '仅支持 JPG / PNG / WEBP / GIF 图片'
  if (file.size > maxSizeMB * 1024 * 1024) return `图片大小不能超过 ${maxSizeMB}MB`
  return ''
}

export function compressImage(file, maxSide = 800, quality = 0.85) {
  return new Promise((resolve, reject) => {
    const objectUrl = URL.createObjectURL(file)
    const img = new Image()
    img.onload = () => {
      try {
        const scale = Math.min(1, maxSide / Math.max(img.width, img.height))
        const width = Math.max(1, Math.round(img.width * scale))
        const height = Math.max(1, Math.round(img.height * scale))
        const canvas = document.createElement('canvas')
        canvas.width = width
        canvas.height = height
        const ctx = canvas.getContext('2d')
        // 白底兜底：透明 PNG 转 JPEG 时避免黑底
        ctx.fillStyle = '#ffffff'
        ctx.fillRect(0, 0, width, height)
        ctx.drawImage(img, 0, 0, width, height)
        resolve(canvas.toDataURL('image/jpeg', quality))
      } catch (e) {
        reject(new Error('图片处理失败'))
      } finally {
        URL.revokeObjectURL(objectUrl)
      }
    }
    img.onerror = () => {
      URL.revokeObjectURL(objectUrl)
      reject(new Error('图片读取失败'))
    }
    img.src = objectUrl
  })
}