<template>
  <section class="blog-home">
    <header class="hero">
      <div class="hero__content">
        <span class="hero__eyebrow">OPERATIONS JOURNAL</span>
        <h1>把每一次巡检，<br><em>写成可以传承的经验。</em></h1>
        <p>记录设备动态、值班经验与重要通知，让团队始终看见同一幅运行图景。</p>
        <div class="hero__meta">
          <span><strong>{{ totalPosts }}</strong> 篇文章</span>
          <span><strong>{{ authorCount }}</strong> 位作者</span>
        </div>
      </div>
      <div class="hero__aside">
        <div class="hero__orb"></div>
        <p>每日更新<br>共同沉淀</p>
        <el-button v-if="user" type="primary" round @click="openEditor()">发布文章</el-button>
      </div>
    </header>

    <div class="section-heading">
      <div>
        <span>Latest stories</span>
        <h2>最新动态</h2>
      </div>
      <el-button v-if="user" plain round @click="openEditor()">+ 新文章</el-button>
    </div>

    <div v-loading="loading" class="post-area">
      <div v-if="!loading && posts.length === 0" class="empty-state">
        <div class="empty-state__mark">✦</div>
        <h3>第一篇文章正在等待你</h3>
        <p>发布设备动态、经验总结或团队通知。</p>
        <el-button v-if="user" type="primary" round @click="openEditor()">开始发布</el-button>
      </div>

      <article v-if="featured" class="featured" @click="openReader(featured)">
        <div class="featured__media" :class="{ 'featured__media--empty': !featured.coverImage }">
          <img v-if="featured.coverImage" :src="imageUrl(featured.coverImage)" :alt="featured.title" fetchpriority="high" decoding="async">
          <span v-else>INSPECTION<br>JOURNAL</span>
        </div>
        <div class="featured__body">
          <span class="post-kicker">置顶 · {{ formatDate(featured.publishedAt) }}</span>
          <h3>{{ featured.title }}</h3>
          <p>{{ excerpt(featured.summary || featured.content) }}</p>
          <footer>
            <span>By {{ featured.author }}</span>
            <span class="read-more">阅读全文 →</span>
          </footer>
          <div v-if="canEdit(featured)" class="post-actions" @click.stop>
            <el-button link type="primary" @click="openEditor(featured)">编辑</el-button>
            <el-button v-if="canDelete(featured)" link type="danger" @click="removePost(featured)">删除</el-button>
          </div>
        </div>
      </article>

      <div class="post-grid">
        <article v-for="post in remainingPosts" :key="post.id" class="post-card" @click="openReader(post)">
          <div class="post-card__media" :class="{ 'post-card__media--empty': !post.coverImage }">
            <img v-if="post.coverImage" :src="imageUrl(post.coverImage)" :alt="post.title" loading="lazy" decoding="async">
            <span v-else>{{ post.title.slice(0, 1) }}</span>
          </div>
          <div class="post-card__body">
            <span class="post-kicker">{{ formatDate(post.publishedAt) }}</span>
            <h3>{{ post.title }}</h3>
            <p>{{ excerpt(post.summary || post.content) }}</p>
            <footer><span>{{ post.author }}</span><span>阅读 →</span></footer>
            <div v-if="canEdit(post)" class="post-actions" @click.stop>
              <el-button link type="primary" @click="openEditor(post)">编辑</el-button>
              <el-button v-if="canDelete(post)" link type="danger" @click="removePost(post)">删除</el-button>
            </div>
          </div>
        </article>
      </div>

      <div v-if="hasMore" class="load-more">
        <el-button plain round :loading="loadingMore" @click="loadMorePosts">加载更多文章</el-button>
      </div>
    </div>

    <el-dialog v-model="readerVisible" class="reader-dialog" width="min(760px, 92vw)" align-center>
      <article v-if="selectedPost" v-loading="readerLoading" class="reader">
        <img v-if="selectedPost.coverImage" :src="imageUrl(selectedPost.coverImage)" :alt="selectedPost.title" class="reader__cover" loading="lazy" decoding="async">
        <span class="post-kicker">{{ formatDate(selectedPost.publishedAt) }} · {{ selectedPost.author }}</span>
        <h2>{{ selectedPost.title }}</h2>
        <p v-if="selectedPost.summary" class="reader__summary">{{ selectedPost.summary }}</p>
        <div class="reader__content">
          <template v-for="(block, index) in contentBlocks(selectedPost.content)" :key="index">
            <img v-if="block.type === 'image'" :src="imageUrl(block.value)" :alt="block.alt" class="reader__content-image" loading="lazy" decoding="async">
            <p v-else>{{ block.value }}</p>
          </template>
        </div>
      </article>
    </el-dialog>

    <el-dialog v-model="editorVisible" :title="form.id ? '编辑文章' : '发布新文章'" width="min(680px, 94vw)" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="标题"><el-input v-model="form.title" maxlength="200" show-word-limit /></el-form-item>
        <el-form-item label="摘要"><el-input v-model="form.summary" type="textarea" :rows="2" maxlength="500" show-word-limit /></el-form-item>
        <el-form-item label="正文">
          <el-input v-model="form.content" type="textarea" :rows="10" />
          <div class="content-image-tools">
            <input ref="contentImageInput" type="file" multiple accept="image/jpeg,image/png,image/webp,image/gif" @change="uploadContentImages">
            <el-button :loading="uploadingContentImage" @click="contentImageInput?.click()">在正文中插入图片</el-button>
            <span>图片会插入到正文末尾，可继续在图片前后输入文字</span>
          </div>
          <div v-if="form.content" class="content-preview">
            <strong>正文预览</strong>
            <template v-for="(block, index) in contentBlocks(form.content)" :key="index">
              <img v-if="block.type === 'image'" :src="imageUrl(block.value)" :alt="block.alt">
              <p v-else>{{ block.value }}</p>
            </template>
          </div>
        </el-form-item>
        <el-form-item label="封面图（JPG / PNG 最大 10MB并自动压缩；WEBP / GIF 最大 2MB）">
          <label class="image-picker">
            <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" @change="selectImage">
            <span>{{ imageFile ? imageFile.name : '选择本地图片' }}</span>
          </label>
          <div v-if="imagePreview" class="image-preview">
            <img :src="imagePreview" alt="封面预览">
            <el-button link type="danger" @click="clearImage">移除封面</el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editorVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="savePost">{{ form.id ? '保存修改' : '发布文章' }}</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { apiFetch } from '../utils/api'
