import assert from 'node:assert/strict'
import test from 'node:test'

import {
  buildBlogExcerpt,
  htmlToCanonicalBlogContent,
  normalizeBlogContent,
  parseBlogContentBlocks
} from './blogContent.js'

test('converts legacy miniprogram HTML with images and entities into canonical text + markdown', () => {
  const html = '<p>今日巡检正常 &amp; 温度 &lt; 25℃</p><p><img src="https://xunjian.cloud/api/blog-images/files/a1.jpg" width="100%"></p><p>备份链路已检查</p>'

  const canonical = htmlToCanonicalBlogContent(html)
  assert.equal(
    canonical,
    '今日巡检正常 & 温度 < 25℃\n\n![图片](/api/blog-images/files/a1.jpg)\n\n备份链路已检查'
  )

  const blocks = parseBlogContentBlocks(html)
  assert.deepEqual(blocks, [
    { type: 'text', value: '今日巡检正常 & 温度 < 25℃' },
    { type: 'image', alt: '图片', value: '/api/blog-images/files/a1.jpg' },
    { type: 'text', value: '备份链路已检查' }
  ])
})

test('preserves plain text with angle brackets that are not HTML tags', () => {
  const text = 'FY-4A 温度 < 25℃ 且湿度 > 30%\n\n![告警图](/uploads/demo.jpg)'

  assert.equal(
    normalizeBlogContent(text),
    'FY-4A 温度 < 25℃ 且湿度 > 30%\n\n![告警图](/api/blog-images/files/demo.jpg)'
  )
  assert.equal(buildBlogExcerpt(text), 'FY-4A 温度 < 25℃ 且湿度 > 30%')
})

test('builds clean excerpt from legacy HTML and image-only posts', () => {
  assert.equal(
    buildBlogExcerpt('<p>第一行</p><p><img src="/api/blog-images/files/x.jpg"></p><p>第二行</p>'),
    '第一行 第二行'
  )
  assert.equal(
    buildBlogExcerpt('<p><img src="/api/blog-images/files/only.jpg"></p>'),
    '查看文章中的图片内容'
  )
  assert.equal(htmlToCanonicalBlogContent('<p><br></p>'), '')
})
