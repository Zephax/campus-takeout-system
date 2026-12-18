<template>
  <div class="page-container ai-page">
    <div class="page-head">
      <div>
        <h2>AI 点餐助手</h2>
        <p class="sub">告诉我预算、口味和想吃的类型，我帮你从在售菜品里挑</p>
      </div>
      <div class="head-right">
        <el-select
          v-model="shopId"
          size="small"
          clearable
          placeholder="全部营业店铺"
          class="shop-select"
          @change="resetChat"
        >
          <el-option
            v-for="shop in shopOptions"
            :key="shop.id"
            :label="shop.shopName"
            :value="shop.id"
          />
        </el-select>
        <el-button link type="primary" @click="resetChat">重新开始</el-button>
      </div>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-card class="chat-card" shadow="never">
      <div ref="scrollRef" class="messages">
        <div v-for="(message, index) in messages" :key="index" class="msg" :class="message.role">
          <div class="avatar">{{ message.role === 'user' ? '我' : 'AI' }}</div>
          <div class="bubble" :class="{ typing: message.streaming }">
            <div class="text">
              {{ message.text || (message.streaming ? '正在为你挑选...' : '') }}
            </div>
            <div v-if="message.products && message.products.length" class="rec-list">
              <div v-for="product in message.products" :key="product.id" class="rec">
                <el-image
                  v-if="product.image"
                  class="rec-img"
                  :src="product.image"
                  fit="cover"
                  @error="hideRecImage(product)"
                />
                <div class="rec-main">
                  <div class="rec-name">
                    {{ product.name }}
                    <el-tag
                      v-if="product.spicyLevel > 0"
                      size="small"
                      :type="spicyOf(product.spicyLevel).type"
                      effect="plain"
                      class="rec-spicy"
                    >
                      {{ spicyOf(product.spicyLevel).label }}
                    </el-tag>
                    <span v-if="product.shopName" class="rec-shop">{{ product.shopName }}</span>
                  </div>
                  <div v-if="product.rating" class="rec-rating">
                    ★{{ formatRating(product.rating) }} · {{ product.reviewCount }} 条评价
                  </div>
                  <div class="rec-desc">{{ product.reason || product.description || '推荐菜品' }}</div>
                </div>
                <div class="rec-right">
                  <span class="rec-price">¥{{ formatMoney(product.price) }}</span>
                  <el-button
                    size="small"
                    type="primary"
                    plain
                    :loading="addingId === product.id"
                    @click="addToCart(product)"
                  >
                    加入购物车{{ product.quantity > 1 ? ` ×${product.quantity}` : '' }}
                  </el-button>
                </div>
              </div>
            </div>
            <div v-if="message.clarify" class="clarify-chips">
              <el-tag
                v-for="prompt in quickPrompts"
                :key="prompt"
                class="quick-tag"
                effect="plain"
                @click="send(prompt)"
              >
                {{ prompt }}
              </el-tag>
            </div>
          </div>
        </div>
      </div>

      <div class="quick">
        <el-tag
          v-for="prompt in quickPrompts"
          :key="prompt"
          class="quick-tag"
          effect="plain"
          @click="send(prompt)"
        >
          {{ prompt }}
        </el-tag>
      </div>

      <div class="input-area">
        <el-input
          v-model="input"
          type="textarea"
          :rows="2"
          resize="none"
          maxlength="200"
          placeholder="例如：20 元以内，不要辣，想吃米饭"
          @keydown.enter.exact.prevent="send()"
        />
        <el-button type="primary" :loading="sending" :disabled="!input.trim()" @click="send()">
          发送
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { chat, chatStream, listAiSessions, getSessionMessages } from '@/api/ai'
import { getShopList } from '@/api/shop'
import { addCartItem } from '@/api/cart'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatMoney } from '@/utils/format'

const GREETING =
  '你好，我是 AI 点餐助手。可以告诉我预算（如“20 元以内”）、口味（“不要辣”“清淡”），或者直接说想吃什么，我会从在售菜品里帮你挑。'

const messages = ref([{ role: 'assistant', text: GREETING, products: [] }])
const input = ref('')
const sending = ref(false)
const addingId = ref(0)
const scrollRef = ref(null)
const sessionId = ref(genSessionId())
const llmAvailable = ref(null)
const shopOptions = ref([])
const shopId = ref(null)

function genSessionId() {
  return crypto?.randomUUID?.() || `${Date.now()}-${Math.random().toString(16).slice(2)}`
}

const quickPrompts = ['20 元以内', '不要辣，想吃米饭', '来一份轻食沙拉', '推荐点饮品']

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：未调用 AI 接口，当前使用本地规则推荐'
  if (apiStatus.degraded) return `AI 服务暂不可用（${apiStatus.reason}），已降级为本地规则推荐`
  if (llmAvailable.value === false) return '未配置大模型，当前为本地规则模式，多轮上下文理解有限'
  return ''
})