import {
  buildBlogExcerpt,
  normalizeBlogContent,
  parseBlogContentBlocks,
  resolveBlogImageUrl
} from '../utils/blogContent'

const PAGE_SIZE = 10
const props = defineProps({ user: { type: Object, default: null } })
const posts = ref([])
const loading = ref(false)
const loadingMore = ref(false)
const readerLoading = ref(false)
const saving = ref(false)
const page = ref(1)
const totalPosts = ref(0)
const hasMore = ref(false)
const readerVisible = ref(false)
const editorVisible = ref(false)
const selectedPost = ref(null)
const imageFile = ref(null)
const imagePreview = ref('')
const contentImageInput = ref(null)
const uploadingContentImage = ref(false)
const removeExistingImage = ref(false)
const form = ref({ id: null, title: '', summary: '', content: '' })

const isAdmin = computed(() => props.user?.role === 'admin')
const canEdit = post => Boolean(props.user) && (isAdmin.value || post?.author === props.user.username)
const canDelete = post => canEdit(post)
const featured = computed(() => posts.value[0] || null)
const remainingPosts = computed(() => posts.value.slice(1))
const authorCount = computed(() => new Set(posts.value.map(post => post.author)).size)

const imageUrl = resolveBlogImageUrl
const contentBlocks = parseBlogContentBlocks

