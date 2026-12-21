<template>
  <div class="s-page ai-page">
    <!-- 顶部：品牌标识 + 功能说明 + 店铺范围 + 新建对话 -->
    <div class="ai-hero">
      <div class="ai-hero-main">
        <img class="ai-logo" :src="logoImg" alt="福享送" />
        <div class="ai-hero-text">
          <h2>福小厨</h2>
          <p>福享送智能点餐助手，告诉我预算、口味和想吃的类型，我帮你从在售菜品里挑</p>
        </div>
      </div>
      <div class="ai-hero-tools">
        <el-select
          v-model="shopId"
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
        <el-button type="primary" round @click="resetChat">
          <el-icon><Plus /></el-icon>
          <span>新建对话</span>
        </el-button>
      </div>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <div class="chat-card s-card">
      <div ref="scrollRef" class="messages">
        <!-- 欢迎区 -->
        <div v-if="messages.length === 0" class="welcome">
          <div class="welcome-emoji">🍽️</div>
          <h3>今天想吃点什么？</h3>
          <p>告诉我你的预算和口味，我来帮你推荐。</p>
          <div class="welcome-prompts">
            <button
              v-for="prompt in quickPrompts"
              :key="prompt"
              type="button"
              class="welcome-prompt"
              @click="send(prompt)"
            >
              {{ prompt }}
            </button>
          </div>
        </div>

        <!-- 消息列表：用户 / AI 气泡区分 -->
        <div v-for="(message, index) in messages" :key="index" class="msg" :class="message.role">
          <div class="avatar">
            <img v-if="message.role !== 'user'" class="avatar-img" :src="logoImg" alt="福小厨" />
            <span v-else>我</span>
          </div>
          <div class="bubble" :class="{ typing: message.streaming }">
            <div class="text">
              {{ message.text || (message.streaming ? '正在为你挑选...' : '') }}
            </div>

            <!-- 推荐商品卡片：真实商品 + 推荐理由 + 加入购物车 -->
            <div v-if="message.products && message.products.length" class="rec-list">
              <div v-for="product in message.products" :key="product.id" class="rec">
                <div class="rec-thumb">
                  <el-image v-if="product.image" class="rec-img" :src="product.image" fit="cover" lazy>
                    <template #error>
                      <span class="rec-letter">{{ (product.name || '菜').slice(0, 1) }}</span>
                    </template>
                  </el-image>
                  <span v-else class="rec-letter">{{ (product.name || '菜').slice(0, 1) }}</span>
                </div>
                <div class="rec-main">
                  <div class="rec-name">
                    {{ product.name }}
                    <span v-if="product.spicyLevel > 0" class="spicy" :class="'lv' + product.spicyLevel">
                      {{ spicyOf(product.spicyLevel).label }}
                    </span>
                    <span v-if="product.shopName" class="rec-shop">{{ product.shopName }}</span>
                  </div>
                  <div v-if="product.rating" class="rec-rating">
                    ★ {{ formatRating(product.rating) }} · {{ product.reviewCount }} 条评价
                  </div>
                  <div class="rec-desc">{{ product.reason || product.description || '推荐菜品' }}</div>
                </div>
                <div class="rec-right">
                  <span class="rec-price">¥{{ formatMoney(product.price) }}</span>
                  <el-button
                    size="small"
                    type="primary"
                    :loading="addingId === product.id"
                    @click="addToCart(product)"
                  >
                    加入购物车{{ product.quantity > 1 ? ` ×${product.quantity}` : '' }}
                  </el-button>
                </div>
              </div>
            </div>

            <!-- 澄清追问时的快捷选项 -->
            <div v-if="message.clarify" class="clarify-chips">
              <button
                v-for="prompt in quickPrompts"
                :key="prompt"
                type="button"
                class="mini-prompt"
                @click="send(prompt)"
              >
                {{ prompt }}
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- 快捷问题 -->
      <div class="quick">
        <span class="quick-label">快捷提问：</span>
        <button
          v-for="prompt in quickPrompts"
          :key="prompt"
          type="button"
          class="mini-prompt"
          @click="send(prompt)"
        >
          {{ prompt }}
        </button>
      </div>

      <!-- 输入区 -->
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
        <el-button type="primary" size="large" class="send-btn" :loading="sending" :disabled="!input.trim()" @click="send()">
          发送
        </el-button>
      </div>
      <p class="input-hint">按 Enter 发送 · 最多 200 字 · 推荐结果均来自真实在售菜品，确认后才会加入购物车</p>
    </div>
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
import logoImg from '@/assets/logo.png'