function scrollToBottom() {
  nextTick(() => {
    if (scrollRef.value) {
      scrollRef.value.scrollTop = scrollRef.value.scrollHeight
    }
  })
}

function normalizeProducts(result) {
  const list = result?.products || result?.recommendations || []
  if (!Array.isArray(list)) return []
  return list
    .map((item) => ({
      id: item.id ?? item.productId,
      name: item.name || item.productName || '推荐菜品',
      price: item.price,
      shopName: item.shopName || '',
      description: item.description || '',
      reason: item.reason || '',
      image: item.image || '',
      rating: item.rating ?? null,
      reviewCount: item.reviewCount ?? null,
      spicyLevel: item.spicyLevel ?? 0,
      quantity: item.quantity || 1
    }))
    .filter((item) => item.id)
}

/** 图片加载失败时隐藏该图，避免破版 */
function hideRecImage(product) {
  product.image = ''
}

/** 评分展示：后端返回 4.7 这类一位小数 */
function formatRating(value) {
  const num = Number(value)
  return Number.isNaN(num) ? '' : num.toFixed(1)
}

/** 把最终响应写回消息对象：流式与回退两条链路共用 */
function finishAssistant(message, result) {
  message.streaming = false
  message.text = result?.reply || message.text || '我按你的要求挑了几样，看看合不合胃口。'
  message.products = normalizeProducts(result)
  message.clarify = result?.clarify === true
  llmAvailable.value = result?.llmAvailable ?? null
}

const SPICY_LEVELS = [
  { value: 0, label: '不辣', type: 'info' },
  { value: 1, label: '微辣', type: 'success' },
  { value: 2, label: '中辣', type: 'warning' },
  { value: 3, label: '超辣', type: 'danger' }
]

function spicyOf(level) {
  return SPICY_LEVELS.find((item) => item.value === Number(level)) || SPICY_LEVELS[0]
}

async function send(preset) {
  const content = (typeof preset === 'string' ? preset : input.value).trim()
  if (!content || sending.value) return

  messages.value.push({ role: 'user', text: content })
  input.value = ''
  sending.value = true
  scrollToBottom()

  // 演示模式：不发真实请求，直接走非流式链路（withFallback 自动落 mock）
  if (isDemoMode()) {
    try {
      const result = await chat({ message: content, sessionId: sessionId.value, shopId: shopId.value || undefined })
      const demoMessage = { role: 'assistant', text: '', products: [] }
      finishAssistant(demoMessage, result)
      messages.value.push(demoMessage)
    } catch (error) {
      messages.value.push({
        role: 'assistant',
        text: '抱歉，这次没能帮你挑到合适的菜，换个说法再试试？'
      })
    } finally {
      sending.value = false
      scrollToBottom()
    }
    return
  }

  // 占位消息：流式期间逐块追加，失败时按引用移除整条替换
  const assistant = { role: 'assistant', text: '', products: [], streaming: true }
  messages.value.push(assistant)

  try {
    await chatStream(
      { message: content, sessionId: sessionId.value, shopId: shopId.value || undefined },
      {
        onDelta(text) {
          assistant.text += text
          scrollToBottom()
        },
        onDone(result) {
          finishAssistant(assistant, result)
          scrollToBottom()
        }
      }
    )
  } catch (error) {
    const index = messages.value.indexOf(assistant)
    if (index !== -1) messages.value.splice(index, 1)
    if (error?.status === 401) return
    // 流式不可用（后端未重启/网络异常）：回退原非流式接口，保留 mock 降级
    try {
      const result = await chat({ message: content, sessionId: sessionId.value, shopId: shopId.value || undefined })
      const fallbackMessage = { role: 'assistant', text: '', products: [] }
      finishAssistant(fallbackMessage, result)
      messages.value.push(fallbackMessage)
    } catch (fallbackError) {
      messages.value.push({
        role: 'assistant',
        text: '抱歉，这次没能帮你挑到合适的菜，换个说法再试试？'
      })
    }
  } finally {
    sending.value = false
    scrollToBottom()
  }
}

async function addToCart(product) {
  if (!product?.id) return
  addingId.value = product.id
  try {
    // 按意图数量加购：如「两份米饭」一次加入两件
    await addCartItem({ productId: product.id, quantity: product.quantity || 1 })
    ElMessage.success(`已加入购物车：${product.name}`)
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    addingId.value = 0
  }
}

function resetChat() {
  messages.value = [{ role: 'assistant', text: GREETING, products: [] }]
  input.value = ''
  sessionId.value = genSessionId()
}

/**
 * 进入页面时自动恢复最近一次会话：沿用原 sessionId（多轮上下文连续），
 * 推荐卡片与澄清 chips 一并还原。演示模式/无历史/接口异常均保持欢迎语。
 */