const fetchPosts = async (append = false) => {
  const targetPage = append ? page.value + 1 : 1
  if (append) {
    loadingMore.value = true
  } else {
    loading.value = true
  }
  try {
    const response = await apiFetch(`/api/blog-posts?page=${targetPage}&size=${PAGE_SIZE}`)
    if (!response.ok) throw new Error('请求失败')
    const data = await response.json()
    const incoming = Array.isArray(data) ? data : (data.items || [])
    if (append) {
      const existingIds = new Set(posts.value.map(item => item.id))
      posts.value = [...posts.value, ...incoming.filter(item => !existingIds.has(item.id))]
    } else {
      posts.value = incoming
    }
    page.value = Array.isArray(data) ? 1 : (data.page || targetPage)
    totalPosts.value = Array.isArray(data) ? incoming.length : (data.total ?? posts.value.length)
    hasMore.value = Array.isArray(data) ? false : Boolean(data.hasMore)
  } catch (error) {
    ElMessage.error('获取首页文章失败')
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

const loadMorePosts = () => {
  if (!hasMore.value || loadingMore.value) return
  fetchPosts(true)
}

const fetchPostDetail = async (id) => {
  const response = await apiFetch(`/api/blog-posts/${id}`)
  if (!response.ok) throw new Error('加载文章详情失败')
  return response.json()
}

const formatDate = value => value
  ? new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' }).format(new Date(value))
  : ''
const excerpt = text => buildBlogExcerpt(text)
const openReader = async post => {
  selectedPost.value = post
  readerVisible.value = true
  if (post?.content) return
  readerLoading.value = true
  try {
    const detail = await fetchPostDetail(post.id)
    if (selectedPost.value?.id === detail.id) {
      selectedPost.value = detail
    }
  } catch (error) {
    ElMessage.error('获取文章详情失败')
  } finally {
    readerLoading.value = false
  }
}

const openEditor = async (post = null) => {
  let target = post
  if (post?.id) {
    try {
      target = await fetchPostDetail(post.id)
    } catch (error) {
      ElMessage.error('获取文章详情失败')
      return
    }
  }
  form.value = target
    ? { id: target.id, title: target.title, summary: target.summary || '', content: normalizeBlogContent(target.content) }
    : { id: null, title: '', summary: '', content: '' }
  imageFile.value = null
  imagePreview.value = imageUrl(target?.coverImage) || ''
  removeExistingImage.value = false
  editorVisible.value = true
}

const selectImage = event => {
  const file = event.target.files?.[0]
  if (!file) return
  imageFile.value = file
  imagePreview.value = URL.createObjectURL(file)
  removeExistingImage.value = false
}

const clearImage = () => {
  imageFile.value = null
  imagePreview.value = ''
  removeExistingImage.value = true
}

const uploadContentImages = async event => {
  const files = Array.from(event.target.files || [])
  if (!files.length) return
  uploadingContentImage.value = true
  try {
    for (const file of files) {
      const body = new FormData()
      body.append('image', file)
      const response = await apiFetch('/api/blog-images', { method: 'POST', body })
      const result = await response.json()
      if (!response.ok || !result.success) throw new Error(result.message || `${file.name} 上传失败`)
      const separator = form.value.content.trim() ? '\n\n' : ''
      form.value.content += `${separator}![${file.name}](${result.path})\n\n`
    }
    ElMessage.success(files.length > 1 ? `已插入 ${files.length} 张图片` : '图片已插入正文')
  } catch (error) {
    ElMessage.error(error.message || '正文图片上传失败')
  } finally {
    uploadingContentImage.value = false
    event.target.value = ''
  }
}

const savePost = async () => {
  if (!form.value.title.trim() || !form.value.content.trim()) {
    ElMessage.warning('请填写标题和正文')
    return
  }
  saving.value = true
  try {
    const body = new FormData()
    body.append('title', form.value.title)
    body.append('summary', form.value.summary)
    body.append('content', form.value.content)
    body.append('removeImage', String(removeExistingImage.value))
    if (imageFile.value) body.append('image', imageFile.value)
    const response = await apiFetch(form.value.id ? `/api/blog-posts/${form.value.id}` : '/api/blog-posts', {
      method: form.value.id ? 'PUT' : 'POST', body
    })
    const result = await response.json()
    if (!response.ok || !result.success) throw new Error(result.message || '保存失败')
    editorVisible.value = false
    ElMessage.success(form.value.id ? '文章已更新' : '文章已发布')
    await fetchPosts()
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

const removePost = post => {
  ElMessageBox.confirm(`确定删除《${post.title}》吗？`, '删除文章', { type: 'warning' })
    .then(async () => {
      const response = await apiFetch(`/api/blog-posts/${post.id}`, { method: 'DELETE' })
      if (!response.ok) throw new Error('删除失败')
      ElMessage.success('文章已删除')
      await fetchPosts()
    })
    .catch(error => { if (error !== 'cancel') ElMessage.error('删除失败') })
}

onMounted(fetchPosts)
</script>

<style scoped>
.blog-home { --ink: #17221d; --paper: #f7f4ed; --accent: #d85b35; max-width: 1240px; margin: 0 auto; color: var(--ink); }
.hero { position: relative; display: grid; grid-template-columns: minmax(0, 1fr) 270px; min-height: 420px; overflow: hidden; border-radius: 28px; background: var(--paper); box-shadow: 0 24px 70px rgba(35, 49, 42, .12); }
.hero::before { position: absolute; inset: 0; background: linear-gradient(120deg, transparent 55%, rgba(216, 91, 53, .08)); content: ''; }
.hero__content { position: relative; z-index: 1; padding: 68px 72px 52px; }
.hero__eyebrow, .post-kicker, .section-heading span { color: var(--accent); font-size: 12px; font-weight: 800; letter-spacing: .16em; text-transform: uppercase; }
.hero h1 { margin: 22px 0 20px; font-family: Georgia, 'Noto Serif SC', serif; font-size: clamp(40px, 5vw, 68px); font-weight: 500; line-height: 1.12; letter-spacing: -.035em; }
.hero h1 em { color: var(--accent); font-weight: 500; }
.hero__content > p { max-width: 650px; color: #657068; font-size: 17px; line-height: 1.8; }
.hero__meta { display: flex; gap: 28px; margin-top: 38px; color: #718078; }
.hero__meta strong { color: var(--ink); font-size: 24px; }
.hero__aside { position: relative; display: flex; z-index: 1; flex-direction: column; align-items: center; justify-content: center; gap: 24px; background: #20372e; color: white; text-align: center; }
.hero__aside p { font-family: Georgia, serif; font-size: 24px; line-height: 1.5; }
.hero__orb { width: 98px; height: 98px; border: 1px solid rgba(255,255,255,.35); border-radius: 50%; background: radial-gradient(circle at 35% 35%, #f2b38e 0 10%, #d85b35 35%, #7b2c1c 72%); box-shadow: 0 16px 45px rgba(0,0,0,.3); }
.section-heading { display: flex; align-items: end; justify-content: space-between; margin: 64px 2px 24px; }
.section-heading h2 { margin: 5px 0 0; font-family: Georgia, 'Noto Serif SC', serif; font-size: 34px; }
.post-area { min-height: 240px; }
.empty-state { padding: 76px 20px; border: 1px dashed #cfd8d2; border-radius: 24px; background: #fff; text-align: center; }
.empty-state__mark { color: var(--accent); font-size: 42px; }
.empty-state h3 { margin: 14px 0 8px; font-family: Georgia, serif; font-size: 26px; }
.empty-state p { margin-bottom: 24px; color: #7b857f; }
.featured { display: grid; grid-template-columns: 1.12fr .88fr; overflow: hidden; min-height: 400px; border-radius: 24px; background: #fff; box-shadow: 0 18px 50px rgba(32,55,46,.1); cursor: pointer; transition: transform .25s ease, box-shadow .25s ease; }
.featured:hover, .post-card:hover { transform: translateY(-5px); box-shadow: 0 24px 60px rgba(32,55,46,.16); }
.featured__media, .post-card__media { overflow: hidden; background: #d9dfd8; }
.featured__media img, .post-card__media img, .reader__cover { width: 100%; height: 100%; object-fit: cover; }
.featured__media--empty { display: grid; place-items: center; background: linear-gradient(145deg, #24483a, #182d25); color: rgba(255,255,255,.72); font-family: Georgia, serif; font-size: 38px; letter-spacing: .12em; line-height: 1.5; text-align: center; }
.featured__body { display: flex; flex-direction: column; justify-content: center; padding: 48px; }
.featured h3, .post-card h3 { margin: 13px 0 15px; font-family: Georgia, 'Noto Serif SC', serif; font-size: 34px; line-height: 1.28; }
.featured__body > p, .post-card__body > p { color: #69756e; line-height: 1.75; }
.featured footer, .post-card footer { display: flex; justify-content: space-between; margin-top: 30px; color: #78847d; font-size: 13px; }
.read-more { color: var(--accent); font-weight: 700; }
.post-actions { display: flex; margin-top: 10px; }
.post-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 24px; margin-top: 24px; }
.post-card { overflow: hidden; border-radius: 20px; background: #fff; box-shadow: 0 12px 34px rgba(32,55,46,.08); cursor: pointer; transition: transform .25s ease, box-shadow .25s ease; }
.post-card__media { height: 205px; }
.post-card__media--empty { display: grid; place-items: center; background: linear-gradient(135deg, #e6ddd1, #c8d4cc); color: #476256; font-family: Georgia, serif; font-size: 64px; }
.post-card__body { padding: 25px; }
.post-card h3 { min-height: 58px; font-size: 23px; }
.post-card__body > p { display: -webkit-box; min-height: 76px; overflow: hidden; -webkit-box-orient: vertical; -webkit-line-clamp: 3; }
.load-more { display: flex; justify-content: center; margin-top: 28px; }
.reader { padding: 4px 16px 22px; }
.reader__cover { height: 330px; margin-bottom: 30px; border-radius: 16px; }
.reader h2 { margin: 12px 0; font-family: Georgia, 'Noto Serif SC', serif; font-size: 38px; line-height: 1.3; }
.reader__summary { padding-left: 18px; border-left: 3px solid var(--accent); color: #647168; font-size: 17px; line-height: 1.7; }
.reader__content { margin-top: 28px; color: #334039; font-size: 16px; line-height: 2; }
.reader__content p, .content-preview p { margin: 0; white-space: pre-wrap; }
.reader__content-image { display: block; width: 100%; max-height: 620px; margin: 22px 0; border-radius: 14px; object-fit: contain; background: #f2f4f2; }
.image-picker { display: flex; align-items: center; justify-content: center; width: 100%; min-height: 46px; border: 1px dashed #b9c5bd; border-radius: 10px; color: #596860; cursor: pointer; }
.image-picker input { display: none; }
.image-preview { display: flex; align-items: center; gap: 14px; width: 100%; margin-top: 12px; }
.image-preview img { width: 150px; height: 90px; border-radius: 10px; object-fit: cover; }
.content-image-tools { display: flex; align-items: center; flex-wrap: wrap; gap: 10px; width: 100%; margin-top: 10px; color: #7b857f; font-size: 12px; }
.content-image-tools input { display: none; }
.content-preview { overflow: auto; width: 100%; max-height: 380px; margin-top: 14px; padding: 16px; border: 1px solid #e1e7e3; border-radius: 12px; background: #f8faf8; color: #334039; line-height: 1.8; }
.content-preview > strong { display: block; margin-bottom: 10px; color: #66736b; font-size: 12px; }
.content-preview img { display: block; max-width: 100%; max-height: 300px; margin: 14px auto; border-radius: 10px; object-fit: contain; }
@media (max-width: 900px) { .hero { grid-template-columns: 1fr; } .hero__aside { flex-direction: row; padding: 28px; } .hero__orb { width: 72px; height: 72px; } .post-grid { grid-template-columns: repeat(2, 1fr); } .featured { grid-template-columns: 1fr; } .featured__media { height: 320px; } }
@media (max-width: 600px) {
  .blog-home { width: 100%; margin: 0; }
  .hero { min-height: 0; border-radius: 18px; }
  .hero__content { padding: 36px 22px 30px; }
  .hero h1 { margin-top: 16px; font-size: clamp(34px, 11vw, 42px); line-height: 1.16; }
  .hero__content > p { font-size: 15px; line-height: 1.75; }
  .hero__meta { gap: 20px; margin-top: 28px; }
  .hero__meta strong { font-size: 21px; }
  .hero__aside { min-height: 122px; padding: 22px; justify-content: space-between; gap: 14px; }
  .hero__aside p { font-size: 17px; }
  .hero__orb { width: 62px; height: 62px; }
  .section-heading { margin: 38px 2px 18px; }
  .section-heading h2 { font-size: 29px; }
  .section-heading .el-button { padding: 8px 13px; }
  .post-grid { grid-template-columns: 1fr; gap: 18px; margin-top: 18px; }
  .featured { border-radius: 18px; }
  .featured__media { height: 220px; }
  .featured__body { padding: 24px 20px; }
  .featured h3 { min-height: 0; font-size: 27px; }
  .featured footer, .post-card footer { gap: 12px; margin-top: 22px; }
  .post-card { border-radius: 17px; }
  .post-card__media { height: 210px; }
  .post-card__body { padding: 21px; }
  .post-card h3 { min-height: 0; font-size: 22px; }
  .post-card__body > p { min-height: 0; }
  .reader { padding: 0 2px 16px; }
  .reader h2 { font-size: 28px; }
  .reader__cover { height: 210px; margin-bottom: 22px; }
  .reader__content { font-size: 15px; line-height: 1.85; }
  .reader__content-image { margin: 16px 0; border-radius: 10px; }
  .content-image-tools { align-items: flex-start; flex-direction: column; }
}
</style>