const messages = ref([])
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

const quickPrompts = [
  '20 元以内吃什么？',
  '今天想吃点米饭。',
  '推荐不辣的美食。',
  '想喝一杯奶茶。',
  '帮我搭配一顿午餐。'
]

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
    window.dispatchEvent(new Event('cart-updated'))
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    addingId.value = 0
  }
}

function resetChat() {
  messages.value = []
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
/* —— 顶部品牌区 —— */
.ai-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 14px;
  padding: 18px 20px;
  border-radius: var(--s-radius-lg);
  background: linear-gradient(120deg, #fff8e8 0%, #ffedc4 100%);
  border: 1px solid #f7e0a8;
}
.ai-hero-main {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}
.ai-logo {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  object-fit: cover;
  flex-shrink: 0;
  box-shadow: 0 6px 16px rgba(113, 59, 32, 0.18);
}
.ai-hero-text h2 {
  margin: 0;
  font-size: 21px;
  font-weight: 800;
  color: var(--s-brown);
  letter-spacing: 0.5px;
}
.ai-hero-text p {
  margin: 5px 0 0;
  font-size: 13px;
  color: #9a6a44;
}
.ai-hero-tools {
  display: flex;
  align-items: center;
  gap: 10px;
}
.shop-select {
  width: 190px;
}
.hint {
  margin-top: 12px;
}

/* —— 聊天卡片 —— */
.chat-card {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  height: calc(100vh - 300px);
  min-height: 460px;
  overflow: hidden;
}
.messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px 22px;
  background: #fdfcf9;
}

/* —— 欢迎区 —— */
.welcome {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 36px 16px 20px;
}
.welcome-emoji {
  width: 68px;
  height: 68px;
  border-radius: 50%;
  background: var(--s-bg-cream);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32px;
  box-shadow: 0 6px 16px rgba(113, 59, 32, 0.08);
}
.welcome h3 {
  margin: 16px 0 0;
  font-size: 22px;
  font-weight: 800;
  color: var(--s-text-primary);
}
.welcome p {
  margin: 8px 0 0;
  font-size: 14px;
  color: var(--s-text-secondary);
}
.welcome-prompts {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
  margin-top: 20px;
  max-width: 560px;
}
.welcome-prompt {
  padding: 8px 16px;
  border-radius: 999px;
  border: 1px solid #f7e0a8;
  background: var(--s-bg-cream);
  color: var(--s-brown);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
}
.welcome-prompt:hover {
  border-color: var(--s-primary);
  background: #fff;
  color: var(--s-orange);
  box-shadow: 0 4px 12px rgba(249, 115, 22, 0.16);
}

