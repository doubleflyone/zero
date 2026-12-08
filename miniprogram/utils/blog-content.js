const HTML_TAG_PATTERN = /<(?:p|div|br|img|span|h[1-6]|ul|ol|li|strong|em|b|i|u|s|a|blockquote|pre|code|table|tr|td|th|hr)\b[^>]*>/i
const UPLOADED_IMAGE_PATH_PATTERN = /(\/(?:api\/blog-images\/files|uploads)\/[^"')\s>]+)/i
const MARKDOWN_IMAGE_PATTERN = /!\[([^\]]*)\]\((\/(?:api\/blog-images\/files|uploads)\/[^)\s]+)\)/g

const normalizeImagePath = (path) => {
  if (!path) return ''
  return path.indexOf('/uploads/') === 0
    ? path.replace('/uploads/', '/api/blog-images/files/')
    : path
}

const escapeHtml = (text) => String(text || '')
  .replace(/&/g, '&amp;')
  .replace(/</g, '&lt;')
  .replace(/>/g, '&gt;')
  .replace(/"/g, '&quot;')

const decodeHtmlEntities = (text) => String(text || '')
  .replace(/&nbsp;/gi, ' ')
  .replace(/&quot;/gi, '"')
  .replace(/&#39;|&apos;/gi, "'")
  .replace(/&lt;/gi, '<')
  .replace(/&gt;/gi, '>')
  .replace(/&amp;/gi, '&')

const extractAttr = (tag, attrName) => {
  const reg = new RegExp('\\b' + attrName + '\\s*=\\s*(?:"([^"]*)"|\'([^\']*)\'|([^\\s>]+))', 'i')
  const match = reg.exec(tag)
  if (!match) return ''
  return match[1] !== undefined ? match[1] : (match[2] !== undefined ? match[2] : (match[3] || ''))
}

const sanitizeAlt = (alt) => decodeHtmlEntities(alt).replace(/[\[\]\r\n]+/g, ' ').trim() || '图片'

const isHtmlContent = (content) => HTML_TAG_PATTERN.test(String(content || ''))

// 将小程序富文本 HTML 转为统一的纯文本 + Markdown 图片格式，确保与 Web 端互通。
const htmlToCanonicalContent = (html) => {
  let result = String(html || '').replace(/\r\n?/g, '\n')

  result = result.replace(/<img\b[^>]*>/gi, (tag) => {
    const rawSrc = decodeHtmlEntities(extractAttr(tag, 'src')).trim()
    const pathMatch = UPLOADED_IMAGE_PATH_PATTERN.exec(rawSrc)
    if (!pathMatch) return ''
    const imagePath = normalizeImagePath(pathMatch[1])
    const alt = sanitizeAlt(extractAttr(tag, 'alt'))
    return '\n\n![' + alt + '](' + imagePath + ')\n\n'
  })

  result = result
    .replace(/<p\b[^>]*>\s*<br\s*\/?>\s*<\/p>/gi, '\n')
    .replace(/<div\b[^>]*>\s*<br\s*\/?>\s*<\/div>/gi, '\n')
    .replace(/<li\b[^>]*>/gi, '- ')
    .replace(/<br\s*\/?>/gi, '\n')
    .replace(/<\/(?:p|div|h[1-6]|li|blockquote|pre|tr)>/gi, '\n')
    .replace(/<[^>]+>/g, '')

  return decodeHtmlEntities(result)
    .replace(/[ \t]+\n/g, '\n')
    .replace(/\n{3,}/g, '\n\n')
    .trim()
}

// 将正文转为小程序 <editor> / <rich-text> 可渲染的 HTML，同时兼容历史 HTML 与统一 Markdown 格式。
const contentToHtml = (rawContent, baseUrl) => {
  const source = String(rawContent || '')
  if (!source.trim()) return ''

  const cleanBaseUrl = String(baseUrl || '').replace(/\/+$/, '')

  if (isHtmlContent(source)) {
    let html = source
    html = html.replace(MARKDOWN_IMAGE_PATTERN, (_, alt, path) => {
      const fullUrl = cleanBaseUrl + normalizeImagePath(path)
      return '<img src="' + fullUrl + '" alt="' + escapeHtml(alt || '图片') + '" style="max-width:100%;display:block;" />'
    })
    html = html.replace(
      /(<img\b[^>]*?\bsrc\s*=\s*)(["'])(\/(?:api\/blog-images\/files|uploads)\/[^"']+)\2/gi,
      (_, prefix, quote, path) => prefix + quote + cleanBaseUrl + normalizeImagePath(path) + quote
    )
    return html
  }

  const lines = source.replace(/\r\n?/g, '\n').split('\n')
  return lines.map((line) => {
    if (!line.trim()) return '<p><br/></p>'

    let htmlLine = ''
    let lastIndex = 0
    const pattern = new RegExp(MARKDOWN_IMAGE_PATTERN.source, 'g')
    let match
    while ((match = pattern.exec(line)) !== null) {
      if (match.index > lastIndex) {
        htmlLine += escapeHtml(line.slice(lastIndex, match.index))
      }
      const fullUrl = cleanBaseUrl + normalizeImagePath(match[2])
      htmlLine += '<img src="' + fullUrl + '" alt="' + escapeHtml(match[1] || '图片') + '" style="max-width:100%;display:block;" />'
      lastIndex = pattern.lastIndex
    }
    if (lastIndex < line.length) {
      htmlLine += escapeHtml(line.slice(lastIndex))
    }
    return '<p>' + htmlLine + '</p>'
  }).join('')
}

module.exports = {
  normalizeImagePath,
  isHtmlContent,
  htmlToCanonicalContent,
  contentToHtml
}
