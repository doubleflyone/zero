const HTML_TAG_PATTERN = /<(?:p|div|br|img|span|h[1-6]|ul|ol|li|strong|em|b|i|u|s|a|blockquote|pre|code|table|tr|td|th|hr)\b[^>]*>/i

const UPLOADED_IMAGE_PATH_PATTERN = /(\/(?:api\/blog-images\/files|uploads)\/[^"')\s>]+)/i

const MARKDOWN_IMAGE_PATTERN = () => /!\[([^\]]*)\]\((\/(?:api\/blog-images\/files|uploads)\/[^)\s]+)\)/g

export const resolveBlogImageUrl = (path) => {
  if (!path) return ''
  return path.startsWith('/uploads/')
    ? path.replace('/uploads/', '/api/blog-images/files/')
    : path
}

const decodeHtmlEntities = (text) => String(text || '')
  .replace(/&nbsp;/gi, ' ')
  .replace(/&quot;/gi, '"')
  .replace(/&#39;|&apos;/gi, "'")
  .replace(/&lt;/gi, '<')
  .replace(/&gt;/gi, '>')
  .replace(/&amp;/gi, '&')

const extractAttr = (tag, attrName) => {
  const match = new RegExp(`\\b${attrName}\\s*=\\s*(?:"([^"]*)"|'([^']*)'|([^\\s>]+))`, 'i').exec(tag)
  return match ? (match[1] ?? match[2] ?? match[3] ?? '') : ''
}

const sanitizeAlt = (alt) => decodeHtmlEntities(alt).replace(/[\[\]\r\n]+/g, ' ').trim() || '图片'

export const isHtmlBlogContent = (content) => HTML_TAG_PATTERN.test(String(content || ''))

export const htmlToCanonicalBlogContent = (html) => {
  let result = String(html || '').replace(/\r\n?/g, '\n')

  // Replace <img> tags with canonical Markdown image syntax when pointing to uploaded images.
  result = result.replace(/<img\b[^>]*>/gi, (tag) => {
    const rawSrc = decodeHtmlEntities(extractAttr(tag, 'src')).trim()
    const pathMatch = UPLOADED_IMAGE_PATH_PATTERN.exec(rawSrc)
    if (!pathMatch) return ''
    const imagePath = resolveBlogImageUrl(pathMatch[1])
    const alt = sanitizeAlt(extractAttr(tag, 'alt'))
    return `\n\n![${alt}](${imagePath})\n\n`
  })

  // Convert common block and line-break tags into newlines.
  result = result
    .replace(/<p\b[^>]*>\s*<br\s*\/?>\s*<\/p>/gi, '\n')
    .replace(/<div\b[^>]*>\s*<br\s*\/?>\s*<\/div>/gi, '\n')
    .replace(/<li\b[^>]*>/gi, '- ')
    .replace(/<br\s*\/?>/gi, '\n')
    .replace(/<\/(?:p|div|h[1-6]|li|blockquote|pre|tr)>/gi, '\n')
    .replace(/<[^>]+>/g, '')

  result = decodeHtmlEntities(result)
    .replace(/[ \t]+\n/g, '\n')
    .replace(/\n{3,}/g, '\n\n')
    .trim()

  return result
}

export const normalizeBlogContent = (content) => {
  const source = String(content || '')
  if (!source.trim()) return ''
  if (isHtmlBlogContent(source)) {
    return htmlToCanonicalBlogContent(source)
  }
  return source
    .replace(/\r\n?/g, '\n')
    .replace(MARKDOWN_IMAGE_PATTERN(), (_, alt, path) => `![${alt || '图片'}](${resolveBlogImageUrl(path)})`)
}

export const parseBlogContentBlocks = (content) => {
  const normalized = normalizeBlogContent(content)
  if (!normalized) return []

  const pattern = MARKDOWN_IMAGE_PATTERN()
  const blocks = []
  let start = 0
  let match

  while ((match = pattern.exec(normalized)) !== null) {
    if (match.index > start) {
      const text = normalized.slice(start, match.index).replace(/^\n+|\n+$/g, '')
      if (text) blocks.push({ type: 'text', value: text })
    }
    blocks.push({
      type: 'image',
      alt: match[1] || '正文图片',
      value: resolveBlogImageUrl(match[2])
    })
    start = pattern.lastIndex
  }

  if (start < normalized.length) {
    const tail = normalized.slice(start).replace(/^\n+|\n+$/g, '')
    if (tail) blocks.push({ type: 'text', value: tail })
  }

  return blocks.length ? blocks : [{ type: 'text', value: normalized }]
}

export const buildBlogExcerpt = (text, maxLength = 110) => {
  const normalized = normalizeBlogContent(text)
  const plainText = normalized
    .replace(MARKDOWN_IMAGE_PATTERN(), ' ')
    .replace(/\s+/g, ' ')
    .trim()
  if (!plainText) return '查看文章中的图片内容'
  return `${plainText.slice(0, maxLength)}${plainText.length > maxLength ? '…' : ''}`
}