async function restoreLastSession() {
  if (isDemoMode()) return
  try {
    const sessions = await listAiSessions(1)
    const latest = sessions?.[0]
    if (!latest?.sessionId) return
    const history = await getSessionMessages(latest.sessionId)
    if (!Array.isArray(history) || history.length === 0) return

    const restored = history.map((msg) => {
      if (msg.role === 'user') {
        return { role: 'user', text: msg.content || '' }
      }
      return {
        role: 'assistant',
        text: msg.content || '',
        products: normalizeProducts({ products: msg.products }),
        clarify: msg.clarify === true
      }
    })
    messages.value = restored
    sessionId.value = latest.sessionId
    llmAvailable.value = null
    scrollToBottom()
  } catch (error) {
    // 恢复失败不影响聊天：保留欢迎语与全新会话
  }
}

onMounted(restoreLastSession)

/** 加载营业中的店铺列表，供「店铺范围」下拉选择 */
async function loadShopOptions() {
  if (isDemoMode()) return
  try {
    const page = await getShopList({ current: 1, size: 50 })
    const records = page?.records || []
    shopOptions.value = records.filter((shop) => shop.businessStatus === 'OPEN')
  } catch (error) {
    // 店铺列表加载失败不影响聊天，下拉保持空（全部店铺模式）
  }
}

onMounted(loadShopOptions)
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 16px;
}
.page-head h2 {
  margin: 0 0 6px;
  font-size: 22px;
}
.head-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.shop-select {
  width: 190px;
}
.sub {
  margin: 0;
  color: #909399;
  font-size: 13px;
}
.hint {
  margin-bottom: 12px;
}
.chat-card :deep(.el-card__body) {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 260px);
  min-height: 420px;
  padding: 0;
}
.messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px 20px;
  background: #faf9f7;
}
.msg {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
}
.msg.user {
  flex-direction: row-reverse;
}
.avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: linear-gradient(135deg, #00e5ff, #2d7df6);
  color: #fff;
  font-size: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow:
    0 0 0 3px rgba(0, 229, 255, 0.16),
    0 0 14px rgba(0, 229, 255, 0.45);
}
.msg.user .avatar {
  background: var(--grad-brand);
  box-shadow:
    0 0 0 3px rgba(255, 138, 0, 0.16),
    0 0 14px rgba(255, 138, 0, 0.35);
}
.bubble {
  max-width: 76%;
  padding: 10px 14px;
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 14px;
  font-size: 14px;
  line-height: 1.6;
  box-shadow: 0 2px 8px rgba(120, 80, 20, 0.05);
}
/* AI 气泡：浅灰底、靠头像一侧小圆角 */
.msg.assistant .bubble {
  background: #f6f7f9;
  border-color: #eceef2;
  border-top-left-radius: 4px;
}
/* 用户气泡：橙黄渐变 + 白字 */
.msg.user .bubble {
  background: var(--grad-brand);
  border-color: transparent;
  color: #fff;
  border-top-right-radius: 4px;
  box-shadow: 0 6px 16px rgba(255, 122, 0, 0.28);
}
.msg.assistant .bubble.typing {
  color: #909399;
}
.text {
  white-space: pre-wrap;
  word-break: break-word;
}
.rec-list {
  margin-top: 10px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.rec {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 10px;
  background: #fffbf5;
  border: 1px solid #ffe8cc;
  border-radius: 10px;
  transition: box-shadow 0.2s ease, border-color 0.2s ease;
}
.rec:hover {
  border-color: #ffc27a;
  box-shadow: 0 4px 14px rgba(255, 122, 0, 0.12);
}
.rec-img {
  width: 56px;
  height: 56px;
  border-radius: 8px;
  flex-shrink: 0;
}
.clarify-chips {
  margin-top: 10px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.rec-main {
  min-width: 0;
}
.rec-name {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
  font-weight: 600;
  font-size: 13px;
}
.rec-spicy {
  flex-shrink: 0;
}
.rec-shop {
  margin-left: 6px;
  color: #909399;
  font-size: 12px;
  font-weight: 400;
}
.rec-rating {
  margin-top: 2px;
  color: #f7ba2a;
  font-size: 12px;
}
.rec-desc {
  margin-top: 2px;
  color: #909399;
  font-size: 12px;
}
.rec-right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}
.rec-price {
  color: var(--brand-price);
  font-weight: 600;
}
.quick {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  padding: 10px 20px 0;
}
.quick-tag {
  cursor: pointer;
  border-radius: 999px;
  padding: 4px 14px;
  background: #fff8f0;
  border-color: #ffd8a8;
  color: var(--brand-primary-strong);
  transition: all 0.2s ease;
}
.quick-tag:hover {
  background: #fff1e0;
  border-color: var(--brand-primary);
  box-shadow: 0 0 0 3px rgba(255, 122, 0, 0.12);
}
/* 底部输入栏：白底轻阴影 */
.input-area {
  display: flex;
  gap: 12px;
  align-items: flex-end;
  margin: 10px 12px 12px;
  padding: 10px 14px;
  border-radius: 14px;
  background: #fff;
  border: 1px solid var(--border-color);
  box-shadow: 0 4px 16px rgba(120, 80, 20, 0.07);
}
.input-area .el-textarea {
  flex: 1;
}
</style>