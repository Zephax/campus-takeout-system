<template>
  <div class="page-container">
    <div class="page-head">
      <div>
        <h2>商家管理</h2>
        <p class="sub">审核商家入驻与店铺资料修改申请，管理店铺营业状态及强制关闭管控</p>
      </div>
      <el-button :loading="refreshing" @click="refreshActive">
        <el-icon><Refresh /></el-icon>
        <span>刷新</span>
      </el-button>
    </div>

    <el-alert v-if="hint" class="hint" :title="hint" type="warning" :closable="false" show-icon />

    <el-tabs v-model="activeTab" class="admin-tabs" @tab-change="handleTabChange">
      <!-- 商家入驻审核 -->
      <el-tab-pane name="merchant">
        <template #label>
          <span class="tab-label">
            商家入驻审核
            <el-badge
              :value="adminPending.merchantPending"
              :hidden="!adminPending.merchantPending"
              :max="99"
              class="tab-count"
            />
          </span>
        </template>
        <el-card shadow="never" class="filter-card">
          <el-input
            v-model="query.keyword"
            class="search"
            clearable
            placeholder="搜索商家名称 / 店铺 / 联系电话"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select v-model="query.auditStatus" class="select" placeholder="全部审核状态" clearable @change="handleSearch">
            <el-option v-for="(item, value) in AUDIT_STATUS" :key="value" :label="item.text" :value="value" />
          </el-select>
          <el-button type="primary" plain @click="handleSearch">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-card>

        <el-card shadow="never" class="tech-card">
          <el-table v-loading="loading" :data="merchants" row-key="id" empty-text="没有匹配的商家">
            <el-table-column label="商家 / 店铺" min-width="220">
              <template #default="{ row }">
                <div class="merchant-name">{{ row.merchantName }}</div>
                <div class="shop-name">{{ row.shopName || '（尚未创建店铺）' }}</div>
              </template>
            </el-table-column>
            <el-table-column label="关联账号" width="120">
              <template #default="{ row }">{{ row.username || '-' }}</template>
            </el-table-column>
            <el-table-column prop="contactPhone" label="联系电话" width="135">
              <template #default="{ row }">{{ row.contactPhone || '-' }}</template>
            </el-table-column>
            <el-table-column label="审核状态" width="100" align="center">
              <template #default="{ row }">
                <el-tooltip
                  v-if="row.auditStatus === 'REJECTED' && row.rejectReason"
                  :content="`驳回原因：${row.rejectReason}`"
                  placement="top"
                >
                  <el-tag size="small" :type="auditStatusOf(row.auditStatus).type">
                    {{ auditStatusOf(row.auditStatus).text }}
                  </el-tag>
                </el-tooltip>
                <el-tag v-else size="small" :type="auditStatusOf(row.auditStatus).type">
                  {{ auditStatusOf(row.auditStatus).text }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="营业状态" width="96" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.shopId" size="small" :type="businessStatusOf(row.businessStatus).type" effect="plain">
                  {{ businessStatusOf(row.businessStatus).text }}
                </el-tag>
                <span v-else class="muted">-</span>
              </template>
            </el-table-column>
            <el-table-column label="管理员管控" min-width="150" align="center">
              <template #default="{ row }">
                <template v-if="row.shopId">
                  <el-tag
                    size="small"
                    :type="adminControlStatusOf(row.adminControlStatus).type"
                    effect="plain"
                  >
                    {{ adminControlStatusOf(row.adminControlStatus).text }}
                  </el-tag>
                  <el-tooltip
                    v-if="row.adminControlStatus === 'FORCE_CLOSED' && row.adminControlReason"
                    :content="`强制关闭原因：${row.adminControlReason}`"
                    placement="top"
                  >
                    <div class="control-reason">{{ row.adminControlReason }}</div>
                  </el-tooltip>
                </template>
                <span v-else class="muted">-</span>
              </template>
            </el-table-column>
            <el-table-column label="入驻时间" width="160">
              <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="260" align="center" fixed="right">
              <template #default="{ row }">
                <template v-if="row.auditStatus === 'PENDING'">
                  <el-button
                    size="small"
                    type="success"
                    plain
                    :loading="actingId === row.id"
                    @click="handleAudit(row, 'APPROVED')"
                  >
                    通过
                  </el-button>
                  <el-button
                    size="small"
                    type="danger"
                    plain
                    :loading="actingId === row.id"
                    @click="handleAudit(row, 'REJECTED')"
                  >
                    驳回
                  </el-button>
                </template>
                <template v-else-if="row.auditStatus === 'APPROVED'">
                  <template v-if="row.shopId">
                    <el-button
                      size="small"
                      plain
                      :type="row.businessStatus === 'OPEN' ? 'warning' : 'success'"
                      :disabled="row.adminControlStatus === 'FORCE_CLOSED'"
                      :loading="actingId === row.id"
                      @click="toggleShopStatus(row)"
                    >
                      {{ row.businessStatus === 'OPEN' ? '打烊' : '开店' }}
                    </el-button>
                    <el-button
                      v-if="row.adminControlStatus !== 'FORCE_CLOSED'"
                      size="small"
                      type="danger"
                      plain
                      :loading="actingId === row.id"
                      @click="handleForceClose(row)"
                    >
                      强制关闭
                    </el-button>
                    <el-button
                      v-else
                      size="small"
                      type="primary"
                      plain
                      :loading="actingId === row.id"
                      @click="handleRelease(row)"
                    >
                      解除强制关闭
                    </el-button>
                  </template>
                  <span v-else class="muted">待商家创建店铺</span>
                </template>
                <template v-else>
                  <el-button
                    size="small"
                    type="primary"
                    plain
                    :loading="actingId === row.id"
                    @click="handleAudit(row, 'APPROVED')"
                  >
                    复核通过
                  </el-button>
                </template>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-model:current-page="page"
            v-model:page-size="pageSize"
            class="pager"
            layout="total, prev, pager, next"
            :page-size="pageSize"
            :total="total"
            background
            @current-change="loadMerchants"
          />
        </el-card>
      </el-tab-pane>

      <!-- 店铺资料修改审核 -->
      <el-tab-pane name="shopChange">
        <template #label>
          <span class="tab-label">
            店铺资料修改审核
            <el-badge
              :value="adminPending.shopChangePending"
              :hidden="!adminPending.shopChangePending"
              :max="99"
              class="tab-count"
            />
          </span>
        </template>
        <el-card shadow="never" class="filter-card">
          <el-input
            v-model="changeQuery.keyword"
            class="search"
            clearable
            placeholder="搜索商家名称 / 店铺 / 联系电话"
            @keyup.enter="handleChangeSearch"
            @clear="handleChangeSearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select
            v-model="changeQuery.auditStatus"
            class="select"
            placeholder="全部审核状态"
            clearable
            @change="handleChangeSearch"
          >
            <el-option v-for="(item, value) in AUDIT_STATUS" :key="value" :label="item.text" :value="value" />
          </el-select>
          <el-button type="primary" plain @click="handleChangeSearch">查询</el-button>
          <el-button @click="resetChangeQuery">重置</el-button>
        </el-card>

        <el-card shadow="never" class="tech-card">
          <el-table
            v-loading="changeLoading"
            :data="changeRequests"
            row-key="id"
            empty-text="暂无店铺资料修改申请"
          >
            <el-table-column label="商家 / 店铺" min-width="200">
              <template #default="{ row }">
                <div class="merchant-name">{{ row.merchantName || '-' }}</div>
                <div class="shop-name">{{ row.shopName || '-' }}</div>
              </template>
            </el-table-column>
            <el-table-column prop="contactPhone" label="联系电话" width="135">
              <template #default="{ row }">{{ row.contactPhone || '-' }}</template>
            </el-table-column>
            <el-table-column label="变更项" min-width="220">
              <template #default="{ row }">
                <div v-if="row.changedFields?.length" class="field-tags">
                  <el-tag
                    v-for="field in row.changedFields"
                    :key="field.field"
                    size="small"
                    effect="plain"
                    type="warning"
                  >
                    {{ field.label }}
                  </el-tag>
                </div>
                <span v-else class="muted">-</span>
              </template>
            </el-table-column>
            <el-table-column label="申请时间" width="160">
              <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="审核状态" width="100" align="center">
              <template #default="{ row }">
                <el-tooltip
                  v-if="row.auditStatus === 'REJECTED' && row.rejectReason"
                  :content="`驳回原因：${row.rejectReason}`"
                  placement="top"
                >
                  <el-tag size="small" :type="auditStatusOf(row.auditStatus).type">
                    {{ auditStatusOf(row.auditStatus).text }}
                  </el-tag>
                </el-tooltip>
                <el-tag v-else size="small" :type="auditStatusOf(row.auditStatus).type">
                  {{ auditStatusOf(row.auditStatus).text }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="130" align="center" fixed="right">
              <template #default="{ row }">
                <el-button
                  size="small"
                  :type="row.auditStatus === 'PENDING' ? 'primary' : 'default'"
                  plain
                  @click="openChangeDetail(row)"
                >
                  {{ row.auditStatus === 'PENDING' ? '审核' : '查看详情' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-model:current-page="changePage"
            v-model:page-size="changePageSize"
            class="pager"
            layout="total, prev, pager, next"
            :page-size="changePageSize"
            :total="changeTotal"
            background
            @current-change="loadShopChanges"
          />
        </el-card>
      </el-tab-pane>

      <!-- 举报审核 -->
      <el-tab-pane name="report">
        <template #label>
          <span class="tab-label">
            举报审核
            <el-badge
              :value="adminPending.reportPending"
              :hidden="!adminPending.reportPending"
              :max="99"
              class="tab-count"
            />
          </span>
        </template>
        <el-card shadow="never" class="filter-card">
          <el-input
            v-model="reportQuery.keyword"
            class="search"
            clearable
            placeholder="搜索店铺名称 / 举报人"
            @keyup.enter="handleReportSearch"
            @clear="handleReportSearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select
            v-model="reportQuery.status"
            class="select"
            placeholder="全部处理状态"
            clearable
            @change="handleReportSearch"
          >
            <el-option v-for="(item, value) in REPORT_STATUS" :key="value" :label="item.text" :value="value" />
          </el-select>
          <el-button type="primary" plain @click="handleReportSearch">查询</el-button>
          <el-button @click="resetReportQuery">重置</el-button>
        </el-card>

        <el-card shadow="never" class="tech-card">
          <el-table v-loading="reportLoading" :data="reports" row-key="id" empty-text="暂无举报记录">
            <el-table-column label="举报店铺" min-width="180">
              <template #default="{ row }">
                <div class="merchant-name">{{ row.shopName || '（店铺已删除）' }}</div>
                <div class="shop-name">{{ row.shopAddress || '-' }}</div>
              </template>
            </el-table-column>
            <el-table-column label="举报人" width="120">
              <template #default="{ row }">{{ row.reporterName || '匿名' }}</template>
            </el-table-column>
            <el-table-column label="举报类型" width="100" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" type="warning">{{ reportTypeOf(row.type) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="举报原因" min-width="220">
              <template #default="{ row }">
                <el-tooltip
                  :content="row.reason"
                  placement="top"
                  :disabled="!row.reason || row.reason.length < 30"
                >
                  <div class="report-reason-cell">{{ row.reason || '-' }}</div>
                </el-tooltip>
              </template>
            </el-table-column>
            <el-table-column label="图片" width="70" align="center">
              <template #default="{ row }">
                <span :class="row.images?.length ? 'img-count' : 'muted'">
                  {{ row.images?.length ? `${row.images.length} 张` : '-' }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="提交时间" width="160">
              <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="处理状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag size="small" :type="reportStatusOf(row.status).type">
                  {{ reportStatusOf(row.status).text }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="130" align="center" fixed="right">
              <template #default="{ row }">
                <el-button
                  size="small"
                  :type="row.status === 'PENDING' ? 'primary' : 'default'"
                  plain
                  @click="openReportDetail(row)"
                >
                  {{ row.status === 'PENDING' ? '审核' : '查看详情' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-model:current-page="reportPage"
            v-model:page-size="reportPageSize"
            class="pager"
            layout="total, prev, pager, next"
            :page-size="reportPageSize"
            :total="reportTotal"
            background
            @current-change="loadReports"
          />
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <!-- 店铺资料修改详情 / 审核 -->
    <el-dialog
      v-model="detailVisible"
      title="店铺资料修改审核"
      width="820px"
      top="6vh"
      :close-on-click-modal="false"
      class="change-dialog"
    >
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detail">
          <div class="detail-head">
            <div>
              <div class="detail-title">
                <span>{{ detail.merchantName || '未知商家' }}</span>
                <el-tag size="small" :type="auditStatusOf(detail.auditStatus).type">
                  {{ auditStatusOf(detail.auditStatus).text }}
                </el-tag>
              </div>
              <div class="detail-sub">
                店铺：{{ detail.shopName || '-' }}
                <span v-if="detail.contactPhone"> · 电话：{{ detail.contactPhone }}</span>
              </div>
            </div>
            <div class="detail-meta">
              <div>申请时间：{{ formatDateTime(detail.createTime) }}</div>
              <div v-if="detail.auditTime">
                审核时间：{{ formatDateTime(detail.auditTime) }}
                <span v-if="detail.auditorName"> · 审核人：{{ detail.auditorName }}</span>
              </div>
            </div>
          </div>

          <div v-if="detail.shopId" class="detail-status">
            <span class="muted">当前店铺状态：</span>
            <el-tag size="small" :type="businessStatusOf(detail.businessStatus).type" effect="plain">
              {{ businessStatusOf(detail.businessStatus).text }}
            </el-tag>
            <el-tag
              size="small"
              :type="adminControlStatusOf(detail.adminControlStatus).type"
              effect="plain"
            >
              {{ adminControlStatusOf(detail.adminControlStatus).text }}
            </el-tag>
            <span v-if="detail.adminControlReason" class="control-reason inline">
              {{ detail.adminControlReason }}
            </span>
          </div>

          <el-alert
            v-if="detail.auditStatus === 'REJECTED'"
            class="detail-alert"
            type="error"
            :closable="false"
            show-icon
            title="驳回原因"
            :description="detail.rejectReason || '未填写驳回原因'"
          />

          <div class="section-title">修改前后对比</div>
          <el-table :data="compareRows" border size="small" class="compare-table">
            <el-table-column label="字段" width="110">
              <template #default="{ row }">
                <span :class="{ 'changed-label': row.changed }">{{ row.label }}</span>
              </template>
            </el-table-column>
            <el-table-column label="修改前">
              <template #default="{ row }">
                <template v-if="row.type === 'logo'">
                  <el-image v-if="row.beforeRaw" :src="row.beforeRaw" fit="cover" class="compare-logo">
                    <template #error><span class="muted">图片加载失败</span></template>
                  </el-image>
                  <span v-else class="muted">{{ row.before }}</span>
                </template>
                <span v-else :class="{ 'old-value': row.changed }">{{ row.before }}</span>
              </template>
            </el-table-column>
            <el-table-column label="修改后">
              <template #default="{ row }">
                <template v-if="row.type === 'logo'">
                  <el-image v-if="row.afterRaw" :src="row.afterRaw" fit="cover" class="compare-logo">
                    <template #error><span class="muted">图片加载失败</span></template>
                  </el-image>
                  <span v-else class="muted">{{ row.after }}</span>
                </template>
                <span v-else :class="{ 'new-value': row.changed }">{{ row.after }}</span>
              </template>
            </el-table-column>
          </el-table>

          <div v-if="detail.changedFields?.length" class="changed-summary">
            <span class="muted">本次共修改 {{ detail.changedFields.length }} 项：</span>
            <el-tag
              v-for="field in detail.changedFields"
              :key="field.field"
              size="small"
              type="warning"
              effect="plain"
            >
              {{ field.label }}
            </el-tag>
          </div>

          <template v-if="detail.auditStatus === 'PENDING'">
            <div class="section-title">审核决定</div>
            <el-alert
              class="audit-tip"
              type="info"
              :closable="false"
              show-icon
              title="通过后正式店铺资料立即更新；驳回不会修改正式资料，商家可调整后重新提交。"
            />
            <el-input
              v-model="auditRejectReason"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              placeholder="驳回时必须填写驳回原因（通过时可不填）"
            />
          </template>
        </template>
      </div>

      <template #footer>
        <el-button @click="detailVisible = false">{{ detail?.auditStatus === 'PENDING' ? '取消' : '关闭' }}</el-button>
        <template v-if="detail?.auditStatus === 'PENDING'">
          <el-button type="danger" plain :loading="auditing" @click="handleAuditChange('REJECTED')">
            驳回申请
          </el-button>
          <el-button type="primary" :loading="auditing" @click="handleAuditChange('APPROVED')">
            通过并更新店铺
          </el-button>
        </template>
      </template>
    </el-dialog>

    <!-- 举报审核详情 -->
    <el-dialog
      v-model="reportDetailVisible"
      title="举报审核"
      width="640px"
      top="8vh"
      :close-on-click-modal="false"
      class="report-dialog"
    >
      <template v-if="reportDetail">
        <div class="detail-head">
          <div>
            <div class="detail-title">
              <span>{{ reportDetail.shopName || '（店铺已删除）' }}</span>
              <el-tag size="small" :type="reportStatusOf(reportDetail.status).type">
                {{ reportStatusOf(reportDetail.status).text }}
              </el-tag>
            </div>
            <div class="detail-sub">
              举报人：{{ reportDetail.reporterName || '匿名' }}
              · 举报类型：{{ reportTypeOf(reportDetail.type) }}
            </div>
          </div>
          <div class="detail-meta">
            <div>提交时间：{{ formatDateTime(reportDetail.createTime) }}</div>
            <div v-if="reportDetail.handleTime">
              处理时间：{{ formatDateTime(reportDetail.handleTime) }}
              <span v-if="reportDetail.handlerName"> · 处理人：{{ reportDetail.handlerName }}</span>
            </div>
          </div>
        </div>

        <div class="section-title">举报原因</div>
        <div class="report-reason">{{ reportDetail.reason || '（未填写）' }}</div>

        <template v-if="reportDetail.images?.length">
          <div class="section-title">上传凭证（{{ reportDetail.images.length }} 张）</div>
          <div class="report-img-grid">
            <el-image
              v-for="(img, idx) in reportDetail.images"
              :key="idx"
              :src="img"
              fit="cover"
              class="report-img"
              :preview-src-list="reportDetail.images"
              :initial-index="idx"
              preview-teleported
            >
              <template #error><span class="muted">图片加载失败</span></template>
            </el-image>
          </div>
        </template>

        <template v-if="reportDetail.status === 'PENDING'">
          <div class="section-title">审核决定</div>
          <el-alert
            class="audit-tip"
            type="info"
            :closable="false"
            show-icon
            title="举报成立将记录处理结果，并可选择同时强制关闭该店铺；驳回时需填写驳回原因。"
          />
          <el-input
            v-model="reportNote"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="处理说明（驳回时必填；举报成立时选填）"
          />
          <el-checkbox v-model="reportForceClose" class="force-close">
            举报成立并同时强制关闭该店铺
          </el-checkbox>
        </template>
        <template v-else>
          <el-alert
            class="detail-alert"
            :type="reportDetail.status === 'HANDLED' ? 'error' : 'info'"
            :closable="false"
            show-icon
            :title="reportDetail.status === 'HANDLED' ? '已判定举报成立' : '已驳回举报'"
            :description="reportDetail.handleNote || '未填写处理说明'"
          />
        </template>
      </template>

      <template #footer>
        <el-button @click="reportDetailVisible = false">
          {{ reportDetail?.status === 'PENDING' ? '取消' : '关闭' }}
        </el-button>
        <template v-if="reportDetail?.status === 'PENDING'">
          <el-button type="danger" plain :loading="reportAuditing" @click="handleAuditReport('DISMISSED')">
            驳回举报
          </el-button>
          <el-button type="primary" :loading="reportAuditing" @click="handleAuditReport('HANDLED')">
            举报成立
          </el-button>
        </template>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  adminControlStatusOf,
  auditAdminMerchant,
  auditAdminReport,
  auditAdminShopChange,
  AUDIT_STATUS,
  auditStatusOf,
  businessStatusOf,
  controlAdminMerchantShop,
  getAdminMerchants,
  getAdminReports,
  getAdminShopChangeDetail,
  getAdminShopChangeRequests,
  updateAdminMerchantShopStatus
} from '@/api/admin'
import { REPORT_STATUS, reportStatusOf, reportTypeOf } from '@/api/report'
import { apiStatus } from '@/api/mock'
import { isDemoMode } from '@/utils/demo'
import { formatDateTime } from '@/utils/format'
import { useAdminPendingStore } from '@/stores/adminPending'

const route = useRoute()
const adminPending = useAdminPendingStore()

const TAB_NAMES = ['merchant', 'shopChange', 'report']

function normalizeTab(tab) {
  const value = String(tab || '')
  return TAB_NAMES.includes(value) ? value : 'merchant'
}

const activeTab = ref(normalizeTab(route.query.tab))

const merchants = ref([])
const merchantLoaded = ref(false)
const loading = ref(true)
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const actingId = ref(0)
const query = reactive({ keyword: '', auditStatus: '' })

const changeRequests = ref([])
const changeLoading = ref(false)
const changeLoaded = ref(false)
const changeTotal = ref(0)
const changePage = ref(1)
const changePageSize = ref(10)
const changeQuery = reactive({ keyword: '', auditStatus: '' })

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)
const auditRejectReason = ref('')
const auditing = ref(false)

const reports = ref([])
const reportLoading = ref(false)
const reportLoaded = ref(false)
const reportTotal = ref(0)
const reportPage = ref(1)
const reportPageSize = ref(10)
const reportQuery = reactive({ keyword: '', status: '' })

const reportDetailVisible = ref(false)
const reportDetail = ref(null)
const reportNote = ref('')
const reportForceClose = ref(false)
const reportAuditing = ref(false)

const hint = computed(() => {
  if (isDemoMode()) return '演示模式：商家与审核数据为本地假数据，管控、审核结果只保存在浏览器本地'
  if (apiStatus.degraded) return `后端接口暂不可用（${apiStatus.reason}），当前展示的数据可能不是最新状态`
  return ''
})

const refreshing = computed(() => {
  if (activeTab.value === 'merchant') return loading.value
  if (activeTab.value === 'shopChange') return changeLoading.value
  return reportLoading.value
})

/* ------------------------------ 商家入驻审核 ------------------------------ */

async function loadMerchants() {
  loading.value = true
  try {
    const params = { keyword: query.keyword.trim(), page: page.value, size: pageSize.value }
    if (query.auditStatus) params.auditStatus = query.auditStatus
    const data = await getAdminMerchants(params)
    const records = data?.records || data?.list || (Array.isArray(data) ? data : [])
    merchants.value = records
    total.value = Number(data?.total ?? records.length)
  } catch (error) {
    merchants.value = []
    total.value = 0
  } finally {
    loading.value = false
    merchantLoaded.value = true
  }
}

function handleSearch() {
  page.value = 1
  loadMerchants()
}

function resetQuery() {
  query.keyword = ''
  query.auditStatus = ''
  handleSearch()
}

function replaceMerchant(updated) {
  if (!updated) return
  const index = merchants.value.findIndex((item) => item.id === updated.id)
  if (index >= 0) merchants.value.splice(index, 1, updated)
}

async function handleAudit(row, auditStatus) {
  const approved = auditStatus === 'APPROVED'
  let rejectReason = ''
  if (approved) {
    try {
      await ElMessageBox.confirm(
        `通过后「${row.merchantName}」即可登录商家端创建店铺，确认审核通过吗？`,
        '审核通过',
        { type: 'warning', confirmButtonText: '通过', cancelButtonText: '取消' }
      )
    } catch (error) {
      return
    }
  } else {
    try {
      const { value } = await ElMessageBox.prompt(
        `驳回后「${row.merchantName}」无法继续入驻流程，需商家重新提交资料，请填写驳回原因：`,
        '审核驳回',
        {
          type: 'warning',
          confirmButtonText: '驳回',
          cancelButtonText: '取消',
          inputType: 'textarea',
          inputPlaceholder: '证照信息不完整，请补充后重新提交',
          inputValidator: (val) => {
            if (!val || !String(val).trim()) return '驳回原因不能为空'
            if (String(val).trim().length > 200) return '驳回原因最长 200 字'
            return true
          }
        }
      )
      rejectReason = String(value || '').trim()
    } catch (error) {
      return
    }
  }
  actingId.value = row.id
  try {
    const updated = await auditAdminMerchant(row.id, auditStatus, rejectReason)
    replaceMerchant(updated)
    ElMessage.success(approved ? '已通过审核' : '已驳回')
    adminPending.refresh()
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    actingId.value = 0
  }
}

async function toggleShopStatus(row) {
  if (row.adminControlStatus === 'FORCE_CLOSED') {
    ElMessage.warning('店铺已被强制关闭，请先解除强制关闭')
    return
  }
  const next = row.businessStatus === 'OPEN' ? 'CLOSED' : 'OPEN'
  try {
    await ElMessageBox.confirm(
      next === 'CLOSED'
        ? `打烊后「${row.shopName || row.merchantName}」将不再接单，学生端仍可见并显示为已打烊，确定打烊吗？`
        : `开店后「${row.shopName || row.merchantName}」可正常接单，确定开店吗？`,
      next === 'CLOSED' ? '打烊' : '开店',
      { type: 'warning', confirmButtonText: next === 'CLOSED' ? '打烊' : '开店', cancelButtonText: '取消' }
    )
  } catch (error) {
    return
  }
  actingId.value = row.id
  try {
    const updated = await updateAdminMerchantShopStatus(row.id, next)
    replaceMerchant(updated)
    ElMessage.success(next === 'OPEN' ? '已开店' : '已打烊')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    actingId.value = 0
  }
}

async function handleForceClose(row) {
  let reason = ''
  try {
    const { value } = await ElMessageBox.prompt(
      `强制关闭后「${row.shopName || row.merchantName}」会立即打烊且无法自行开店，学生端不可见、无法下单。请填写强制关闭原因：`,
      '强制关闭店铺',
      {
        type: 'warning',
        confirmButtonText: '强制关闭',
        cancelButtonText: '取消',
        inputType: 'textarea',
        inputPlaceholder: '例如：食品安全检查不合格，需停业整改',
        inputValidator: (val) => {
          const text = String(val || '').trim()
          if (!text) return '强制关闭原因不能为空'
          if (text.length > 255) return '原因最长 255 字'
          return true
        }
      }
    )
    reason = String(value || '').trim()
  } catch (error) {
    return
  }
  actingId.value = row.id
  try {
    const updated = await controlAdminMerchantShop(row.id, 'FORCE_CLOSE', reason)
    replaceMerchant(updated)
    ElMessage.success('已强制关闭店铺')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    actingId.value = 0
  }
}

async function handleRelease(row) {
  try {
    await ElMessageBox.confirm(
      `解除强制关闭后「${row.shopName || row.merchantName}」仍保持打烊状态，需商家自行开启营业。确定解除限制吗？`,
      '解除强制关闭',
      { type: 'warning', confirmButtonText: '解除限制', cancelButtonText: '取消' }
    )
  } catch (error) {
    return
  }
  actingId.value = row.id
  try {
    const updated = await controlAdminMerchantShop(row.id, 'RELEASE', '')
    replaceMerchant(updated)
    ElMessage.success('已解除强制关闭，店铺保持打烊，等待商家自行开店')
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    actingId.value = 0
  }
}

/* ---------------------------- 店铺资料修改审核 ---------------------------- */

async function loadShopChanges() {
  changeLoading.value = true
  try {
    const params = { keyword: changeQuery.keyword.trim(), page: changePage.value, size: changePageSize.value }
    if (changeQuery.auditStatus) params.auditStatus = changeQuery.auditStatus
    const data = await getAdminShopChangeRequests(params)
    const records = data?.records || data?.list || (Array.isArray(data) ? data : [])
    changeRequests.value = records
    changeTotal.value = Number(data?.total ?? records.length)
    changeLoaded.value = true
  } catch (error) {
    changeRequests.value = []
    changeTotal.value = 0
  } finally {
    changeLoading.value = false
  }
}

function handleChangeSearch() {
  changePage.value = 1
  loadShopChanges()
}

function resetChangeQuery() {
  changeQuery.keyword = ''
  changeQuery.auditStatus = ''
  handleChangeSearch()
}

function handleTabChange(name) {
  if (name === 'merchant' && !merchantLoaded.value) {
    loadMerchants()
  }
  if (name === 'shopChange' && !changeLoaded.value) {
    loadShopChanges()
  }
  if (name === 'report' && !reportLoaded.value) {
    loadReports()
  }
}

function refreshActive() {
  adminPending.refresh()
  if (activeTab.value === 'merchant') loadMerchants()
  else if (activeTab.value === 'shopChange') loadShopChanges()
  else loadReports()
}

const SNAPSHOT_FIELDS = [
  { field: 'shopName', label: '店铺名称', type: 'text' },
  { field: 'description', label: '店铺简介', type: 'text' },
  { field: 'logo', label: '店铺 Logo', type: 'logo' },
  { field: 'address', label: '店铺地址', type: 'text' },
  { field: 'deliveryFee', label: '配送费', type: 'fee' },
  { field: 'deliveryEnabled', label: '商家配送', type: 'bool' },
  { field: 'pickupEnabled', label: '到店自取', type: 'bool' }
]

function formatFieldValue(type, value) {
  if (type === 'fee') return `¥${Number(value || 0).toFixed(2)}`
  if (type === 'bool') return value ? '支持' : '不支持'
  if (type === 'logo') return String(value || '').trim() ? '已上传 Logo' : '未设置'
  const text = value == null ? '' : String(value)
  return text || '（空）'
}

const compareRows = computed(() => {
  if (!detail.value) return []
  const oldData = detail.value.oldData || {}
  const newData = detail.value.newData || {}
  const changedSet = new Set((detail.value.changedFields || []).map((item) => item.field))
  return SNAPSHOT_FIELDS.map((item) => {
    const beforeRaw = oldData[item.field]
    const afterRaw = newData[item.field]
    return {
      field: item.field,
      label: item.label,
      type: item.type,
      changed: changedSet.has(item.field),
      beforeRaw: item.type === 'logo' ? (beforeRaw || '') : null,
      afterRaw: item.type === 'logo' ? (afterRaw || '') : null,
      before: formatFieldValue(item.type, beforeRaw),
      after: formatFieldValue(item.type, afterRaw)
    }
  })
})

async function openChangeDetail(row) {
  detail.value = null
  auditRejectReason.value = ''
  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await getAdminShopChangeDetail(row.id)
  } catch (error) {
    detailVisible.value = false
  } finally {
    detailLoading.value = false
  }
}

async function handleAuditChange(auditStatus) {
  if (!detail.value) return
  const approved = auditStatus === 'APPROVED'
  const reason = auditRejectReason.value.trim()
  if (!approved && !reason) {
    ElMessage.warning('驳回时必须填写驳回原因')
    return
  }
  if (approved) {
    try {
      await ElMessageBox.confirm(
        `通过后将立即更新「${detail.value.shopName || detail.value.merchantName}」的正式店铺资料，且不可撤销，确认通过吗？`,
        '通过店铺资料修改',
        { type: 'warning', confirmButtonText: '通过', cancelButtonText: '取消' }
      )
    } catch (error) {
      return
    }
  }
  auditing.value = true
  try {
    const updated = await auditAdminShopChange(
      detail.value.id,
      auditStatus,
      approved ? '' : reason
    )
    detail.value = updated
    auditRejectReason.value = ''
    ElMessage.success(approved ? '已通过申请，正式店铺资料已更新' : '已驳回申请，正式店铺资料未变更')
    loadShopChanges()
    loadMerchants()
    adminPending.refresh()
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    auditing.value = false
  }
}

/* ------------------------------ 店铺举报审核 ------------------------------ */

async function loadReports() {
  reportLoading.value = true
  try {
    const params = { keyword: reportQuery.keyword.trim(), page: reportPage.value, size: reportPageSize.value }
    if (reportQuery.status) params.status = reportQuery.status
    const data = await getAdminReports(params)
    const records = data?.records || data?.list || (Array.isArray(data) ? data : [])
    reports.value = records
    reportTotal.value = Number(data?.total ?? records.length)
    reportLoaded.value = true
  } catch (error) {
    reports.value = []
    reportTotal.value = 0
  } finally {
    reportLoading.value = false
  }
}

function handleReportSearch() {
  reportPage.value = 1
  loadReports()
}

function resetReportQuery() {
  reportQuery.keyword = ''
  reportQuery.status = ''
  handleReportSearch()
}

function openReportDetail(row) {
  reportDetail.value = row
  reportNote.value = ''
  reportForceClose.value = false
  reportDetailVisible.value = true
}

async function handleAuditReport(action) {
  if (!reportDetail.value) return
  const dismissed = action === 'DISMISSED'
  const note = reportNote.value.trim()
  if (dismissed && !note) {
    ElMessage.warning('驳回举报时必须填写驳回原因')
    return
  }
  const forceClose = dismissed ? false : reportForceClose.value
  if (!dismissed && forceClose) {
    try {
      await ElMessageBox.confirm(
        `举报成立后将强制关闭「${reportDetail.value.shopName || '该店铺'}」，学生端不可见且无法下单，确认继续吗？`,
        '举报成立并强制关闭',
        { type: 'warning', confirmButtonText: '确认处理', cancelButtonText: '取消' }
      )
    } catch (error) {
      return
    }
  }
  reportAuditing.value = true
  try {
    const updated = await auditAdminReport(reportDetail.value.id, action, note, forceClose)
    reportDetail.value = updated
    ElMessage.success(dismissed ? '已驳回举报' : '已判定举报成立')
    loadReports()
    adminPending.refresh()
  } catch (error) {
    // 错误提示已由 request.js / mock 层给出
  } finally {
    reportAuditing.value = false
  }
}

onMounted(refreshActive)

watch(
  () => route.query.tab,
  (tab) => {
    if (route.path !== '/admin/merchants') return
    const next = normalizeTab(tab)
    if (next === activeTab.value) return
    activeTab.value = next
    handleTabChange(next)
  }
)
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}
.page-head h2 {
  margin: 0 0 6px;
  font-size: 22px;
}
.sub {
  margin: 0;
  color: var(--text-secondary);
  font-size: 13px;
}
.hint {
  margin-bottom: 12px;
}
.admin-tabs :deep(.el-tabs__header) {
  margin-bottom: 14px;
}
.admin-tabs :deep(.el-tabs__item) {
  font-size: 14px;
}
.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.tab-count :deep(.el-badge__content) {
  position: static;
  transform: none;
  border: none;
}
.filter-card {
  margin-bottom: 16px;
  background: #fff;
}
.filter-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.search {
  max-width: 280px;
}
.select {
  width: 160px;
}
.merchant-name {
  font-size: 14px;
  color: var(--text-primary);
}
.shop-name {
  margin-top: 2px;
  color: #9a8c7e;
  font-size: 12px;
}
.muted {
  color: var(--text-secondary);
  font-size: 12px;
}
.control-reason {
  margin-top: 4px;
  color: #d94848;
  font-size: 12px;
  line-height: 1.4;
  max-width: 140px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.control-reason.inline {
  margin-top: 0;
  max-width: none;
}
.field-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}

/* —— 详情弹窗 —— */
.detail-body {
  min-height: 200px;
}
.detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border-color);
}
.detail-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}
.detail-sub {
  margin-top: 4px;
  color: var(--text-secondary);
  font-size: 12px;
}
.detail-meta {
  color: var(--text-secondary);
  font-size: 12px;
  line-height: 1.8;
  text-align: right;
}
.detail-status {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 12px;
}
.detail-alert {
  margin-top: 12px;
}
.section-title {
  margin: 16px 0 10px;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}
.compare-table :deep(.el-table__cell) {
  vertical-align: top;
}
.compare-logo {
  width: 64px;
  height: 64px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--border-color);
  display: block;
}
.changed-label {
  color: var(--brand-primary-strong);
  font-weight: 600;
}
.old-value {
  color: var(--text-secondary);
}
.new-value {
  color: var(--brand-primary-strong);
  font-weight: 600;
}
.changed-summary {
  margin-top: 12px;
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}
.audit-tip {
  margin-bottom: 12px;
}
.report-reason-cell {
  max-width: 260px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--text-regular);
}
.img-count {
  color: var(--brand-primary-strong);
  font-size: 12px;
}
.report-reason {
  color: var(--text-regular);
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}
.report-img-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.report-img {
  width: 88px;
  height: 88px;
  border-radius: 8px;
  border: 1px solid var(--border-color);
  cursor: pointer;
}
.force-close {
  margin-top: 12px;
}
@media (max-width: 768px) {
  .page-head {
    flex-direction: column;
  }
  .detail-head {
    flex-direction: column;
  }
  .detail-meta {
    text-align: left;
  }
  .compare-logo {
    width: 48px;
    height: 48px;
  }
}
</style>