/* —— 消息气泡 —— */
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
  background: #fff;
  border: 1px solid var(--s-border);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  overflow: hidden;
}
.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.msg.user .avatar {
  background: linear-gradient(135deg, var(--warm-gold, #ffb547), var(--warm-orange, #f97316));
  border-color: transparent;
}
.bubble {
  max-width: 76%;
  padding: 10px 14px;
  background: #fff;
  border: 1px solid var(--s-border);
  border-radius: 14px;
  font-size: 14px;
  line-height: 1.6;
  color: var(--s-text-primary);
  box-shadow: 0 2px 8px rgba(113, 59, 32, 0.05);
}
/* AI 气泡：浅暖灰底、靠头像一侧小圆角 */
.msg.assistant .bubble {
  background: #f7f4ee;
  border-color: #efe7d9;
  border-top-left-radius: 4px;
}
/* 用户气泡：品牌渐变 + 白字 */
.msg.user .bubble {
  background: linear-gradient(135deg, var(--warm-orange, #f97316), var(--warm-orange-deep, #ea580c));
  border-color: transparent;
  color: #fff;
  border-top-right-radius: 4px;
  box-shadow: 0 6px 16px rgba(249, 115, 22, 0.26);
}
.msg.assistant .bubble.typing {
  color: var(--s-text-secondary);
}
.text {
  white-space: pre-wrap;
  word-break: break-word;
}

/* —— 推荐商品卡片 —— */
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
  padding: 10px;
  background: #fff;
  border: 1px solid #f7e3b8;
  border-radius: 12px;
  transition: box-shadow 0.2s ease, border-color 0.2s ease;
}
.rec:hover {
  border-color: #ffcf8a;
  box-shadow: 0 4px 14px rgba(249, 115, 22, 0.12);
}
.rec-thumb {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  background: linear-gradient(135deg, #fff6e3, #ffe9c7);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  flex-shrink: 0;
  aspect-ratio: 1 / 1;
}
.rec-img {
  width: 100%;
  height: 100%;
}
.rec-letter {
  font-size: 22px;
  font-weight: 800;
  color: #e8a13a;
  opacity: 0.85;
}
.rec-main {
  min-width: 0;
  flex: 1;
}
.rec-name {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
  font-weight: 700;
  font-size: 13px;
  color: var(--s-text-primary);
}
.spicy {
  flex-shrink: 0;
  padding: 1px 7px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 600;
}
.spicy.lv1 {
  color: #2f9e44;
  background: #e9f7ec;
}
.spicy.lv2 {
  color: #d97706;
  background: #fef3e2;
}
.spicy.lv3 {
  color: #dc2626;
  background: #fdecec;
}
.rec-shop {
  margin-left: 4px;
  color: var(--s-text-secondary);
  font-size: 12px;
  font-weight: 400;
}
.rec-rating {
  margin-top: 2px;
  color: var(--s-orange);
  font-size: 12px;
  font-weight: 600;
}
.rec-desc {
  margin-top: 2px;
  color: var(--s-text-secondary);
  font-size: 12px;
  line-height: 1.5;
}
.rec-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 6px;
  flex-shrink: 0;
}
.rec-price {
  color: var(--s-price);
  font-weight: 800;
  font-size: 15px;
}
.clarify-chips {
  margin-top: 10px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

/* —— 快捷提问 —— */
.quick {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  padding: 10px 20px 0;
  border-top: 1px solid var(--s-border);
}
.quick-label {
  font-size: 12px;
  color: var(--s-text-muted);
}
.mini-prompt {
  cursor: pointer;
  padding: 4px 13px;
  border-radius: 999px;
  background: var(--s-bg-cream);
  border: 1px solid #f7e0a8;
  color: var(--s-brown);
  font-size: 12px;
  font-weight: 600;
  transition: all 0.2s ease;
}
.mini-prompt:hover {
  background: #fff;
  border-color: var(--s-primary);
  color: var(--s-orange);
  box-shadow: 0 0 0 3px rgba(255, 181, 46, 0.16);
}

/* —— 输入区 —— */
.input-area {
  display: flex;
  gap: 12px;
  align-items: flex-end;
  margin: 10px 14px 6px;
  padding: 10px 14px;
  border-radius: 14px;
  background: #fff;
  border: 1px solid var(--s-border);
  box-shadow: 0 4px 16px rgba(113, 59, 32, 0.07);
}
.input-area .el-textarea {
  flex: 1;
}
.send-btn {
  flex-shrink: 0;
  min-width: 92px;
  height: 44px;
  border-radius: 12px;
}
.input-hint {
  margin: 0 0 12px;
  text-align: center;
  font-size: 12px;
  color: var(--s-text-muted);
}

@media (max-width: 768px) {
  .ai-hero-tools {
    width: 100%;
  }
  .shop-select {
    flex: 1;
    width: auto;
  }
  .chat-card {
    height: calc(100vh - 280px);
    min-height: 420px;
  }
  .messages {
    padding: 14px;
  }
  .bubble {
    max-width: 86%;
  }
  .rec {
    flex-wrap: wrap;
  }
  .rec-right {
    flex-direction: row;
    align-items: center;
    width: 100%;
    justify-content: space-between;
  }
  .quick {
    padding: 8px 12px 0;
  }
}
</style>
